package com.example.map_kelompok_b_uts.data.model

import org.threeten.bp.LocalDate
import org.threeten.bp.LocalTime

/** Data class representing sleep quality information. */
data class SleepQuality(
    val score: Int = 80,
    val averageDuration: String = "6-8 Hours",
    val sleepStatus: String = "Good",
    val lastNightHours: Float = 7.5f
)

/** Data class representing a sleep schedule with recurring or one-time options. */
data class SleepSchedule(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sleepFrom: LocalTime,
    val sleepTo: LocalTime,
    val isEnabled: Boolean = true,
    val isRecurring: Boolean = true,
    val recurringDays: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7),
    val specificDate: LocalDate? = null
) {
    /** Legacy time property for backward compatibility. */
    val time: LocalTime
        get() = sleepFrom
}

/** Enum class for sleep quality status levels. */
enum class SleepStatus(val label: String, val scoreRange: IntRange) {
    EXCELLENT("Excellent", 90..100),
    GOOD("Good", 75..89),
    FAIR("Fair", 60..74),
    POOR("Poor", 0..59);

    companion object {
        /** Gets the sleep status based on score. */
        fun fromScore(score: Int): SleepStatus {
            return SleepStatus.entries.first { score in it.scoreRange }
        }
    }
}

/** Enum representing days of the week for sleep schedules. */
enum class DayOfWeek(val dayNumber: Int, val shortName: String, val fullName: String) {
    MONDAY(1, "Mon", "Monday"),
    TUESDAY(2, "Tue", "Tuesday"),
    WEDNESDAY(3, "Wed", "Wednesday"),
    THURSDAY(4, "Thu", "Thursday"),
    FRIDAY(5, "Fri", "Friday"),
    SATURDAY(6, "Sat", "Saturday"),
    SUNDAY(7, "Sun", "Sunday");

    companion object {
        /** Gets DayOfWeek from day number. */
        fun fromDayNumber(dayNumber: Int): DayOfWeek {
            return DayOfWeek.entries.first { it.dayNumber == dayNumber }
        }
    }
}