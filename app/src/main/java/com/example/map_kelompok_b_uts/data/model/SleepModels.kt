package com.example.map_kelompok_b_uts.data.model

import com.example.map_kelompok_b_uts.sensors.SensorSnapshot
import org.threeten.bp.LocalDate
import org.threeten.bp.LocalDateTime
import org.threeten.bp.LocalTime

data class SleepQuality(
    val score: Int = 80,
    val averageDuration: String = "6-8 Hours",
    val sleepStatus: String = "Good",
    val lastNightHours: Float = 7.5f
)

data class SleepSchedule(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sleepFrom: LocalTime,
    val sleepTo: LocalTime,
    val isEnabled: Boolean = true,
    val isRecurring: Boolean = true,
    val recurringDays: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7),
    val specificDate: LocalDate? = null
) {
    val time: LocalTime
        get() = sleepFrom
}

data class SleepHistory(
    val id: String = java.util.UUID.randomUUID().toString(),
    val scheduleId: String? = null,
    val startTime: LocalDateTime,
    val endTime: LocalDateTime,
    val durationMinutes: Long,
    val remMinutes: Int,
    val deepSleepMinutes: Int,
    val lightSleepMinutes: Int,
    val awakeMinutes: Int,
    val efficiency: Float,
    val disturbances: Int,
    val sleepCycles: Int,
    val score: Int,
    val category: String,
    val timestamp: LocalDateTime = LocalDateTime.now(),
    val sensorSnapshots: List<SensorSnapshot> = emptyList(),
    val status: String = "COMPLETED"
)

enum class SleepStatus(val label: String, val scoreRange: IntRange) {
    EXCELLENT("Excellent", 90..100),
    GOOD("Good", 75..89),
    FAIR("Fair", 60..74),
    POOR("Poor", 0..59);

    companion object {
        fun fromScore(score: Int): SleepStatus {
            return SleepStatus.entries.first { score in it.scoreRange }
        }
    }
}

enum class SessionStatus {
    COMPLETED,
    EXPIRED,
    CANCELED
}

enum class DayOfWeek(val dayNumber: Int, val shortName: String, val fullName: String) {
    MONDAY(1, "Mon", "Monday"),
    TUESDAY(2, "Tue", "Tuesday"),
    WEDNESDAY(3, "Wed", "Wednesday"),
    THURSDAY(4, "Thu", "Thursday"),
    FRIDAY(5, "Fri", "Friday"),
    SATURDAY(6, "Sat", "Saturday"),
    SUNDAY(7, "Sun", "Sunday");

    companion object {
        fun fromDayNumber(dayNumber: Int): DayOfWeek {
            return DayOfWeek.entries.first { it.dayNumber == dayNumber }
        }
    }
}