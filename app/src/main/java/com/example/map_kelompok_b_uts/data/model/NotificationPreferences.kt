package com.example.map_kelompok_b_uts.data.model

/*================================== Notification Preferences ==================================*/

/** User preferences for general app notifications (e.g., sleep reminders) */
data class NotificationPreferences(
    val isEnabled: Boolean = true,
    val reminderValue: Int = 15,               // How far in advance to notify
    val reminderUnit: TimeUnit = TimeUnit.MINUTES
)

/** Time unit options for notification scheduling */
enum class TimeUnit(val label: String) {
    MINUTES("Minutes"),
    HOURS("Hours")
}