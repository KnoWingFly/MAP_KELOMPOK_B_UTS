package com.example.map_kelompok_b_uts.ui.healthreminder

import androidx.annotation.DrawableRes

/*================================== Data Model ================================== */

/**
 * Represents a single health reminder item in the list.
 */
data class HealthReminderItem(
    val id: Int,
    val title: String,
    val subtitle: String,
    @DrawableRes val imageResId: Int
)

/*================================== More Explanation ================================== */
/*
 * 1. data class: A concise way to create classes that just hold data.
 *
 * 2. @DrawableRes: An annotation that indicates an Int parameter is expected to be a drawable resource reference (e.g., R.drawable.image).
 */