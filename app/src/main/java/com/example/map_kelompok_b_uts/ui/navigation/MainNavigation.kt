package com.example.map_kelompok_b_uts.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Sealed class representing all navigation destinations in the app.
 */
sealed class Screen(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    /**
     * Dashboard screen - Main home screen showing overview of user's health metrics
     */
    data object Dashboard : Screen(
        route = "dashboard",
        title = "Home",
        icon = Icons.Default.Home
    )

    /**
     * Profile screen - User profile and settings access
     */
    data object Profile : Screen(
        route = "profile",
        title = "Profile",
        icon = Icons.Default.Person
    )

    /**
     * Face Detection screen - AI-based mood detection through camera
     */
    data object FaceDetection : Screen(
        route = "face_detection",
        title = "AI Detection",
        icon = Icons.Default.CameraAlt
    )

    /**
     * Wellness screen - Hub for all wellness features
     */
    data object Wellness : Screen(
        route = "wellness",
        title = "Wellness",
        icon = Icons.Outlined.Spa
    )

    /**
     * Settings screen - App configuration and preferences
     */
    data object Settings : Screen(
        route = "settings",
        title = "Settings",
        icon = Icons.Default.Settings
    )

    /**
     * About screen - App information and credits
     */
    data object About : Screen(
        route = "about",
        title = "About",
        icon = Icons.Default.Info
    )

    /**
     * Direct navigation routes to wellness sub-features.
     */
    data object WellnessHydration : Screen(
        route = "wellness/hydration",
        title = "Hydration",
        icon = Icons.Outlined.Spa
    )

    data object WellnessSleep : Screen(
        route = "wellness/sleep",
        title = "Sleep Quality",
        icon = Icons.Outlined.Spa
    )

    data object WellnessEnergy : Screen(
        route = "wellness/energy",
        title = "Energy Level",
        icon = Icons.Outlined.Spa
    )
}

/**
 * List of all bottom navigation items in display order.
 */
val bottomNavItems = listOf(
    Screen.Dashboard,
    Screen.FaceDetection,
    Screen.Wellness,
    Screen.Profile
)