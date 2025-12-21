package com.example.map_kelompok_b_uts.notifications

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.map_kelompok_b_uts.R
import com.example.map_kelompok_b_uts.data.model.TimeUnit
import org.threeten.bp.LocalTime
import org.threeten.bp.format.DateTimeFormatter
import java.util.Locale

/*================================== Sleep Notification Receiver ==================================*/

/**
 * BroadcastReceiver that fires when a scheduled sleep reminder triggers.
 * Shows a notification reminding the user of their upcoming bedtime.
 */
class SleepNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val sleepFromHour = intent.getIntExtra("sleepFromHour", 22)
        val sleepFromMinute = intent.getIntExtra("sleepFromMinute", 0)
        val reminderValue = intent.getIntExtra("reminderValue", 15)
        val reminderUnitStr = intent.getStringExtra("reminderUnit") ?: "MINUTES"

        val sleepTime = LocalTime.of(sleepFromHour, sleepFromMinute)
        val reminderUnit = try {
            TimeUnit.valueOf(reminderUnitStr)
        } catch (_: Exception) {
            TimeUnit.MINUTES
        }

        val message = buildNotificationMessage(sleepTime, reminderValue, reminderUnit)

        val notification = NotificationCompat.Builder(context, SleepNotificationScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Time to sleep!")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(SleepNotificationScheduler.NOTIFICATION_ID, notification)
    }

    private fun buildNotificationMessage(sleepTime: LocalTime, reminderValue: Int, reminderUnit: TimeUnit): String {
        val formatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.US)
        val formattedTime = sleepTime.format(formatter)

        val timeText = when (reminderUnit) {
            TimeUnit.MINUTES -> {
                if (reminderValue == 1) "1 minute" else "$reminderValue minutes"
            }
            TimeUnit.HOURS -> {
                if (reminderValue == 1) "1 hour" else "$reminderValue hours"
            }
        }

        return "Your sleep schedule starts in $timeText at $formattedTime"
    }
}