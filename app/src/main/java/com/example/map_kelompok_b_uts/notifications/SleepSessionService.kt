package com.example.map_kelompok_b_uts.notifications

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.example.map_kelompok_b_uts.ui.main.MainMenuActivity
import com.example.map_kelompok_b_uts.R
import org.threeten.bp.LocalDateTime
import org.threeten.bp.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

/*================================== Sleep Session Service ==================================*/

/**
 * Foreground service that tracks an active sleep session.
 * Shows a persistent notification with elapsed sleep time and a "Wake Up" action.
 * Uses WakeLock to keep tracking even when device is in Doze mode.
 */
class SleepSessionService : Service() {

    companion object {
        const val CHANNEL_ID = "sleep_session_channel"
        const val NOTIFICATION_ID = 2001
        const val ACTION_START_SESSION = "ACTION_START_SESSION"
        const val ACTION_STOP_SESSION = "ACTION_STOP_SESSION"
        const val ACTION_UPDATE_TIME = "ACTION_UPDATE_TIME"
        const val ACTION_WAKE_UP = "ACTION_WAKE_UP"
        const val EXTRA_SCHEDULE_ID = "EXTRA_SCHEDULE_ID"
        const val EXTRA_START_TIME = "EXTRA_START_TIME"

        // SharedPreferences keys for persistent session state
        private const val PREFS_NAME = "sleep_session_prefs"
        private const val KEY_SCHEDULE_ID = "schedule_id"
        private const val KEY_START_TIME = "start_time"
        private const val KEY_IS_ACTIVE = "is_active"
        private const val KEY_CANCELED_SCHEDULE_ID = "canceled_schedule_id"
        private const val KEY_CANCELED_START_TIME = "canceled_start_time"
        private const val KEY_WAS_CANCELED = "was_canceled"

        fun startSession(context: Context, scheduleId: String, startTime: LocalDateTime) {
            val intent = Intent(context, SleepSessionService::class.java).apply {
                action = ACTION_START_SESSION
                putExtra(EXTRA_SCHEDULE_ID, scheduleId)
                putExtra(EXTRA_START_TIME, startTime.toString())
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopSession(context: Context) {
            val intent = Intent(context, SleepSessionService::class.java).apply {
                action = ACTION_STOP_SESSION
            }
            context.startService(intent)
        }

        fun getActiveSession(context: Context): Pair<String, LocalDateTime>? {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val isActive = prefs.getBoolean(KEY_IS_ACTIVE, false)

            if (!isActive) return null

            val scheduleId = prefs.getString(KEY_SCHEDULE_ID, null) ?: return null
            val startTimeStr = prefs.getString(KEY_START_TIME, null) ?: return null

            return try {
                scheduleId to LocalDateTime.parse(startTimeStr)
            } catch (e: Exception) {
                null
            }
        }

        fun getCanceledSession(context: Context): Pair<String, LocalDateTime>? {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val wasCanceled = prefs.getBoolean(KEY_WAS_CANCELED, false)

            if (!wasCanceled) return null

            val scheduleId = prefs.getString(KEY_CANCELED_SCHEDULE_ID, null) ?: return null
            val startTimeStr = prefs.getString(KEY_CANCELED_START_TIME, null) ?: return null

            return try {
                scheduleId to LocalDateTime.parse(startTimeStr)
            } catch (e: Exception) {
                null
            }
        }

        fun clearCanceledSession(context: Context) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().apply {
                remove(KEY_CANCELED_SCHEDULE_ID)
                remove(KEY_CANCELED_START_TIME)
                putBoolean(KEY_WAS_CANCELED, false)
                apply()
            }
        }
    }

    private var scheduleId: String? = null
    private var startTime: LocalDateTime? = null
    private lateinit var alarmManager: AlarmManager
    private lateinit var wakeLock: PowerManager.WakeLock

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "SleepApp::SessionWakeLock"
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_SESSION -> {
                scheduleId = intent.getStringExtra(EXTRA_SCHEDULE_ID)
                val startTimeStr = intent.getStringExtra(EXTRA_START_TIME)
                startTime = LocalDateTime.parse(startTimeStr)

                saveSessionState(scheduleId!!, startTime!!, true)

                if (!wakeLock.isHeld) {
                    wakeLock.acquire(24 * 60 * 60 * 1000L)
                }

                startForeground(NOTIFICATION_ID, buildNotification(0, 0))
                scheduleNextUpdate()
            }

            ACTION_UPDATE_TIME -> {
                updateNotification()
                scheduleNextUpdate()
            }

            ACTION_STOP_SESSION -> {
                stopSession()
            }

            ACTION_WAKE_UP -> {
                val activeSession = getActiveSession(this)
                if (activeSession != null) {
                    val start = activeSession.second
                    val now = LocalDateTime.now()
                    val durationMinutes = ChronoUnit.MINUTES.between(start, now)

                    val wakeUpIntent = Intent(this, MainMenuActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        putExtra("wake_up_action", true)
                        putExtra("duration_minutes", durationMinutes)
                        putExtra("schedule_id", activeSession.first)
                    }
                    startActivity(wakeUpIntent)
                }
            }
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Sleep Session",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows ongoing sleep session"
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(hours: Long, minutes: Long): Notification {
        val openIntent = Intent(this, MainMenuActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("open_sleep_session", true)
        }

        val openPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val wakeUpIntent = Intent(this, SleepSessionService::class.java).apply {
            action = ACTION_WAKE_UP
        }

        val wakeUpPendingIntent = PendingIntent.getService(
            this,
            1,
            wakeUpIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Sleep Session Active")
            .setContentText("Sleeping: ${hours}h ${minutes}m")
            .setSmallIcon(R.drawable.ic_notification)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openPendingIntent)
            .addAction(
                R.drawable.ic_notification,
                "Wake Up",
                wakeUpPendingIntent
            )
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun updateNotification() {
        val start = startTime ?: return
        val now = LocalDateTime.now()
        val elapsedMinutes = ChronoUnit.MINUTES.between(start, now)
        val hours = elapsedMinutes / 60
        val minutes = elapsedMinutes % 60

        val notification = buildNotification(hours, minutes)
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun scheduleNextUpdate() {
        val updateIntent = Intent(this, SleepSessionService::class.java).apply {
            action = ACTION_UPDATE_TIME
        }

        val pendingIntent = PendingIntent.getService(
            this,
            0,
            updateIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerTime = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(30)

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerTime,
            pendingIntent
        )
    }

    private fun stopSession() {
        cancelScheduledUpdates()
        saveSessionState(null, null, false)

        if (wakeLock.isHeld) {
            wakeLock.release()
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun cancelScheduledUpdates() {
        val updateIntent = Intent(this, SleepSessionService::class.java).apply {
            action = ACTION_UPDATE_TIME
        }

        val pendingIntent = PendingIntent.getService(
            this,
            0,
            updateIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )

        pendingIntent?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
    }

    private fun saveSessionState(scheduleId: String?, startTime: LocalDateTime?, isActive: Boolean) {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            putBoolean(KEY_IS_ACTIVE, isActive)
            putString(KEY_SCHEDULE_ID, scheduleId)
            putString(KEY_START_TIME, startTime?.toString())
            apply()
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val scheduleId = this.scheduleId ?: prefs.getString(KEY_SCHEDULE_ID, null)
        val startTime = this.startTime ?: kotlin.runCatching {
            prefs.getString(KEY_START_TIME, null)?.let { LocalDateTime.parse(it) }
        }.getOrNull()
        
        if (scheduleId != null && startTime != null) {
            prefs.edit().apply {
                putString(KEY_CANCELED_SCHEDULE_ID, scheduleId)
                putString(KEY_CANCELED_START_TIME, startTime.toString())
                putBoolean(KEY_WAS_CANCELED, true)
                apply()
            }
        }
        
        stopSession()
    }

    override fun onDestroy() {
        cancelScheduledUpdates()
        if (wakeLock.isHeld) {
            wakeLock.release()
        }
        super.onDestroy()
    }
}