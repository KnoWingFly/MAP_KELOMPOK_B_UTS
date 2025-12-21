package com.example.map_kelompok_b_uts.data.model

/*================================== Hydration Data Models ==================================*/

/** Holds daily hydration tracking data including cups consumed and related sessions */
data class HydrationData(
    val date: String,
    val currentCups: Float = 0f,
    val targetCups: Float = 15.5f,
    val sessions: List<HydrationSession> = emptyList()
) {
    // Calculates current progress as a percentage (0-100)
    val percentage: Int
        get() = ((currentCups / targetCups) * 100).toInt().coerceIn(0, 100)

    // How many cups remaining to reach the daily target
    val cupsLeft: Float
        get() = (targetCups - currentCups).coerceAtLeast(0f)
}

/** A single water intake session recorded at a specific time */
data class HydrationSession(
    val timestamp: Long,
    val cupsAdded: Float,
    val hour: Int
)

/** Tracks user's participation in weekly hydration challenges */
data class WeeklyChallenge(
    val level: String,
    val completed: Boolean
)

/** Water intake grouped by hour of the day */
data class HourlyIntake(
    val hour: Int,
    val cups: Float
)

/** Stores user's hydration goal settings */
data class HydrationSettings(
    val targetCups: Float,
    val lastUpdated: Long
)

/** Comparison of water intake between current and previous week */
data class WeeklyStats(
    val currentWeekCups: Float,
    val lastWeekCups: Float,
    val progressPercentage: Int
)