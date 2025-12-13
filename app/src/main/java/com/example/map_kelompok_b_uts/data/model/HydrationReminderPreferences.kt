package com.example.map_kelompok_b_uts.data.model

data class HydrationReminderPreferences(
    val isEnabled: Boolean = true,
    val intervalMinutes: Int = 60,
    val startHour: Int = 8,
    val endHour: Int = 22,
    val pauseWhenGoalReached: Boolean = true,
    val continueAfterGoal: Boolean = false
)

enum class ReminderInterval(val minutes: Int, val label: String) {
    THIRTY_MINUTES(30, "30 minutes"),
    ONE_HOUR(60, "1 hour"),
    TWO_HOURS(120, "2 hours"),
    THREE_HOURS(180, "3 hours")
}
