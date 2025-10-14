package com.example.map_kelompok_b_uts.data.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/*================================== Data Models ================================== */

/**
 * Represents a single health statistic card for the UI. (Values are currently placeholders)
 */
data class HealthStat(
    val title: String,
    val value: String,
    val unit: String,
    val icon: ImageVector,
    val progress: Float = 0f, // Progress towards a target, from 0.0 to 1.0
    val target: String = "", // Optional target value to display
    val gradientColors: List<Color> = emptyList() // Colors for the card's background gradient
)

/*================================== More Explanation ================================== */
/*
 * 1. data class: A concise Kotlin class for holding data, auto-generates useful methods.
 *
 * 2. ImageVector: Represents a scalable vector graphic in Jetpack Compose.
 *
 * 3. Color: A class from the Compose UI library to represent colors.
 */