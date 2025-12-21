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
import com.example.map_kelompok_b_uts.data.model.NotificationPreferences
import com.example.map_kelompok_b_uts.data.model.SleepSchedule
import com.example.map_kelompok_b_uts.data.model.TimeUnit
import org.threeten.bp.LocalDate
import org.threeten.bp.LocalDateTime
import org.threeten.bp.ZoneId

/*================================== Sleep Notification Scheduler ==================================*/

/**
 * Schedules bedtime reminder notifications based on user's sleep schedules.
 * Handles both recurring and one-time schedules.
 */
class SleepNotificationScheduler(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "sleep_schedule_channel"
        const val CHANNEL_NAME = "Sleep Schedule Notifications"
        const val NOTIFICATION_ID = 1001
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
                description = "Notifications for upcoming sleep schedules"
                enableVibration(true)
                enableLights(true)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun scheduleNotifications(
        schedules: List<SleepSchedule>,
        preferences: NotificationPreferences
    ) {
        cancelAllNotifications()

        if (!preferences.isEnabled || schedules.isEmpty()) {
            return
        }

        val now = LocalDateTime.now()
        val upcomingSchedules = mutableListOf<Pair<LocalDateTime, SleepSchedule>>()

        for (schedule in schedules) {
            if (!schedule.isEnabled) continue

            if (schedule.isRecurring) {
                for (i in 0..6) {
                    val date = LocalDate.now().plusDays(i.toLong())
                    val dayOfWeekInt = date.dayOfWeek.value

                    if (schedule.recurringDays.contains(dayOfWeekInt)) {
                        val scheduledDateTime = LocalDateTime.of(date, schedule.sleepFrom)
                        if (scheduledDateTime.isAfter(now)) {
                            upcomingSchedules.add(scheduledDateTime to schedule)
                        }
                    }
                }
            } else {
                schedule.specificDate?.let { date ->
                    val scheduledDateTime = LocalDateTime.of(date, schedule.sleepFrom)
                    if (scheduledDateTime.isAfter(now)) {
                        upcomingSchedules.add(scheduledDateTime to schedule)
                    }
                }
            }
        }

        upcomingSchedules.sortBy { it.first }

        val groupedByTime = upcomingSchedules.groupBy { it.first }

        groupedByTime.forEach { (scheduledDateTime, schedulesAtTime) ->
            val schedule = schedulesAtTime.first().second
            scheduleNotification(scheduledDateTime, schedule, preferences)
        }
    }

    @RequiresPermission(Manifest.permission.SCHEDULE_EXACT_ALARM)
    private fun scheduleNotification(
        scheduledDateTime: LocalDateTime,
        schedule: SleepSchedule,
        preferences: NotificationPreferences
    ) {
        val reminderMinutes = when (preferences.reminderUnit) {
            TimeUnit.MINUTES -> preferences.reminderValue.toLong()
            TimeUnit.HOURS -> preferences.reminderValue.toLong() * 60
        }

        val notificationDateTime = scheduledDateTime.minusMinutes(reminderMinutes)
        val now = LocalDateTime.now()

        if (notificationDateTime.isBefore(now) || notificationDateTime.isEqual(now)) {
            return
        }

        val triggerTime = notificationDateTime
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val intent = Intent(context, SleepNotificationReceiver::class.java).apply {
            putExtra("scheduleId", schedule.id)
            putExtra("sleepFromHour", schedule.sleepFrom.hour)
            putExtra("sleepFromMinute", schedule.sleepFrom.minute)
            putExtra("reminderValue", preferences.reminderValue)
            putExtra("reminderUnit", preferences.reminderUnit.name)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            schedule.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
            }
        } catch (e: Exception) {
            Log.e("SleepNotificationScheduler", "Error scheduling notification", e)
        }
    }

    fun cancelAllNotifications() {
        val intent = Intent(context, SleepNotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pendingIntent?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
    }

    fun cancelNotification(scheduleId: String) {
        val intent = Intent(context, SleepNotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            scheduleId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pendingIntent?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
    }
}