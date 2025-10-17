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
 * Sealed class representing navigation destinations in the app.
 */
sealed class Screen(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    data object Dashboard : Screen(
        route = "dashboard",
        title = "Home",
        icon = Icons.Default.Home
    )

    data object Profile : Screen(
        route = "profile",
        title = "Profile",
        icon = Icons.Default.Person
    )

    data object FaceDetection : Screen(
        route = "face_detection",
        title = "AI Detection",
        icon = Icons.Default.CameraAlt
    )

    data object Wellness : Screen(
        route = "wellness",
        title = "Wellness",
        icon = Icons.Outlined.Spa
    )

    data object Settings : Screen("settings", "Settings", Icons.Default.Settings)
    data object About : Screen("about", "About", Icons.Default.Info)
}

/**
 * List of all bottom navigation items in order
 */
val bottomNavItems = listOf(
    Screen.Dashboard,
    Screen.FaceDetection,
    Screen.Wellness,
    Screen.Profile
)