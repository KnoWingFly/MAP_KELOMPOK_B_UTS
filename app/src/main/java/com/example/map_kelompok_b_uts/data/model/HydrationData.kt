package com.example.map_kelompok_b_uts.data.model

data class HydrationData(
    val date: String,
    val currentCups: Float = 0f,
    val targetCups: Float = 15.5f,
    val sessions: List<HydrationSession> = emptyList()
) {
    val percentage: Int
        get() = ((currentCups / targetCups) * 100).toInt().coerceIn(0, 100)

    val cupsLeft: Float
        get() = (targetCups - currentCups).coerceAtLeast(0f)
}

data class HydrationSession(
    val timestamp: Long,
    val cupsAdded: Float,
    val hour: Int
)

data class WeeklyChallenge(
    val level: String,
    val completed: Boolean
)

data class HourlyIntake(
    val hour: Int,
    val cups: Float
)

data class HydrationSettings(
    val targetCups: Float,
    val lastUpdated: Long
)

data class WeeklyStats(
    val currentWeekCups: Float,
    val lastWeekCups: Float,
    val progressPercentage: Int
)