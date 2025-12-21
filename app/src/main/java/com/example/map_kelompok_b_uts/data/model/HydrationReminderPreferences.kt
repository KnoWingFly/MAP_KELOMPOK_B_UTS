package com.example.map_kelompok_b_uts.data.model

/*================================== Hydration Reminder Settings ==================================*/

/** User preferences for hydration reminder notifications */
data class HydrationReminderPreferences(
    val isEnabled: Boolean = true,
    val intervalMinutes: Int = 60,       // How often to remind (in minutes)
    val startHour: Int = 8,              // Don't remind before this hour
    val endHour: Int = 22,               // Don't remind after this hour
    val pauseWhenGoalReached: Boolean = true,
    val continueAfterGoal: Boolean = false
)

/** Predefined reminder interval options shown in the settings UI */
enum class ReminderInterval(val minutes: Int, val label: String) {
    THIRTY_MINUTES(30, "30 minutes"),
    ONE_HOUR(60, "1 hour"),
    TWO_HOURS(120, "2 hours"),
    THREE_HOURS(180, "3 hours")
}
