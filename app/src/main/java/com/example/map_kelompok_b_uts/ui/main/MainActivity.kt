package com.example.map_kelompok_b_uts.ui.main

import android.annotation.SuppressLint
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
import com.example.map_kelompok_b_uts.notifications.SleepSessionService
import com.example.map_kelompok_b_uts.services.StepCounterService
import com.example.map_kelompok_b_uts.utils.PermissionHandler
import com.jakewharton.threetenabp.AndroidThreeTen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler

/*================================== Main Activity ==================================*/

/**
 * Primary app activity hosting the main navigation scaffold.
 * Handles authentication state, notification intents, and permissions.
 */
class MainMenuActivity : ComponentActivity() {

    private var pendingWakeUpDuration: Long? = null
    private var isFromNotification = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AndroidThreeTen.init(this)

        Log.d("MainMenuActivity", "onCreate called")

        handleIntent(intent)

        requestPermissionsAndStartService()

        setContent {
            val settingsRepository = remember { com.example.map_kelompok_b_uts.data.repo.SettingsRepository.getInstance(this) }
            val settings by settingsRepository.settings.collectAsStateWithLifecycle()
            val systemDarkTheme = isSystemInDarkTheme()
            val isDarkMode = settings.isDarkMode ?: systemDarkTheme
            val scope = rememberCoroutineScope()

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

                    var timeoutReached by remember { mutableStateOf(false) }
                    var authCheckComplete by remember { mutableStateOf(isFromNotification) }

                    LaunchedEffect(Unit) {
                        Log.d("MainMenuActivity", "LaunchedEffect: Refreshing profile status")

                        if (isFromNotification) {
                            Log.d("MainMenuActivity", "From notification, skipping auth wait")
                            authCheckComplete = true
                        }

                        authViewModel.refreshProfileStatus()

                        if (!isFromNotification) {
                            delay(3000)
                            if (authState.navigationDestination == null) {
                                Log.w("MainMenuActivity", "Timeout reached after 3s")
                                timeoutReached = true
                            }

                            delay(2000)
                            if (authState.navigationDestination == null) {
                                Log.e("MainMenuActivity", "Hard timeout at 5s, assuming MAIN_MENU")
                                authCheckComplete = true
                            }
                        }
                    }

                    LaunchedEffect(authState.navigationDestination) {
                        if (authState.navigationDestination != null) {
                            authCheckComplete = true
                        }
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
                            if (!authCheckComplete) {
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
                                                text = "Almost there...",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            } else {
                                val destination = authState.navigationDestination

                                when {
                                    destination == NavigationDestination.USERNAME_SETUP -> {
                                        Log.d("MainMenuActivity", "Navigating to UsernameSetupActivity")
                                        LaunchedEffect(Unit) {
                                            val intent = Intent(context, com.example.map_kelompok_b_uts.ui.profile.UsernameSetupActivity::class.java)
                                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                            context.startActivity(intent)
                                            (context as? ComponentActivity)?.finish()
                                        }
                                    }
                                    destination == NavigationDestination.HEALTH_PROFILE -> {
                                        Log.d("MainMenuActivity", "Navigating to HealthProfileActivity")
                                        LaunchedEffect(Unit) {
                                            val intent = Intent(context, com.example.map_kelompok_b_uts.ui.profile.HealthProfileActivity::class.java)
                                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                            context.startActivity(intent)
                                            (context as? ComponentActivity)?.finish()
                                        }
                                    }
                                    else -> {
                                        Log.d("MainMenuActivity", "Showing main content")
                                        MainMenuContent(
                                            isDarkMode = isDarkMode,
                                            onDarkModeChange = { userChoice ->
                                                scope.launch {
                                                    settingsRepository.setDarkMode(userChoice)
                                                }
                                            },
                                            onSignOut = {
                                                authViewModel.signOut()
                                            },
                                            pendingWakeUpDuration = pendingWakeUpDuration,
                                            isFromNotification = isFromNotification,
                                            onIntentHandled = {
                                                pendingWakeUpDuration = null
                                                isFromNotification = false
                                            }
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        when {
            intent.getBooleanExtra("wake_up_action", false) -> {
                val durationMinutes = intent.getLongExtra("duration_minutes", 0L)
                Log.d("MainMenuActivity", "Wake up action received: duration=$durationMinutes")
                pendingWakeUpDuration = durationMinutes
                isFromNotification = true
            }
            intent.getBooleanExtra("open_sleep_session", false) -> {
                Log.d("MainMenuActivity", "Open sleep session received")
                isFromNotification = true
            }
            intent.getBooleanExtra("from_hydration_notification", false) -> {
                Log.d("MainMenuActivity", "From hydration notification received")
                isFromNotification = true
            }
        }
    }

    private fun requestPermissionsAndStartService() {
        if (!PermissionHandler.hasActivityRecognitionPermission(this) ||
            !PermissionHandler.hasNotificationPermission(this)) {
            PermissionHandler.requestActivityAndNotificationPermissions(this)
        } else {
            startStepCounterService()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        PermissionHandler.handlePermissionResult(
            requestCode = requestCode,
            grantResults = grantResults,
            onSleepTrackingGranted = {
                Log.d("MainMenuActivity", "Sleep tracking permissions granted")
            },
            onSleepTrackingDenied = {
                Log.w("MainMenuActivity", "Sleep tracking permissions denied")
            },
            onAllPermissionsGranted = {
                Log.d("MainMenuActivity", "Activity/Notification permissions granted")
                startStepCounterService()
            },
            onAllPermissionsDenied = {
                Log.w("MainMenuActivity", "Activity/Notification permissions denied")
            }
        )
    }

    private fun startStepCounterService() {
        if (!StepCounterService.isServiceRunning()) {
            StepCounterService.startService(this)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }
}

@SuppressLint("ContextCastToActivity")
@Composable
fun MainMenuContent(
    isDarkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    pendingWakeUpDuration: Long?,
    isFromNotification: Boolean,
    onIntentHandled: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    var isSleepSessionActive by remember { mutableStateOf(false) }
    var isCameraActive by remember { mutableStateOf(false) }

    val sleepViewModel: com.example.map_kelompok_b_uts.ui.sleep.SleepViewModel =
        androidx.lifecycle.viewmodel.compose.viewModel()
    val mainViewModel: MainViewModel = androidx.lifecycle.viewmodel.compose.viewModel()

    val context = LocalContext.current
    val sleepStartTime by sleepViewModel.sleepStartTime.collectAsState()
    val sleepHistory by sleepViewModel.sleepHistory.collectAsState()
    val username by mainViewModel.username.collectAsState()
    val email by mainViewModel.email.collectAsState()
    val sleepScore by mainViewModel.sleepScore.collectAsState()
    val currentCups by mainViewModel.currentCups.collectAsState()
    val targetCups by mainViewModel.targetCups.collectAsState()

    var hasNavigatedToSession by remember { mutableStateOf(false) }
    var initialNavigationDone by remember { mutableStateOf(false) }

    // Debounced safe back handler to prevent double-click issues
    val safeBackHandler = com.example.map_kelompok_b_uts.utils.rememberSafeBackHandler(
        navController = navController,
        startDestination = Screen.Dashboard.route
    )

    val activity = context as? ComponentActivity
    BackHandler(enabled = true) {
        val canGoBack = navController.previousBackStackEntry != null
        if (canGoBack) {
            safeBackHandler()
        } else {
            activity?.moveTaskToBack(true)
        }
    }

    LaunchedEffect(sleepStartTime, currentRoute) {
        if (initialNavigationDone) return@LaunchedEffect
        if (currentRoute == null) return@LaunchedEffect

        val canceledSession = SleepSessionService.getCanceledSession(context)
        if (canceledSession != null) {
            android.app.AlertDialog.Builder(context)
                .setTitle("Session Canceled")
                .setMessage("Your last sleep session failed because you closed the app. Sleep tracking requires the app to run in the background.")
                .setPositiveButton("OK") { dialog, _ ->
                    SleepSessionService.clearCanceledSession(context)
                    dialog.dismiss()
                }
                .setCancelable(false)
                .show()
        }

        val activeSession = SleepSessionService.getActiveSession(context)

        if (activeSession != null && sleepStartTime != null) {
            Log.d("MainMenuContent", "Active session detected: ${activeSession.first}, currentRoute: $currentRoute")
            Log.d("MainMenuContent", "Sleep start time: ${sleepStartTime}, Current time: ${org.threeten.bp.LocalDateTime.now()}")

            if (pendingWakeUpDuration != null && pendingWakeUpDuration > 0) {
                Log.d("MainMenuContent", "Navigating to results from wake up: $pendingWakeUpDuration minutes")
                sleepViewModel.endSleepSession(pendingWakeUpDuration, shouldSave = true)
                navController.navigate(Screen.WellnessSleep.route + "/results") {
                    popUpTo(Screen.Dashboard.route) {
                        inclusive = false
                    }
                    launchSingleTop = true
                }
                initialNavigationDone = true
                onIntentHandled()
            } else {
                Log.d("MainMenuContent", "Navigating to session: ${activeSession.first}")
                navController.navigate(Screen.WellnessSleep.route + "/session/${activeSession.first}") {
                    popUpTo(Screen.Dashboard.route) {
                        inclusive = false
                    }
                    launchSingleTop = true
                }
                initialNavigationDone = true
                if (isFromNotification) {
                    onIntentHandled()
                }
            }
        } else if (currentRoute == Screen.Dashboard.route && !initialNavigationDone) {
            initialNavigationDone = true
        }
    }

    val isBottomBarVisible = when {
        currentRoute == Screen.Dashboard.route -> true
        currentRoute == Screen.Profile.route -> true
        currentRoute == Screen.Wellness.route -> !isSleepSessionActive
        currentRoute == Screen.FaceDetection.route -> !isCameraActive
        currentRoute?.contains("/session/") == true -> false
        currentRoute?.contains("/results") == true -> false
        currentRoute == Screen.Settings.route -> false
        currentRoute == Screen.About.route -> false
        currentRoute?.startsWith("wellness/") == true -> true
        else -> false
    }

    Scaffold(
        bottomBar = {
            if (isBottomBarVisible) {
                BottomNavigationBar(
                    selectedRoute = currentRoute ?: Screen.Dashboard.route,
                    onRouteSelected = { route ->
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
        NavHost(
            navController = navController,
            startDestination = Screen.Dashboard.route,
            modifier = Modifier.padding(paddingValues)
        ) {
            composable(Screen.Dashboard.route) {
                val hydrationPercentage = if (targetCups > 0) ((currentCups / targetCups) * 100).toInt().coerceAtMost(100) else 0
                DashboardScreen(
                    username = username,
                    sleepScore = sleepScore,
                    hydrationPercentage = hydrationPercentage,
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
                        navController.navigate(wellnessRoute) {
                            popUpTo(Screen.Dashboard.route) {
                                inclusive = false
                            }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToProfile = {
                        navController.navigate(Screen.Profile.route) {
                            popUpTo(navController.graph.startDestinationId) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            composable(Screen.Profile.route) {
                val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
                    contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
                ) {
                    mainViewModel.refreshUsername()
                }

                ProfileScreen(
                    username = username,
                    email = email,
                    isDarkMode = isDarkMode,
                    onDarkModeChange = onDarkModeChange,
                    onSignOut = onSignOut,
                    onNavigateToSettings = {
                        navController.navigate(Screen.Settings.route)
                    },
                    onNavigateToAbout = {
                        navController.navigate(Screen.About.route)
                    },
                    onEditProfile = {
                        val intent = android.content.Intent(
                            context,
                            com.example.map_kelompok_b_uts.ui.profile.EditHealthProfileActivity::class.java
                        )
                        intent.putExtra("isDarkMode", isDarkMode)
                        launcher.launch(intent)
                    }
                )
            }

            composable(Screen.FaceDetection.route) {
                FaceDetectionScreen(
                    onCameraStateChange = { isActive ->
                        isCameraActive = isActive
                    }
                )
            }

            composable(Screen.Wellness.route) {
                WellnessNavigationWrapper(
                    onNavigateToSleepSession = { isActive ->
                        isSleepSessionActive = isActive
                    }

                )
            }

            composable(Screen.WellnessHydration.route) {
                com.example.map_kelompok_b_uts.ui.hydration.HydrationDetailScreen(
                    onBackClick = safeBackHandler
                )
            }

            composable(Screen.WellnessSleep.route) {
                val activity = context as? ComponentActivity
                var permissionsGranted by remember {
                    mutableStateOf(PermissionHandler.checkSleepTrackingPermissions(context))
                }

                LaunchedEffect(Unit) {
                    if (!permissionsGranted && activity != null) {
                        PermissionHandler.requestSleepTrackingPermissions(activity)
                    }
                }

                com.example.map_kelompok_b_uts.ui.sleep.SleepQualityScreen(
                    onBackClick = safeBackHandler,
                    onScheduleClick = {
                        navController.navigate(Screen.WellnessSleep.route + "/schedule")
                    },
                    viewModel = sleepViewModel
                )
            }

            composable(Screen.WellnessSleep.route + "/schedule") {
                com.example.map_kelompok_b_uts.ui.sleep.SleepScheduleScreen(
                    onBackClick = safeBackHandler,
                    onAddScheduleClick = {
                        navController.navigate(Screen.WellnessSleep.route + "/add_schedule")
                    },
                    onStartSleepClick = { scheduleId ->
                        val permissionsGranted = PermissionHandler.checkSleepTrackingPermissions(context)
                        if (permissionsGranted) {
                            sleepViewModel.startSleepSession(scheduleId)
                            navController.navigate(Screen.WellnessSleep.route + "/session/$scheduleId")
                        } else {
                            val activity = context as? ComponentActivity
                            activity?.let {
                                PermissionHandler.requestSleepTrackingPermissions(it)
                            }
                        }
                    },
                    onViewResults = { sleepHistory ->
                        navController.navigate(Screen.WellnessSleep.route + "/results")
                    },
                    viewModel = sleepViewModel
                )
            }

            composable(Screen.WellnessSleep.route + "/add_schedule") {
                com.example.map_kelompok_b_uts.ui.sleep.AddSleepScheduleScreen(
                    onBackClick = {
                        navController.navigateUp()
                    },
                    onScheduleCreated = { schedule ->
                        sleepViewModel.addSchedule(schedule)
                        navController.navigateUp()
                    }
                )
            }

            composable(Screen.WellnessSleep.route + "/session/{scheduleId}") { backStackEntry ->
                val scheduleId = backStackEntry.arguments?.getString("scheduleId") ?: ""
                val currentSensorData by sleepViewModel.currentSensorData.collectAsState()
                val sensorHistory by sleepViewModel.sensorHistory.collectAsState()
                val isCalibrating by sleepViewModel.isCalibrating.collectAsState()

                sleepStartTime?.let { startTime ->
                    com.example.map_kelompok_b_uts.ui.sleep.SleepSessionScreen(
                        scheduleId = scheduleId,
                        sleepStartTime = startTime,
                        currentSensorData = currentSensorData,
                        sensorHistory = sensorHistory,
                        isCalibrating = isCalibrating,
                        onWakeUp = { durationMinutes, shouldSave ->
                            val result = sleepViewModel.endSleepSession(durationMinutes, shouldSave)
                            if (result != null) {
                                navController.navigate(Screen.WellnessSleep.route + "/results") {
                                    popUpTo(Screen.Dashboard.route) {
                                        inclusive = false
                                    }
                                    launchSingleTop = true
                                }
                            } else {
                                navController.navigate(Screen.Dashboard.route) {
                                    popUpTo(Screen.Dashboard.route) {
                                        inclusive = true
                                    }
                                    launchSingleTop = true
                                }
                            }
                        },
                        onBackPressed = {
                            sleepViewModel.endSleepSession(0, shouldSave = false)
                            navController.navigate(Screen.Dashboard.route) {
                                popUpTo(Screen.Dashboard.route) {
                                    inclusive = true
                                }
                                launchSingleTop = true
                            }
                        }
                    )
                }
            }

            composable(Screen.WellnessSleep.route + "/results") {
                val latestHistory = sleepHistory.firstOrNull()

                if (latestHistory != null) {
                    com.example.map_kelompok_b_uts.ui.sleep.SleepResultsScreen(
                        sleepHistory = latestHistory,
                        onDismiss = {
                            navController.navigate(Screen.Dashboard.route) {
                                popUpTo(Screen.Dashboard.route) {
                                    inclusive = true
                                }
                                launchSingleTop = true
                            }
                        }
                    )
                } else {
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
                                text = "Processing sleep data...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            composable(Screen.WellnessEnergy.route) {
                com.example.map_kelompok_b_uts.ui.energy.EnergyLevelScreen(
                onBackClick = safeBackHandler,
                    onNavigateToTracking = {
                        navController.navigate(Screen.WellnessEnergy.route + "/tracking")
                    }
                )
            }

            composable(Screen.WellnessEnergy.route + "/tracking") {
                com.example.map_kelompok_b_uts.ui.energy.EnergyTrackingScreen(
                onBackClick = safeBackHandler
                )
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                onBackClick = safeBackHandler
                )
            }

            composable(Screen.About.route) {
                AboutScreen(
                onBackClick = safeBackHandler
                )
            }
        }
    }
}