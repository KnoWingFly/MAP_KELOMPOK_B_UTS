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
import com.example.map_kelompok_b_uts.ui.navigation.Screen // Import the centralized Screen class
import com.example.map_kelompok_b_uts.ui.profile.ProfileScreen
import com.example.map_kelompok_b_uts.ui.settings.SettingsScreen
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme
import com.example.map_kelompok_b_uts.ui.wellness.WellnessNavigationWrapper
import com.jakewharton.threetenabp.AndroidThreeTen


/*================================== Main Activity ================================== */
/**
 * The main entry point for the app after a user is authenticated.
 */
class MainMenuActivity : ComponentActivity() {
    private lateinit var authViewModel: AuthViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Allows the app to draw content behind the system bars (status, navigation).
        enableEdgeToEdge()
        AndroidThreeTen.init(this)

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

    // State to hide the bottom bar during an active sleep session.
    var isSleepSessionActive by remember { mutableStateOf(false) }
    // State to hide the bottom bar when the camera is active.
    var isCameraActive by remember { mutableStateOf(false) }

    /*
     * Logic to determine if the bottom navigation bar should be visible.
     * It's hidden on nested screens, during a sleep session, or when the camera is active.
     */
    val isBottomBarVisible = when (currentRoute) {
        Screen.Dashboard.route,
        Screen.Profile.route -> true
        Screen.Wellness.route -> !isSleepSessionActive // Hide if sleep session is active
        Screen.FaceDetection.route -> !isCameraActive // Hide if camera is active
        else -> false // Hide for all other screens (Settings, About, etc.)
    }

    Scaffold(
        bottomBar = {
            if (isBottomBarVisible) {
                BottomNavigationBar(
                    selectedRoute = currentRoute ?: Screen.Dashboard.route,
                    onRouteSelected = { route ->
                        /*
                         * Navigate with specific options to ensure standard bottom nav behavior:
                         * - popUpTo: Clears back stack to avoid multiple copies of screens.
                         * - launchSingleTop: Ensures only one instance of a screen is at the top.
                         * - restoreState: Restores previous state when re-selecting a tab.
                         */
                        navController.navigate(route) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { paddingValues ->
        // NavHost defines the navigation graph, linking routes from our `Screen` class to composables.
        NavHost(
            navController = navController,
            startDestination = Screen.Dashboard.route,
            modifier = Modifier.padding(paddingValues)
        ) {
            // Dashboard destination
            composable(Screen.Dashboard.route) {
                DashboardScreen(
                    email = email,
                    onNavigateToCamera = { navController.navigate(Screen.FaceDetection.route) }
                )
            }

            // Profile destination with navigation to its sub-screens
            composable(Screen.Profile.route) {
                ProfileScreen(
                    email = email,
                    isDarkMode = isDarkMode,
                    onDarkModeChange = onDarkModeChange,
                    onSignOut = onSignOut,
                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                    onNavigateToAbout = { navController.navigate(Screen.About.route) }
                )
            }

            // Face Detection destination
            composable(Screen.FaceDetection.route) {
                FaceDetectionScreen(
                    onCameraStateChange = { isActive -> isCameraActive = isActive }
                )
            }

            // Wellness destination, which handles its own internal navigation
            composable(Screen.Wellness.route) {
                WellnessNavigationWrapper(
                    onNavigateToSleepSession = { isActive ->
                        isSleepSessionActive = isActive // Update state to hide/show bottom bar
                    }
                )
            }

            // Settings destination
            composable(Screen.Settings.route) {
                SettingsScreen(onBackClick = { navController.popBackStack() })
            }

            // About destination
            composable(Screen.About.route) {
                AboutScreen(onBackClick = { navController.popBackStack() })
            }
        }
    }
}


/*================================== More Explanation ================================== */
/*
 * 1. Screen (sealed class): Provides a type-safe, single source of truth for all navigation routes, preventing typos.
 *
 * 2. collectAsStateWithLifecycle: Safely collects values from a Flow and represents them as Compose State in a lifecycle-aware manner.
 *
 * 3. LaunchedEffect: A composable for running side-effects (like navigation) when a key state changes.
 *
 * 4. NavHost: A Composable that hosts a navigation graph, swapping out screen composables based on the current route.
 *
 * 5. popUpTo, launchSingleTop, restoreState: Navigation options that create a standard, non-stacking behavior for bottom navigation bars.
 *
 * 6. enableEdgeToEdge: An AndroidX API that lets the app UI draw under the system status and navigation bars for a modern look.
 */