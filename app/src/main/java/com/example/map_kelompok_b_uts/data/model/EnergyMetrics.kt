package com.example.map_kelompok_b_uts.data.model

/*================================== Data Models ================================== */

/** Represents the detailed metrics of an energy/activity tracking session */
data class EnergyMetrics(
    val stepsCount: Int,
    val stepsGoal: Int,
    val durationMinutes: Int,
    val durationSeconds: Int,
    val distanceKm: Float,
    val caloriesKcal: Int,
    val timestamp: Long = System.currentTimeMillis()
)

/** Represents a historical record of an energy tracking session for a specific date */
data class EnergyHistory(
    val id: String,
    val date: String,
    val metrics: EnergyMetrics
)

/*================================== More Explanation ================================== */
/*
 * 1. data class: A special Kotlin class designed for holding data. It automatically generates useful functions like equals(), hashCode(), and toString().
 */