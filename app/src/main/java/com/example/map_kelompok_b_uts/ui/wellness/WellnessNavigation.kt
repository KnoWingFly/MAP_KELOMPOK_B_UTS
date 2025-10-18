package com.example.map_kelompok_b_uts.ui.wellness

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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

/*================================== Navigation Routes ================================== */

/**
 * Defines all possible navigation destinations within the wellness feature.
 */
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

    object SleepResults : WellnessRoute("sleep_results/{durationMinutes}") {
        fun createRoute(durationMinutes: Long) = "sleep_results/$durationMinutes"
    }
}

/*================================== Navigation Host ================================== */

/**
 * Sets up the navigation graph for the wellness section with safe back navigation.
 */
@Composable
fun WellnessNavHost(
    navController: NavHostController = rememberNavController(),
    onBackToMain: () -> Unit = {},
    onNavigateToSleepSession: (Boolean) -> Unit
) {
    val sleepViewModel: SleepViewModel = viewModel()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Create a safe back handler that prevents navigation beyond start destination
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
        /**
         * Main wellness hub - the root destination
         */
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

        /*================================== Health Reminder ================================== */
        composable(WellnessRoute.HealthReminder.route) {
            HealthReminderScreen(
                onBackClick = safeBackHandler
            )
        }

        /*================================== Hydration ================================== */
        composable(WellnessRoute.HydrationDetail.route) {
            HydrationDetailScreen(
                onBackClick = safeBackHandler
            )
        }

        /*================================== Energy ================================== */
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

        /*================================== Sleep ================================== */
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
            SleepScheduleScreen(
                onBackClick = safeBackHandler,
                onAddScheduleClick = {
                    navController.navigate(WellnessRoute.AddSleepSchedule.route) {
                        launchSingleTop = true
                    }
                },
                onStartSleepClick = { scheduleId ->
                    sleepViewModel.startSleepSession(scheduleId)
                    navController.navigate(WellnessRoute.SleepSession.createRoute(scheduleId)) {
                        launchSingleTop = true
                    }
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

            sleepStartTime?.let { startTime ->
                SleepSessionScreen(
                    scheduleId = scheduleId,
                    sleepStartTime = startTime,
                    onWakeUp = { durationMinutes ->
                        sleepViewModel.endSleepSession(durationMinutes)
                        navController.navigate(
                            WellnessRoute.SleepResults.createRoute(durationMinutes)
                        ) {
                            popUpTo(WellnessRoute.SleepSchedule.route) {
                                inclusive = false
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }
        }

        composable(
            route = WellnessRoute.SleepResults.route,
            arguments = listOf(navArgument("durationMinutes") { type = NavType.LongType })
        ) { backStackEntry ->
            val durationMinutes = backStackEntry.arguments?.getLong("durationMinutes") ?: 0L

            SleepResultsScreen(
                sleepDurationMinutes = durationMinutes,
                onDismiss = {
                    // Clear back stack and navigate to SleepQuality
                    navController.navigate(WellnessRoute.SleepQuality.route) {
                        popUpTo(WellnessRoute.WellnessMain.route) {
                            inclusive = false
                        }
                        launchSingleTop = true
                    }
                }
            )
        }
    }
}

/*================================== Navigation Wrapper ================================== */

/**
 * Wrapper that creates and remembers the NavController
 */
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