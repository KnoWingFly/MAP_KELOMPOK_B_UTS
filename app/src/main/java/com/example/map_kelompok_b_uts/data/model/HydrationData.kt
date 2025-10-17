package com.example.map_kelompok_b_uts.data.model
/*================================== Data Models ================================== */

/** Represents all hydration data for a single day */
data class HydrationData(
    val date: String,
    val currentCups: Float = 0f,
    val targetCups: Float = 8f,
    val sessions: List<HydrationSession> = emptyList()
) {
    val percentage: Int
        // Calculate progress percentage, capped at 100
        get() = ((currentCups / targetCups) * 100).toInt().coerceIn(0, 100)

    val cupsLeft: Float
        // Calculate remaining cups, won't go below 0
        get() = (targetCups - currentCups).coerceAtLeast(0f)
}

/** Represents a single instance of drinking water */
data class HydrationSession(
    val timestamp: Long,
    val cupsAdded: Float,
    val hour: Int
)

/** Represents the status of a weekly challenge */
data class WeeklyChallenge(
    val level: String,
    val completed: Boolean
)

/** Aggregates total water intake for a specific hour */
data class HourlyIntake(
    val hour: Int,
    val cups: Float
)

/*================================== More Explanation ================================== */
/*
 * * 1. data class: Special class for holding data, auto-generates useful functions.
 *
 * * 2. get(): Defines a custom getter. This value is recalculated every time it's accessed.
 *
 * * 3. coerceIn(min, max): Ensures a value stays within the specified min/max range.
 *
 * * 4. coerceAtLeast(min): Ensures a value is never less than the specified minimum.
 *
 */