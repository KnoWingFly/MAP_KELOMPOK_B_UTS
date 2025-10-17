package com.example.map_kelompok_b_uts.data.model

/*================================== Data Models ================================== */

/**
 * Represents a single wellness goal item on the main screen.
 */
data class WellnessGoal(
    val id: String,
    val title: String,
    val description: String,
    val iconType: WellnessIconType,
    // Optional values for tracking progress
    val currentValue: Float = 0f,
    val targetValue: Float = 0f,
    val unit: String = "",
    val lastUpdated: Long = System.currentTimeMillis()
)

/**
 * Defines the specific icon to be used for a wellness goal.
 */
enum class WellnessIconType {
    SLEEP,
    HYDRATION,
    ENERGY,
    HEALTH_REMINDER
}

/*================================== More Explanation ================================== */
/*
 * 1. data class: A concise Kotlin class for holding data, with auto-generated boilerplate like equals(), hashCode(), toString().
 *
 * 2. enum class: A special class that represents a fixed set of constants (in this case, icon types).
 */