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

/*================================== Navigation Routes ================================== */

/**
 * Defines all possible navigation destinations within the wellness feature.
 */
sealed class WellnessRoute(val route: String) {
    /**
     * Main wellness hub screen showing all available wellness features
     */
    object WellnessMain : WellnessRoute("wellness_main")

    /**
     * Sleep quality overview and statistics
     */
    object SleepQuality : WellnessRoute("sleep_quality")

    /**
     * Sleep schedule management screen
     */
    object SleepSchedule : WellnessRoute("sleep_schedule")

    /**
     * Screen for creating new sleep schedules
     */
    object AddSleepSchedule : WellnessRoute("add_sleep_schedule")

    /**
     * Detailed hydration tracking and goals
     */
    object HydrationDetail : WellnessRoute("hydration_detail")

    /**
     * Energy level overview and insights
     */
    object EnergyLevel : WellnessRoute("energy_level")

    /**
     * Detailed energy tracking history
     */
    object EnergyTracking : WellnessRoute("energy_tracking")

    /**
     * Health reminder configuration and management
     */
    object HealthReminder : WellnessRoute("health_reminder")

    /**
     * Active sleep session screen with dynamic scheduleId parameter.
     */
    object SleepSession : WellnessRoute("sleep_session/{scheduleId}") {
        fun createRoute(scheduleId: String) = "sleep_session/$scheduleId"
    }

    /**
     * Sleep results screen showing session summary with dynamic duration parameter.
     */
    object SleepResults : WellnessRoute("sleep_results/{durationMinutes}") {
        fun createRoute(durationMinutes: Long) = "sleep_results/$durationMinutes"
    }
}

/*================================== Navigation Host ================================== */

/**
 * Sets up the navigation graph for the wellness section.
 */
@Composable
fun WellnessNavHost(
    navController: NavHostController = rememberNavController(),
    onBackToMain: () -> Unit = {},
    onNavigateToSleepSession: (Boolean) -> Unit
) {
    // Shared ViewModel for sleep-related screens
    val sleepViewModel: SleepViewModel = viewModel()

    // Observe the current navigation back stack to know which screen is visible
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    /**
     * Monitors the current route and notifies the parent activity about sleep session state.
     */
    LaunchedEffect(currentRoute) {
        val isSleepSessionActive = currentRoute?.startsWith("sleep_session/") == true
        onNavigateToSleepSession(isSleepSessionActive)
    }

    NavHost(
        navController = navController,
        startDestination = WellnessRoute.WellnessMain.route
    ) {
        /**
         * Main wellness hub - shows all available wellness features as cards
         */
        composable(WellnessRoute.WellnessMain.route) {
            WellnessScreen(
                onGoalClick = { goal ->
                    when (goal.id) {
                        "sleep" -> navController.navigate(WellnessRoute.SleepQuality.route)
                        "hydration" -> navController.navigate(WellnessRoute.HydrationDetail.route)
                        "energy" -> navController.navigate(WellnessRoute.EnergyLevel.route)
                        "health_reminder" -> navController.navigate(WellnessRoute.HealthReminder.route)
                    }
                }
            )
        }

        /*================================== Health Reminder Screens ================================== */

        /**
         * Health reminder management screen
         */
        composable(WellnessRoute.HealthReminder.route) {
            HealthReminderScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        /*================================== Hydration Screens ================================== */

        /**
         * Detailed hydration tracking screen
         */
        composable(WellnessRoute.HydrationDetail.route) {
            HydrationDetailScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        /*================================== Energy Screens ================================== */

        /**
         * Energy level overview screen with insights and recommendations
         */
        composable(WellnessRoute.EnergyLevel.route) {
            EnergyLevelScreen(
                onBackClick = { navController.popBackStack() },
                onNavigateToTracking = {
                    navController.navigate(WellnessRoute.EnergyTracking.route)
                }
            )
        }

        /**
         * Detailed energy tracking history and patterns
         */
        composable(WellnessRoute.EnergyTracking.route) {
            EnergyTrackingScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        /*================================== Sleep Screens ================================== */

        /**
         * Sleep quality overview screen showing statistics and insights
         */
        composable(WellnessRoute.SleepQuality.route) {
            SleepQualityScreen(
                onBackClick = { navController.popBackStack() },
                onScheduleClick = {
                    navController.navigate(WellnessRoute.SleepSchedule.route)
                },
                viewModel = sleepViewModel
            )
        }

        /**
         * Sleep schedule management screen - view and manage sleep schedules
         */
        composable(WellnessRoute.SleepSchedule.route) {
            SleepScheduleScreen(
                onBackClick = { navController.popBackStack() },
                onAddScheduleClick = {
                    navController.navigate(WellnessRoute.AddSleepSchedule.route)
                },
                onStartSleepClick = { scheduleId ->
                    sleepViewModel.startSleepSession(scheduleId)
                    navController.navigate(WellnessRoute.SleepSession.createRoute(scheduleId))
                },
                viewModel = sleepViewModel
            )
        }

        /**
         * Screen for creating a new sleep schedule
         */
        composable(route = WellnessRoute.AddSleepSchedule.route) {
            AddSleepScheduleScreen(
                onBackClick = { navController.navigateUp() },
                onScheduleCreated = { schedule ->
                    sleepViewModel.addSchedule(schedule)
                    navController.navigateUp()
                }
            )
        }

        /**
         * Active sleep session screen - tracks ongoing sleep with real-time duration
         */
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
                        // Navigate to results and clear back stack up to the schedule screen
                        navController.navigate(
                            WellnessRoute.SleepResults.createRoute(durationMinutes)
                        ) {
                            popUpTo(WellnessRoute.SleepSchedule.route)
                        }
                    }
                )
            }
        }

        /**
         * Sleep results screen - shows summary of completed sleep session
         */
        composable(
            route = WellnessRoute.SleepResults.route,
            arguments = listOf(navArgument("durationMinutes") { type = NavType.LongType })
        ) { backStackEntry ->
            val durationMinutes = backStackEntry.arguments?.getLong("durationMinutes") ?: 0L

            SleepResultsScreen(
                sleepDurationMinutes = durationMinutes,
                onDismiss = {
                    // Navigate to the main sleep screen, clearing the history
                    navController.navigate(WellnessRoute.SleepQuality.route) {
                        popUpTo(WellnessRoute.SleepQuality.route) {
                            inclusive = false // Don't remove the destination itself
                        }
                    }
                }
            )
        }
    }
}

/*================================== Navigation Wrapper ================================== */

/**
 * A wrapper composable that creates and remembers the NavController.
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
