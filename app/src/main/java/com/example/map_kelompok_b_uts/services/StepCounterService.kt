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
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StepCounterService : Service(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var stepCounterSensor: Sensor? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private val serviceScope = CoroutineScope(Dispatchers.Default + Job())
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private var initialStepCount = -1
    private var previousStepCount = 0
    private var currentDaySteps = 0
    private var lastStepTime = 0L
    private var activeMovementDuration = 0L
    private var lastActiveTime = 0L
    private var isMoving = false

    private var userHeight = 170f
    private var userWeight = 70f
    private var userAge = 25
    private var userGender = "male"

    private var showNotification = true
    private var lastSaveTime = 0L

    private var notificationListener: ListenerRegistration? = null

    private val CHANNEL_ID = "StepCounterChannel"
    private val NOTIFICATION_ID = 1001
    private val IDLE_THRESHOLD = 30000L
    private val SAVE_INTERVAL = 60000L

    companion object {
        private var isRunning = false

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

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification(0, 0f, 0))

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

        stepCounterSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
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
                val totalSteps = it.values[0].toInt()

                if (initialStepCount == -1) {
                    initialStepCount = totalSteps
                    previousStepCount = totalSteps
                }

                val newSteps = totalSteps - previousStepCount
                if (newSteps > 0) {
                    currentDaySteps += newSteps
                    previousStepCount = totalSteps
                    lastStepTime = System.currentTimeMillis()

                    if (!isMoving) {
                        isMoving = true
                        lastActiveTime = System.currentTimeMillis()
                    }

                    updateNotification()

                    if (System.currentTimeMillis() - lastSaveTime > SAVE_INTERVAL) {
                        saveToFirestore()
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
                        if (activeMovementDuration % 10000 == 0L) {
                            updateNotification()
                        }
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
                    saveToFirestore()
                    resetDailyStats()
                    currentDate = newDate
                }
            }
        }
    }

    private fun resetDailyStats() {
        previousStepCount = initialStepCount
        currentDaySteps = 0
        activeMovementDuration = 0
        isMoving = false
        lastSaveTime = 0L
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
                    userAge = document.getLong("age")?.toInt() ?: 25
                    userGender = document.getString("gender") ?: "male"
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
                    currentDaySteps = document.getLong("stepsCount")?.toInt() ?: 0
                    activeMovementDuration = document.getLong("durationSeconds")?.toLong()?.times(1000) ?: 0L
                }
            }
    }

    private fun observeNotificationPreference() {
        val userId = auth.currentUser?.uid ?: return

        notificationListener = firestore.collection("users").document(userId)
            .collection("settings").document("energyTracking")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    return@addSnapshotListener
                }

                if (snapshot != null && snapshot.exists()) {
                    val newPreference = snapshot.getBoolean("showNotification") ?: true

                    if (showNotification != newPreference) {
                        showNotification = newPreference

                        if (showNotification) {
                            updateNotification()
                        } else {
                            hideNotification()
                        }
                    }
                }
            }
    }

    private fun calculateDistance(): Float {
        val stepLengthCm = userHeight * 0.415f
        val stepLengthKm = stepLengthCm / 100000f
        return currentDaySteps * stepLengthKm
    }

    private fun calculateCalories(): Int {
        val distance = calculateDistance()
        val durationMinutes = activeMovementDuration / 60000f

        val met = 3.5f
        val calories = (met * userWeight * durationMinutes) / 60f

        return calories.toInt()
    }

    private fun updateNotification() {
        if (!showNotification) {
            hideNotification()
            return
        }

        val distance = calculateDistance()
        val calories = calculateCalories()

        val notification = createNotification(currentDaySteps, distance, calories)
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun hideNotification() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(NOTIFICATION_ID)

        startForeground(NOTIFICATION_ID, createMinimalNotification())
    }

    private fun saveToFirestore() {
        val userId = auth.currentUser?.uid ?: return
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val timestamp = System.currentTimeMillis()

        val distance = calculateDistance()
        val calories = calculateCalories()
        val durationSeconds = (activeMovementDuration / 1000).toInt()

        val data = hashMapOf(
            "stepsCount" to currentDaySteps,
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
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE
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
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Activity Tracking")
            .setContentText("Tracking in background")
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

        saveToFirestore()

        notificationListener?.remove()
        sensorManager.unregisterListener(this)
        wakeLock?.release()
        serviceScope.cancel()
    }
}