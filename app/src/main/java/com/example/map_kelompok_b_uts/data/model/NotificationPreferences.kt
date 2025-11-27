package com.example.map_kelompok_b_uts.data.model

data class NotificationPreferences(
    val isEnabled: Boolean = true,
    val reminderValue: Int = 15,
    val reminderUnit: TimeUnit = TimeUnit.MINUTES
)

enum class TimeUnit(val label: String) {
    MINUTES("Minutes"),
    HOURS("Hours")
}