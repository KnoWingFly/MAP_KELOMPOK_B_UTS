package com.example.map_kelompok_b_uts.ui.main

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.map_kelompok_b_uts.data.repo.AuthRepository
import com.example.map_kelompok_b_uts.detection.face.FaceDetectionScreen
import com.example.map_kelompok_b_uts.ui.about.AboutScreen
import com.example.map_kelompok_b_uts.ui.auth.AuthActivity
import com.example.map_kelompok_b_uts.ui.auth.AuthViewModel
import com.example.map_kelompok_b_uts.ui.auth.AuthViewModelFactory
import com.example.map_kelompok_b_uts.ui.dashboard.DashboardScreen
import com.example.map_kelompok_b_uts.ui.main.components.BottomNavigationBar
import com.example.map_kelompok_b_uts.ui.more.MoreScreen
import com.example.map_kelompok_b_uts.ui.profile.ProfileScreen
import com.example.map_kelompok_b_uts.ui.settings.SettingsScreen
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme
import com.jakewharton.threetenabp.AndroidThreeTen

/*================================== Navigation Routes ================================== */
/**
 * Defines all possible navigation routes in the app for type-safe navigation.
 */
sealed class AppScreen(val route: String) {
    data object Dashboard : AppScreen("dashboard")
    data object Profile : AppScreen("profile")
    data object FaceDetection : AppScreen("face_detection")
    data object More : AppScreen("more")
    data object Settings : AppScreen("settings")
    data object About : AppScreen("about")
}

/*================================== Main Activity ================================== */
/**
 * The main entry point for the app after a user is authenticated.
 */
class MainMenuActivity : ComponentActivity() {
    private lateinit var authViewModel: AuthViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        // Allows the app to draw content behind the system bars (status, navigation).
        enableEdgeToEdge()
        // Initializes a time library for older Android versions.
        AndroidThreeTen.init(this)
        super.onCreate(savedInstanceState)

        // Set up ViewModel to manage authentication state.
        val authRepository = AuthRepository(this)
        authViewModel = ViewModelProvider(this, AuthViewModelFactory(authRepository))[AuthViewModel::class.java]

        setContent {
            // Allows user to override system dark mode setting. `null` means use system default.
            var userSelectedDarkMode by remember { mutableStateOf<Boolean?>(null) }
            val isDarkMode = userSelectedDarkMode ?: isSystemInDarkTheme()

            MAPUTSTheme(darkTheme = isDarkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Observe authentication state in a lifecycle-aware way.
                    val authState by authViewModel.authState.collectAsStateWithLifecycle()
                    val context = LocalContext.current

                    /*
                     * A side-effect that runs whenever the sign-in state changes.
                     */
                    LaunchedEffect(authState.isSignedIn) {
                        if (!authState.isSignedIn) {
                            val intent = Intent(context, AuthActivity::class.java)
                            context.startActivity(intent)
                            (context as? ComponentActivity)?.finish()
                        }
                    }

                    // Only show the main app content if the user is authenticated.
                    if (authState.isSignedIn) {
                        MainMenuContent(
                            email = authState.user?.email,
                            isDarkMode = isDarkMode,
                            onDarkModeChange = { userChoice ->
                                userSelectedDarkMode = userChoice
                            },
                            onSignOut = {
                                authViewModel.signOut()
                            }
                        )
                    }
                }
            }
        }
    }
}

/*================================== Main Content UI ================================== */
/**
 * The core UI structure containing the Scaffold, Bottom Navigation, and NavHost.
 */
@Composable
fun MainMenuContent(
    email: String?,
    isDarkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    // Manages app navigation state and back stack.
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // State to track if the camera is active, used to hide the bottom bar.
    var isCameraActive by remember { mutableStateOf(false) }

    // Logic to determine if the bottom navigation bar should be visible.
    val isBottomBarVisible = when (currentRoute) {
        AppScreen.Dashboard.route,
        AppScreen.Profile.route,
        AppScreen.More.route -> true
        AppScreen.FaceDetection.route -> !isCameraActive // Hide when camera preview is on
        else -> false // Hide for nested screens like Settings and About
    }

    Scaffold(
        bottomBar = {
            if (isBottomBarVisible) {
                BottomNavigationBar(
                    selectedRoute = currentRoute ?: AppScreen.Dashboard.route,
                    onRouteSelected = { route ->
                        // Navigate with options to ensure correct bottom nav behavior.
                        navController.navigate(route) {
                            // Pop up to the start destination to avoid building a large back stack.
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            // Avoid multiple copies of the same screen.
                            launchSingleTop = true
                            // Restore state when re-selecting a bottom nav item.
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { paddingValues ->
        // Defines the navigation graph for the app.
        NavHost(
            navController = navController,
            startDestination = AppScreen.Dashboard.route,
            modifier = Modifier.padding(paddingValues)
        ) {
            // Dashboard screen destination
            composable(AppScreen.Dashboard.route) {
                DashboardScreen(
                    email = email,
                    onNavigateToCamera = { navController.navigate(AppScreen.FaceDetection.route) }
                )
            }

            // Profile screen destination
            composable(AppScreen.Profile.route) {
                ProfileScreen(
                    email = email,
                    isDarkMode = isDarkMode,
                    onDarkModeChange = onDarkModeChange,
                    onSignOut = onSignOut,
                    onNavigateToSettings = { navController.navigate(AppScreen.Settings.route) },
                    onNavigateToAbout = { navController.navigate(AppScreen.About.route) }
                )
            }

            // Face Detection screen destination
            composable(AppScreen.FaceDetection.route) {
                FaceDetectionScreen(
                    onCameraStateChange = { isActive -> isCameraActive = isActive }
                )
            }

            // More screen destination
            composable(AppScreen.More.route) {
                MoreScreen()
            }

            // Settings screen destination (nested)
            composable(AppScreen.Settings.route) {
                SettingsScreen(onBackClick = { navController.popBackStack() })
            }

            // About screen destination (nested)
            composable(AppScreen.About.route) {
                AboutScreen(onBackClick = { navController.popBackStack() })
            }
        }
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. sealed class: A class that restricts inheritance, perfect for defining a fixed set of states or types, like navigation routes.
 *
 * 2. enableEdgeToEdge: An AndroidX API that makes the app UI go fullscreen, drawing under the system status and navigation bars.
 *
 * 3. collectAsStateWithLifecycle: Safely collects values from a Flow and represents them as Compose State in a lifecycle-aware manner.
 *
 * 4. LaunchedEffect: A composable for running suspend functions (side-effects) when the composable enters the composition, and cancels them when it leaves.
 *
 * 5. NavHost: A Composable that hosts a navigation graph, swapping out different screen composables based on the current route.
 *
 * 6. popUpTo, launchSingleTop, restoreState: Navigation options that create a standard, non-stacking behavior for bottom navigation bars.
 *
 * 7. ViewModelProvider: A utility class that provides ViewModels, handling their lifecycle and ensuring a single instance is used.
 */