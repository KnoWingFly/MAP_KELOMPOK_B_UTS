package com.example.map_kelompok_b_uts.notifications

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.map_kelompok_b_uts.R
import com.example.map_kelompok_b_uts.data.repository.HydrationRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class HydrationNotificationReceiver : BroadcastReceiver() {

    companion object {
        const val CHANNEL_ID = "hydration_reminder_channel"
        const val NOTIFICATION_ID = 2001
    }

    override fun onReceive(context: Context, intent: Intent) {
        val currentCups = intent.getFloatExtra("currentCups", 0f)
        val targetCups = intent.getFloatExtra("targetCups", 8f)
        val cupsRemaining = (targetCups - currentCups).coerceAtLeast(0f)

        val message = if (cupsRemaining > 0) {
            "You've had %.1f cups today. %.1f more to reach your goal! 💪".format(currentCups, cupsRemaining)
        } else {
            "Great job! You've reached your daily goal! Keep it up! 🎉"
        }

        // Notification is NOT ongoing/foreground - can be swiped away
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Time to drink water! 💧")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setOngoing(false) // Ensures notification can be dismissed
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)

        // Schedule next periodic reminder
        rescheduleNextReminder(context)
    }

    private fun rescheduleNextReminder(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val hydrationRepository = HydrationRepository()
                val preferences = hydrationRepository.getHydrationReminderPreferences()
                
                // Get current hydration data using date range for today
                val today = java.util.Date()
                val sessionsPairs = hydrationRepository.getSessionsForDateRange(today, today)
                // sessionsPairs is List<Pair<String, List<HydrationSession>>>
                val allSessions = sessionsPairs.flatMap { pair -> pair.second }
                val currentCups = allSessions.sumOf { session -> session.cupsAdded.toDouble() }.toFloat()
                
                // Get target from settings
                val settings = hydrationRepository.getOrCreateHydrationSettings()
                val targetCups = settings.targetCups
                
                // Schedule next reminder
                val scheduler = HydrationNotificationScheduler(context)
                scheduler.scheduleReminder(
                    preferences = preferences,
                    currentCups = currentCups,
                    targetCups = targetCups
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
