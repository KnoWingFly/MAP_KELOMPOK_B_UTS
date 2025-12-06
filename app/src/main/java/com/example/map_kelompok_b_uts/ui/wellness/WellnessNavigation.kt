package com.example.map_kelompok_b_uts.ui.wellness

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.map_kelompok_b_uts.ui.sleep.*
import com.example.map_kelompok_b_uts.ui.hydration.HydrationDetailScreen
import com.example.map_kelompok_b_uts.ui.energy.EnergyLevelScreen
import com.example.map_kelompok_b_uts.ui.energy.EnergyTrackingScreen
import com.example.map_kelompok_b_uts.ui.healthreminder.HealthReminderScreen
import com.example.map_kelompok_b_uts.utils.rememberSafeBackHandler

sealed class WellnessRoute(val route: String) {
    object WellnessMain : WellnessRoute("wellness_main")
    object SleepQuality : WellnessRoute("sleep_quality")
    object SleepSchedule : WellnessRoute("sleep_schedule")
    object AddSleepSchedule : WellnessRoute("add_sleep_schedule")
    object HydrationDetail : WellnessRoute("hydration_detail")
    object EnergyLevel : WellnessRoute("energy_level")
    object EnergyTracking : WellnessRoute("energy_tracking")
    object HealthReminder : WellnessRoute("health_reminder")

    object SleepSession : WellnessRoute("sleep_session/{scheduleId}") {
        fun createRoute(scheduleId: String) = "sleep_session/$scheduleId"
    }

    object SleepResults : WellnessRoute("sleep_results")
}

@Composable
fun WellnessNavHost(
    navController: NavHostController = rememberNavController(),
    onBackToMain: () -> Unit = {},
    onNavigateToSleepSession: (Boolean) -> Unit
) {
    val sleepViewModel: SleepViewModel = viewModel()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val sleepHistory by sleepViewModel.sleepHistory.collectAsState()

    val safeBackHandler = rememberSafeBackHandler(
        navController = navController,
        startDestination = WellnessRoute.WellnessMain.route
    )

    LaunchedEffect(currentRoute) {
        val isSleepSessionActive = currentRoute?.startsWith("sleep_session/") == true
        onNavigateToSleepSession(isSleepSessionActive)
    }

    NavHost(
        navController = navController,
        startDestination = WellnessRoute.WellnessMain.route
    ) {
        composable(WellnessRoute.WellnessMain.route) {
            WellnessScreen(
                onGoalClick = { goal ->
                    when (goal.id) {
                        "sleep" -> navController.navigate(WellnessRoute.SleepQuality.route) {
                            launchSingleTop = true
                        }
                        "hydration" -> navController.navigate(WellnessRoute.HydrationDetail.route) {
                            launchSingleTop = true
                        }
                        "energy" -> navController.navigate(WellnessRoute.EnergyLevel.route) {
                            launchSingleTop = true
                        }
                        "health_reminder" -> navController.navigate(WellnessRoute.HealthReminder.route) {
                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        composable(WellnessRoute.HealthReminder.route) {
            HealthReminderScreen(
                onBackClick = safeBackHandler
            )
        }

        composable(WellnessRoute.HydrationDetail.route) {
            HydrationDetailScreen(
                onBackClick = safeBackHandler
            )
        }

        composable(WellnessRoute.EnergyLevel.route) {
            EnergyLevelScreen(
                onBackClick = safeBackHandler,
                onNavigateToTracking = {
                    navController.navigate(WellnessRoute.EnergyTracking.route) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(WellnessRoute.EnergyTracking.route) {
            EnergyTrackingScreen(
                onBackClick = safeBackHandler
            )
        }

        composable(WellnessRoute.SleepQuality.route) {
            SleepQualityScreen(
                onBackClick = safeBackHandler,
                onScheduleClick = {
                    navController.navigate(WellnessRoute.SleepSchedule.route) {
                        launchSingleTop = true
                    }
                },
                viewModel = sleepViewModel
            )
        }

        composable(WellnessRoute.SleepSchedule.route) {
            val context = androidx.compose.ui.platform.LocalContext.current
            val activity = context as? android.app.Activity
            var showPermissionDialog by remember { mutableStateOf(false) }
            var pendingScheduleId by remember { mutableStateOf<String?>(null) }

            if (showPermissionDialog) {
                com.example.map_kelompok_b_uts.ui.components.SleepPermissionDialog(
                    onRequestPermissions = {
                        activity?.let {
                            com.example.map_kelompok_b_uts.utils.PermissionHandler.requestSleepTrackingPermissions(it)
                        }
                        showPermissionDialog = false
                    },
                    onDismiss = {
                        showPermissionDialog = false
                        pendingScheduleId = null
                    }
                )
            }

            SleepScheduleScreen(
                onBackClick = safeBackHandler,
                onAddScheduleClick = {
                    navController.navigate(WellnessRoute.AddSleepSchedule.route) {
                        launchSingleTop = true
                    }
                },
                onStartSleepClick = { scheduleId ->
                    val permissionsGranted = com.example.map_kelompok_b_uts.utils.PermissionHandler.checkSleepTrackingPermissions(context)

                    if (permissionsGranted) {
                        sleepViewModel.startSleepSession(scheduleId)
                        navController.navigate(WellnessRoute.SleepSession.createRoute(scheduleId)) {
                            launchSingleTop = true
                        }
                    } else {
                        pendingScheduleId = scheduleId
                        showPermissionDialog = true
                    }
                },
                onViewResults = { sleepHistory ->
                    navController.navigate(WellnessRoute.SleepResults.route)
                },
                viewModel = sleepViewModel
            )
        }

        composable(route = WellnessRoute.AddSleepSchedule.route) {
            AddSleepScheduleScreen(
                onBackClick = safeBackHandler,
                onScheduleCreated = { schedule ->
                    sleepViewModel.addSchedule(schedule)
                    if (navController.currentBackStackEntry != null) {
                        navController.popBackStack()
                    }
                }
            )
        }

        composable(
            route = WellnessRoute.SleepSession.route,
            arguments = listOf(navArgument("scheduleId") { type = NavType.StringType })
        ) { backStackEntry ->
            val scheduleId = backStackEntry.arguments?.getString("scheduleId") ?: ""
            val sleepStartTime by sleepViewModel.sleepStartTime.collectAsState()
            val currentSensorData by sleepViewModel.currentSensorData.collectAsState()
            val sensorHistory by sleepViewModel.sensorHistory.collectAsState()
            val isCalibrating by sleepViewModel.isCalibrating.collectAsState()

            sleepStartTime?.let { startTime ->
                SleepSessionScreen(
                    scheduleId = scheduleId,
                    sleepStartTime = startTime,
                    currentSensorData = currentSensorData,
                    sensorHistory = sensorHistory,
                    isCalibrating = isCalibrating,
                    onWakeUp = { durationMinutes, shouldSave ->
                        val result = sleepViewModel.endSleepSession(durationMinutes, shouldSave)
                        if (result != null) {
                            navController.navigate(WellnessRoute.SleepResults.route) {
                                popUpTo(WellnessRoute.WellnessMain.route) {
                                    inclusive = false
                                }
                                launchSingleTop = true
                            }
                        } else {
                            navController.navigate(WellnessRoute.WellnessMain.route) {
                                popUpTo(WellnessRoute.WellnessMain.route) {
                                    inclusive = true
                                }
                                launchSingleTop = true
                            }
                        }
                    },
                    onBackPressed = {
                        sleepViewModel.endSleepSession(0, shouldSave = false)
                        navController.navigate(WellnessRoute.WellnessMain.route) {
                            popUpTo(WellnessRoute.WellnessMain.route) {
                                inclusive = true
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }
        }

        composable(route = WellnessRoute.SleepResults.route) {
            val latestHistory = sleepHistory.firstOrNull()

            if (latestHistory != null) {
                SleepResultsScreen(
                    sleepHistory = latestHistory,
                    onDismiss = {
                        navController.navigate(WellnessRoute.SleepSchedule.route) {
                            popUpTo(WellnessRoute.SleepSchedule.route) {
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
    }
}

@Composable
fun WellnessNavigationWrapper(
    onBackToMain: () -> Unit = {},
    onNavigateToSleepSession: (Boolean) -> Unit
) {
    val navController = rememberNavController()
    WellnessNavHost(
        navController = navController,
        onBackToMain = onBackToMain,
        onNavigateToSleepSession = onNavigateToSleepSession
    )
}