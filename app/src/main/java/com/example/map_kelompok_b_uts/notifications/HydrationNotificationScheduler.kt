package com.example.map_kelompok_b_uts.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresPermission
import com.example.map_kelompok_b_uts.data.model.HydrationReminderPreferences
import java.util.Calendar

/*================================== Hydration Notification Scheduler ==================================*/

/**
 * Schedules periodic water reminder notifications using AlarmManager.
 * Respects user preferences like quiet hours and goal-based pausing.
 */
class HydrationNotificationScheduler(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "hydration_reminder_channel"
        const val CHANNEL_NAME = "Hydration Reminders"
        private const val REQUEST_CODE = 2001
    }

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        createNotificationChannel()  // Create the notification channel on init
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminders to drink water throughout the day"
                enableVibration(true)
                enableLights(true)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    @RequiresPermission(Manifest.permission.SCHEDULE_EXACT_ALARM)
    fun scheduleReminder(
        preferences: HydrationReminderPreferences,
        currentCups: Float = 0f,
        targetCups: Float = 8f
    ) {
        cancelReminder()

        if (!preferences.isEnabled) {
            return
        }

        if (preferences.pauseWhenGoalReached && !preferences.continueAfterGoal && currentCups >= targetCups) {
            Log.d("HydrationScheduler", "Goal reached, reminders paused")
            return
        }

        val calendar = Calendar.getInstance()
        val currentHour = calendar.get(Calendar.HOUR_OF_DAY)

        if (currentHour < preferences.startHour) {
            calendar.set(Calendar.HOUR_OF_DAY, preferences.startHour)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
        } else if (currentHour >= preferences.endHour) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
            calendar.set(Calendar.HOUR_OF_DAY, preferences.startHour)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
        } else {
            calendar.add(Calendar.MINUTE, preferences.intervalMinutes)

            if (calendar.get(Calendar.HOUR_OF_DAY) >= preferences.endHour) {
                calendar.add(Calendar.DAY_OF_YEAR, 1)
                calendar.set(Calendar.HOUR_OF_DAY, preferences.startHour)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
            }
        }

        val intent = Intent(context, HydrationNotificationReceiver::class.java).apply {
            putExtra("currentCups", currentCups)
            putExtra("targetCups", targetCups)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            }
            Log.d("HydrationScheduler", "Reminder scheduled for ${calendar.time}")
        } catch (e: Exception) {
            Log.e("HydrationScheduler", "Error scheduling reminder", e)
        }
    }

    fun cancelReminder() {
        val intent = Intent(context, HydrationNotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pendingIntent?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
    }

    fun getNextReminderTime(preferences: HydrationReminderPreferences): String {
        if (!preferences.isEnabled) {
            return "Off"
        }

        val calendar = Calendar.getInstance()
        val currentHour = calendar.get(Calendar.HOUR_OF_DAY)

        if (currentHour < preferences.startHour) {
            return formatTime(preferences.startHour, 0)
        } else if (currentHour >= preferences.endHour) {
            return "Tomorrow"
        } else {
            calendar.add(Calendar.MINUTE, preferences.intervalMinutes)
            return if (calendar.get(Calendar.HOUR_OF_DAY) >= preferences.endHour) {
                "Tomorrow"
            } else {
                val hours = preferences.intervalMinutes / 60
                val minutes = preferences.intervalMinutes % 60
                when {
                    hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
                    hours > 0 -> "${hours}h"
                    else -> "${minutes}m"
                }
            }
        }
    }

    private fun formatTime(hour: Int, minute: Int): String {
        val amPm = if (hour < 12) "AM" else "PM"
        val displayHour = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format("%d:%02d %s", displayHour, minute, amPm)
    }
}
