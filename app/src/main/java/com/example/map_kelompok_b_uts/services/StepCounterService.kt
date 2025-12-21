package com.example.map_kelompok_b_uts.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.map_kelompok_b_uts.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.core.content.edit

/*================================== Step Counter Service ==================================*/

/**
 * Foreground service that tracks daily steps using the device's step counter sensor.
 * Calculates distance and calories based on user's health profile.
 * Syncs data to Firestore periodically and on midnight reset.
 */
class StepCounterService : Service(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var stepCounterSensor: Sensor? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private val serviceScope = CoroutineScope(Dispatchers.Default + Job())
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    // Current tracking state
    private var currentDailySteps = 0
    private var previousSensorValue: Float? = null

    // Duration tracking for calories calculation
    private var activeMovementDuration = 0L
    private var lastStepTime = 0L
    private var isMoving = false

    // User profile for distance/calorie calculations
    private var userHeight = 170f
    private var userWeight = 70f

    private var showNotification = true
    private var lastSaveTime = 0L
    private var isDataLoaded = false

    private var notificationListener: ListenerRegistration? = null

    // Service configuration constants
    private val CHANNEL_ID = "StepCounterChannel"
    private val NOTIFICATION_ID = 1001
    private val IDLE_THRESHOLD = 30000L   // 30 seconds without steps = idle
    private val SAVE_INTERVAL = 10000L    // Save to Firestore every 10 seconds

    companion object {
        private var isRunning = false

        val liveSteps = MutableStateFlow(0)
        val liveDistance = MutableStateFlow(0f)
        val liveCalories = MutableStateFlow(0)

        fun isServiceRunning(): Boolean = isRunning

        fun startService(context: Context) {
            val intent = Intent(context, StepCounterService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            context.stopService(Intent(context, StepCounterService::class.java))
        }
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true

        saveTrackingState(true)

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createMinimalNotification())

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepCounterSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "StepCounter::WakeLock"
        )
        wakeLock?.acquire(10 * 60 * 1000L)

        loadUserHealthProfile()
        loadTodayData()
        observeNotificationPreference()

        if (checkActivityRecognitionPermission()) {
            stepCounterSensor?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
            }
        } else {
            Log.w("StepCounterService", "Activity recognition permission not granted")
        }

        startDurationTracking()
        startMidnightResetCheck()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            if (it.sensor.type == Sensor.TYPE_STEP_COUNTER) {
                val sensorValue = it.values[0]

                if (previousSensorValue == null) {
                    previousSensorValue = sensorValue
                    return
                }

                val diff = (sensorValue - previousSensorValue!!).toInt()
                previousSensorValue = sensorValue

                if (diff > 0 && isDataLoaded) {
                    currentDailySteps += diff
                    lastStepTime = System.currentTimeMillis()

                    if (!isMoving) {
                        isMoving = true
                    }

                    updateNotificationAndLiveState(currentDailySteps)

                    if (System.currentTimeMillis() - lastSaveTime > SAVE_INTERVAL) {
                        saveToFirestore(currentDailySteps)
                        lastSaveTime = System.currentTimeMillis()
                    }
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun startDurationTracking() {
        serviceScope.launch {
            while (true) {
                delay(1000)
                val currentTime = System.currentTimeMillis()

                if (isMoving) {
                    if (currentTime - lastStepTime > IDLE_THRESHOLD) {
                        isMoving = false
                    } else {
                        activeMovementDuration += 1000
                    }
                }
            }
        }
    }

    private fun startMidnightResetCheck() {
        serviceScope.launch {
            var currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

            while (true) {
                delay(60000)
                val newDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                if (currentDate != newDate) {
                    saveToFirestore(currentDailySteps)
                    resetDailyStats()
                    currentDate = newDate
                }
            }
        }
    }

    private fun resetDailyStats() {
        currentDailySteps = 0
        activeMovementDuration = 0L
        isMoving = false
        lastSaveTime = 0L
        updateNotificationAndLiveState(0)
    }

    private fun loadUserHealthProfile() {
        val userId = auth.currentUser?.uid ?: return
        firestore.collection("users").document(userId)
            .collection("health_data").document("profile")
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    userHeight = document.getDouble("height")?.toFloat() ?: 170f
                    userWeight = document.getDouble("weight")?.toFloat() ?: 70f
                }
            }
    }

    private fun loadTodayData() {
        val userId = auth.currentUser?.uid ?: return
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        firestore.collection("users").document(userId)
            .collection("energyTracking").document(today)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    currentDailySteps = document.getLong("stepsCount")?.toInt() ?: 0
                    val savedDuration = document.getLong("durationSeconds")?.toLong()?.times(1000) ?: 0L
                    activeMovementDuration = savedDuration
                } else {
                    currentDailySteps = 0
                    activeMovementDuration = 0L
                }

                isDataLoaded = true
                updateNotificationAndLiveState(currentDailySteps)
            }
            .addOnFailureListener {
                currentDailySteps = 0
                isDataLoaded = true
                updateNotificationAndLiveState(0)
            }
    }

    private fun observeNotificationPreference() {
        val userId = auth.currentUser?.uid ?: return
        notificationListener = firestore.collection("users").document(userId)
            .collection("settings").document("energyTracking")
            .addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null && snapshot.exists()) {
                    val newPreference = snapshot.getBoolean("showNotification") ?: true
                    if (showNotification != newPreference) {
                        showNotification = newPreference
                        if (showNotification) {
                            updateNotificationAndLiveState(currentDailySteps)
                        } else {
                            hideNotification()
                        }
                    }
                }
            }
    }

    private fun calculateDistance(steps: Int): Float {
        val stepLengthCm = userHeight * 0.415f
        val stepLengthKm = stepLengthCm / 100000f
        return steps * stepLengthKm
    }

    private fun calculateCalories(steps: Int, durationMs: Long): Int {
        val distance = calculateDistance(steps)
        val durationMinutes = durationMs / 60000f
        val met = 3.5f
        val calories = (met * userWeight * durationMinutes) / 60f
        return calories.toInt()
    }

    private fun updateNotificationAndLiveState(steps: Int) {
        val distance = calculateDistance(steps)
        val calories = calculateCalories(steps, activeMovementDuration)

        liveSteps.value = steps
        liveDistance.value = distance
        liveCalories.value = calories

        if (showNotification) {
            val notification = createNotification(steps, distance, calories)
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.notify(NOTIFICATION_ID, notification)
        } else {
            hideNotification()
        }
    }

    private fun hideNotification() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(NOTIFICATION_ID)
        startForeground(NOTIFICATION_ID, createMinimalNotification())
    }

    private fun saveToFirestore(steps: Int) {
        val userId = auth.currentUser?.uid ?: return
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val timestamp = System.currentTimeMillis()

        val distance = calculateDistance(steps)
        val calories = calculateCalories(steps, activeMovementDuration)
        val durationSeconds = (activeMovementDuration / 1000).toInt()

        val data = hashMapOf(
            "stepsCount" to steps,
            "durationSeconds" to durationSeconds,
            "distanceKm" to distance,
            "caloriesKcal" to calories,
            "timestamp" to timestamp,
            "date" to today
        )

        firestore.collection("users").document(userId)
            .collection("energyTracking").document(today)
            .set(data)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Step Counter",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows your current step count"
                setShowBadge(false)
            }
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(steps: Int, distance: Float, calories: Int): Notification {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Activity Tracking")
            .setContentText("$steps steps • ${String.format("%.2f", distance)} km • $calories kcal")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    private fun createMinimalNotification(): Notification {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Activity Tracking")
            .setContentText("Initializing...")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        
        saveTrackingState(false)
        
        saveToFirestore(currentDailySteps)
        notificationListener?.remove()
        sensorManager.unregisterListener(this)
        wakeLock?.release()
        serviceScope.cancel()
    }

    private fun saveTrackingState(enabled: Boolean) {
        val prefs = getSharedPreferences("wellness_prefs", Context.MODE_PRIVATE)
        prefs.edit { putBoolean("step_tracking_enabled", enabled) }
    }

    private fun checkActivityRecognitionPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            checkSelfPermission(android.Manifest.permission.ACTIVITY_RECOGNITION) ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}