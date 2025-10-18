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
import com.example.map_kelompok_b_uts.ui.navigation.Screen
import com.example.map_kelompok_b_uts.ui.profile.ProfileScreen
import com.example.map_kelompok_b_uts.ui.settings.SettingsScreen
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme
import com.example.map_kelompok_b_uts.ui.wellness.WellnessNavigationWrapper
import com.jakewharton.threetenabp.AndroidThreeTen

/**
 * Main activity holding the app's primary navigation after login.
 */
class MainMenuActivity : ComponentActivity() {
    private lateinit var authViewModel: AuthViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Draw content behind system bars (status bar, nav bar)
        enableEdgeToEdge()
        // Init backported time library for older Android versions
        AndroidThreeTen.init(this)

        // Setup ViewModel with its repository
        val authRepository = AuthRepository(this)
        authViewModel = ViewModelProvider(this, AuthViewModelFactory(authRepository))[AuthViewModel::class.java]

        setContent {
            // `null` = use system, `true`/`false` = user's override
            var userSelectedDarkMode by remember { mutableStateOf<Boolean?>(null) }
            // Use user's choice if set, otherwise default to system theme
            val isDarkMode = userSelectedDarkMode ?: isSystemInDarkTheme()

            MAPUTSTheme(darkTheme = isDarkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Observe auth state changes safely with lifecycle
                    val authState by authViewModel.authState.collectAsStateWithLifecycle()
                    val context = LocalContext.current

                    // Triggers when authState.isSignedIn changes
                    LaunchedEffect(authState.isSignedIn) {
                        if (!authState.isSignedIn) {
                            // If user logs out, redirect to AuthActivity
                            val intent = Intent(context, AuthActivity::class.java)
                            context.startActivity(intent)
                            // Finish this activity so user can't go "back" to it
                            (context as? ComponentActivity)?.finish()
                        }
                    }

                    // Only show main content if user is signed in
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

/*================================== Main App Content ================================== */

/**
 * Main UI layout containing the Scaffold, BottomNavigationBar, and NavHost.
 */
@Composable
fun MainMenuContent(
    email: String?,
    isDarkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // States to control bottom bar visibility for full-screen modes
    var isSleepSessionActive by remember { mutableStateOf(false) }
    var isCameraActive by remember { mutableStateOf(false) }

    // Grab the ViewModel for sleep features
    val sleepViewModel: com.example.map_kelompok_b_uts.ui.sleep.SleepViewModel =
        androidx.lifecycle.viewmodel.compose.viewModel()

    /*
     * Logic to show/hide the bottom nav bar.
     * We hide it for full-screen views (camera, sleep session)
     * or for detail screens navigated to from the Profile tab (Settings/About).
     */
    val isBottomBarVisible = when {
        // Main tabs
        currentRoute == Screen.Dashboard.route -> true
        currentRoute == Screen.Profile.route -> true

        // Conditional full-screen tabs
        currentRoute == Screen.Wellness.route -> !isSleepSessionActive
        currentRoute == Screen.FaceDetection.route -> !isCameraActive

        // Nested screens
        currentRoute?.contains("/session/") == true -> false // Active sleep session
        currentRoute == Screen.Settings.route -> false // Profile sub-page
        currentRoute == Screen.About.route -> false // Profile sub-page
        currentRoute?.startsWith("wellness/") == true -> true // Wellness sub-pages

        else -> false
    }

    Scaffold(
        bottomBar = {
            // Only show bar if logic allows
            if (isBottomBarVisible) {
                BottomNavigationBar(
                    selectedRoute = currentRoute ?: Screen.Dashboard.route,
                    onRouteSelected = { route ->
                        navController.navigate(route) {
                            // Pop up to the start destination to avoid building a large stack
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            // Avoid re-launching if already on the selected tab
                            launchSingleTop = true
                            // Restore state when re-selecting a previously selected tab
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { paddingValues ->
        // NavHost holds all the screen destinations
        NavHost(
            navController = navController,
            startDestination = Screen.Dashboard.route,
            modifier = Modifier.padding(paddingValues)
        ) {
            /*---------------- Dashboard Tab ----------------*/
            composable(Screen.Dashboard.route) {
                DashboardScreen(
                    email = email,
                    onNavigateToCamera = {
                        navController.navigate(Screen.FaceDetection.route) {
                            popUpTo(navController.graph.startDestinationId) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNavigateToWellness = { wellnessRoute ->
                        navController.navigate(Screen.Wellness.route) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                        navController.navigate(wellnessRoute) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            /*---------------- Profile Tab ----------------*/
            composable(Screen.Profile.route) {
                ProfileScreen(
                    email = email,
                    isDarkMode = isDarkMode,
                    onDarkModeChange = onDarkModeChange,
                    onSignOut = onSignOut,
                    onNavigateToSettings = {
                        navController.navigate(Screen.Settings.route)
                    },
                    onNavigateToAbout = {
                        navController.navigate(Screen.About.route)
                    }
                )
            }

            /*---------------- Face Detection Tab ----------------*/
            composable(Screen.FaceDetection.route) {
                FaceDetectionScreen(
                    onCameraStateChange = { isActive ->
                        // Update state to hide/show bottom bar
                        isCameraActive = isActive
                    }
                )
            }

            /*---------------- Wellness Tab (Main) ----------------*/
            composable(Screen.Wellness.route) {
                WellnessNavigationWrapper(
                    onNavigateToSleepSession = { isActive ->
                        // Update state to hide/show bottom bar
                        isSleepSessionActive = isActive
                    }
                )
            }

            /*---------------- Wellness Sub-Screens ----------------*/

            // Hydration Detail
            composable(Screen.WellnessHydration.route) {
                com.example.map_kelompok_b_uts.ui.hydration.HydrationDetailScreen(
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }

            // Sleep Detail
            composable(Screen.WellnessSleep.route) {
                com.example.map_kelompok_b_uts.ui.sleep.SleepQualityScreen(
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onScheduleClick = {
                        navController.navigate(Screen.WellnessSleep.route + "/schedule")
                    },
                    viewModel = sleepViewModel
                )
            }

            // Sleep Schedule List
            composable(Screen.WellnessSleep.route + "/schedule") {
                com.example.map_kelompok_b_uts.ui.sleep.SleepScheduleScreen(
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onAddScheduleClick = {
                        navController.navigate(Screen.WellnessSleep.route + "/add_schedule")
                    },
                    onStartSleepClick = { scheduleId ->
                        // Tell VM to start tracking, then navigate to session screen
                        sleepViewModel.startSleepSession(scheduleId)
                        navController.navigate(Screen.WellnessSleep.route + "/session/$scheduleId")
                    },
                    viewModel = sleepViewModel
                )
            }

            // Add Sleep Schedule
            composable(Screen.WellnessSleep.route + "/add_schedule") {
                com.example.map_kelompok_b_uts.ui.sleep.AddSleepScheduleScreen(
                    onBackClick = {
                        navController.navigateUp()
                    },
                    onScheduleCreated = { schedule ->
                        // Add to VM, then go back to the schedule list
                        sleepViewModel.addSchedule(schedule)
                        navController.navigateUp()
                    }
                )
            }

            // Active Sleep Session (Full-screen)
            composable(Screen.WellnessSleep.route + "/session/{scheduleId}") { backStackEntry ->
                val scheduleId = backStackEntry.arguments?.getString("scheduleId") ?: ""
                val sleepStartTime by sleepViewModel.sleepStartTime.collectAsState()

                // Only show screen if the VM confirms session is active
                sleepStartTime?.let { startTime ->
                    com.example.map_kelompok_b_uts.ui.sleep.SleepSessionScreen(
                        scheduleId = scheduleId,
                        sleepStartTime = startTime,
                        onWakeUp = { durationMinutes ->
                            sleepViewModel.endSleepSession(durationMinutes)
                            // Go to results, removing session screen from back stack
                            navController.navigate(Screen.WellnessSleep.route + "/results/$durationMinutes") {
                                popUpTo(Screen.WellnessSleep.route + "/schedule")
                            }
                        }
                    )
                }
            }

            // Sleep Results
            composable(Screen.WellnessSleep.route + "/results/{durationMinutes}") { backStackEntry ->
                val durationMinutes = backStackEntry.arguments?.getString("durationMinutes")?.toLongOrNull() ?: 0L

                com.example.map_kelompok_b_uts.ui.sleep.SleepResultsScreen(
                    sleepDurationMinutes = durationMinutes,
                    onDismiss = {
                        // Go back to the main sleep detail screen
                        navController.navigate(Screen.WellnessSleep.route) {
                            popUpTo(Screen.WellnessSleep.route) {
                                inclusive = false
                            }
                        }
                    }
                )
            }

            // Energy Detail
            composable(Screen.WellnessEnergy.route) {
                com.example.map_kelompok_b_uts.ui.energy.EnergyLevelScreen(
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onNavigateToTracking = {
                        navController.navigate(Screen.WellnessEnergy.route + "/tracking")
                    }
                )
            }

            // Energy Tracking (Steps)
            composable(Screen.WellnessEnergy.route + "/tracking") {
                com.example.map_kelompok_b_uts.ui.energy.EnergyTrackingScreen(
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }

            /*---------------- Profile Sub-Screens ----------------*/

            composable(Screen.Settings.route) {
                SettingsScreen(
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }

            composable(Screen.About.route) {
                AboutScreen(
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. enableEdgeToEdge: API to make app display full-screen, behind system bars.
 *
 * 2. AndroidThreeTen: A library that backports Java 8 time APIs (LocalDate, etc.) to older Android.
 *
 * 3. collectAsStateWithLifecycle: Collects a Flow as State, aware of lifecycle (e.g., pauses on background).
 *
 * 4. LaunchedEffect(key): A composable that runs a coroutine when 'key' changes.
 *
 * 5. Scaffold: A standard M3 layout component providing slots for top bar, bottom bar, content, etc.
 *
 * 6. NavHost: Composable that defines a navigation graph; swaps content based on routes.
 *
 * 7. launchSingleTop = true: Prevents re-creating a screen if it's already at the top of the stack.
 *
 * 8. popUpTo: Navigation action to remove screens from the back stack up to a specific route.
 */