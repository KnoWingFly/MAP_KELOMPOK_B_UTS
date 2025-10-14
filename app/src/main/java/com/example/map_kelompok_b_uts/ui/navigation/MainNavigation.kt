package com.example.map_kelompok_b_uts.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Sealed class representing navigation destinations in the app.
 * Each destination has a route, title, and icon.
 */
sealed class Screen(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    /**
     * Dashboard/Home screen - Shows health statistics and overview
     */
    data object Dashboard : Screen(
        route = "dashboard",
        title = "Home",
        icon = Icons.Default.Home
    )

    /**
     * Profile screen - User profile and personal information
     */
    data object Profile : Screen(
        route = "profile",
        title = "Profile",
        icon = Icons.Default.Person
    )

    /**
     * FaceDetection screen - For the F##K ML
     */
    data object FaceDetection : Screen(
        route = "FaceDetection",
        title = "AI Detection",
        icon = Icons.Default.CameraAlt
    )

    /**
     * Settings screen - App settings and preferences
     */
    data object Settings : Screen(
        route = "settings",
        title = "Settings",
        icon = Icons.Default.Settings
    )

    /**
     * More screen - Additional features and options
     */
    data object More : Screen(
        route = "more",
        title = "More",
        icon = Icons.Default.MoreHoriz
    )
}

/**
 * List of all bottom navigation items in order
 */
val bottomNavItems = listOf(
    Screen.Dashboard,
    Screen.FaceDetection,
    Screen.More,
    Screen.Settings,
    Screen.Profile
)