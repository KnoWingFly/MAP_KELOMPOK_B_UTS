package com.example.map_kelompok_b_uts.ui.main

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import com.example.map_kelompok_b_uts.ui.auth.NavigationDestination
import com.example.map_kelompok_b_uts.ui.dashboard.DashboardScreen
import com.example.map_kelompok_b_uts.ui.main.components.BottomNavigationBar
import com.example.map_kelompok_b_uts.ui.navigation.Screen
import com.example.map_kelompok_b_uts.ui.profile.ProfileScreen
import com.example.map_kelompok_b_uts.ui.settings.SettingsScreen
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme
import com.example.map_kelompok_b_uts.ui.wellness.WellnessNavigationWrapper
import com.jakewharton.threetenabp.AndroidThreeTen
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.dp

/**
 * Main activity holding the app's primary navigation after login.
 */
class MainMenuActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AndroidThreeTen.init(this)

        Log.d("MainMenuActivity", "onCreate called")

        setContent {
            var userSelectedDarkMode by remember { mutableStateOf<Boolean?>(null) }
            val isDarkMode = userSelectedDarkMode ?: isSystemInDarkTheme()

            MAPUTSTheme(darkTheme = isDarkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val authRepository = remember { AuthRepository(this) }
                    val authViewModel: AuthViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        factory = AuthViewModelFactory(authRepository)
                    )

                    val authState by authViewModel.authState.collectAsStateWithLifecycle()
                    val context = LocalContext.current

                    // Add timeout to force show main content if stuck
                    var timeoutReached by remember { mutableStateOf(false) }

                    LaunchedEffect(Unit) {
                        Log.d("MainMenuActivity", "LaunchedEffect: Refreshing profile status")
                        authViewModel.refreshProfileStatus()

                        // Timeout after 5 seconds
                        delay(5000)
                        if (authState.navigationDestination == null) {
                            Log.e("MainMenuActivity", "Timeout reached, forcing MAIN_MENU")
                            timeoutReached = true
                        }
                    }

                    // Log state changes
                    LaunchedEffect(authState) {
                        Log.d("MainMenuActivity", "Auth State Changed:")
                        Log.d("MainMenuActivity", "  - isSignedIn: ${authState.isSignedIn}")
                        Log.d("MainMenuActivity", "  - isEmailVerified: ${authState.isEmailVerified}")
                        Log.d("MainMenuActivity", "  - navigationDestination: ${authState.navigationDestination}")
                        Log.d("MainMenuActivity", "  - needsUsername: ${authState.needsUsername}")
                        Log.d("MainMenuActivity", "  - needsHealthProfile: ${authState.needsHealthProfile}")
                    }

                    LaunchedEffect(authState.isSignedIn) {
                        if (!authState.isSignedIn) {
                            Log.d("MainMenuActivity", "User not signed in, navigating to AuthActivity")
                            val intent = Intent(context, AuthActivity::class.java)
                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            context.startActivity(intent)
                            (context as? ComponentActivity)?.finish()
                        }
                    }

                    if (authState.isSignedIn) {
                        if (!authState.isEmailVerified) {
                            Log.d("MainMenuActivity", "Email not verified, navigating to AuthActivity")
                            LaunchedEffect(Unit) {
                                val intent = Intent(context, AuthActivity::class.java)
                                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                context.startActivity(intent)
                                (context as? ComponentActivity)?.finish()
                            }
                        }
                        else {
                            LaunchedEffect(authState.navigationDestination) {
                                authState.navigationDestination?.let { destination ->
                                    Log.d("MainMenuActivity", "Navigation destination: $destination")
                                    when (destination) {
                                        NavigationDestination.USERNAME_SETUP -> {
                                            Log.d("MainMenuActivity", "Navigating to UsernameSetupActivity")
                                            val intent = Intent(context, com.example.map_kelompok_b_uts.ui.profile.UsernameSetupActivity::class.java)
                                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                            context.startActivity(intent)
                                            (context as? ComponentActivity)?.finish()
                                        }
                                        NavigationDestination.HEALTH_PROFILE -> {
                                            Log.d("MainMenuActivity", "Navigating to HealthProfileActivity")
                                            val intent = Intent(context, com.example.map_kelompok_b_uts.ui.profile.HealthProfileActivity::class.java)
                                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                            context.startActivity(intent)
                                            (context as? ComponentActivity)?.finish()
                                        }
                                        NavigationDestination.MAIN_MENU -> {
                                            Log.d("MainMenuActivity", "Staying in MainActivity - destination is MAIN_MENU")
                                            // Don't clear navigation destination when staying in MainActivity
                                        }
                                    }
                                }
                            }

                            // Show main content if destination is MAIN_MENU (removed timeout check)
                            if (authState.navigationDestination == NavigationDestination.MAIN_MENU) {
                                Log.d("MainMenuActivity", "Showing main content")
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
                            else {
                                // Show loading while checking profile status
                                Log.d("MainMenuActivity", "Showing loading indicator")
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        CircularProgressIndicator()
                                        Text(
                                            text = "Loading your profile...",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        if (timeoutReached) {
                                            Text(
                                                text = "Taking longer than expected...",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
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