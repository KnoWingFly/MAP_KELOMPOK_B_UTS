package com.example.map_kelompok_b_uts.notifications

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.map_kelompok_b_uts.R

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

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Time to drink water! 💧")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)
    }
}
