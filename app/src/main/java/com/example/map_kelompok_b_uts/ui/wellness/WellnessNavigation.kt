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
    object WellnessMain : WellnessRoute("wellness_main")
    object SleepQuality : WellnessRoute("sleep_quality")
    object SleepSchedule : WellnessRoute("sleep_schedule")
    object AddSleepSchedule : WellnessRoute("add_sleep_schedule")
    object HydrationDetail : WellnessRoute("hydration_detail")
    object EnergyLevel : WellnessRoute("energy_level")
    object EnergyTracking : WellnessRoute("energy_tracking")
    object HealthReminder : WellnessRoute("health_reminder")

    // Route with a dynamic argument for scheduleId
    object SleepSession : WellnessRoute("sleep_session/{scheduleId}") {
        fun createRoute(scheduleId: String) = "sleep_session/$scheduleId"
    }

    // Route with a dynamic argument for sleep duration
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
    val sleepViewModel: SleepViewModel = viewModel()

    // Observe the current navigation back stack to know which screen is visible
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // It notifies the parent if the user is currently in a sleep session.
    LaunchedEffect(currentRoute) {
        val isSleepSessionActive = currentRoute?.startsWith("sleep_session/") == true
        onNavigateToSleepSession(isSleepSessionActive)
    }

    NavHost(
        navController = navController,
        startDestination = WellnessRoute.WellnessMain.route
    ) {
        // Main wellness screen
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

        // Health Reminder feature Screens
        composable(WellnessRoute.HealthReminder.route) {
            HealthReminderScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        // Hydration feature screens
        composable(WellnessRoute.HydrationDetail.route) {
            HydrationDetailScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        // Energy feature screens
        composable(WellnessRoute.EnergyLevel.route) {
            EnergyLevelScreen(
                onBackClick = { navController.popBackStack() },
                onNavigateToTracking = {
                    navController.navigate(WellnessRoute.EnergyTracking.route)
                }
            )
        }

        composable(WellnessRoute.EnergyTracking.route) {
            EnergyTrackingScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        // Sleep feature screens
        composable(WellnessRoute.SleepQuality.route) {
            SleepQualityScreen(
                onBackClick = { navController.popBackStack() },
                onScheduleClick = {
                    navController.navigate(WellnessRoute.SleepSchedule.route)
                },
                viewModel = sleepViewModel
            )
        }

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

        composable(route = WellnessRoute.AddSleepSchedule.route) {
            AddSleepScheduleScreen(
                onBackClick = { navController.navigateUp() },
                onScheduleCreated = { schedule ->
                    sleepViewModel.addSchedule(schedule)
                    navController.navigateUp()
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
                        // Navigate to results and clear back stack up to the schedule screen
                        navController.navigate(WellnessRoute.SleepResults.createRoute(durationMinutes)) {
                            popUpTo(WellnessRoute.SleepSchedule.route)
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

/*================================== More Explanation ================================== */
/*
 * 1. sealed class: A class that restricts inheritance, useful for defining a fixed set of types like navigation routes.
 *
 * 2. NavHostController: The central API for the Navigation component, used to navigate between composables.
 *
 * 3. rememberNavController: Creates and remembers a NavHostController, ensuring it survives recompositions.
 *
 * 4. NavHost: A composable that provides a container for navigation, defining the navigation graph.
 *
 * 5. composable { ... }: A builder function inside NavHost to define a single navigation destination.
 *
 * 6. LaunchedEffect: A composable that runs a suspend function (coroutine) when its key(s) change, tied to the composable's lifecycle.
 *
 * 7. navArgument: Defines an argument that can be passed through a navigation route.
 *
 * 8. popUpTo: A navigation action that clears screens from the back stack up to a specified destination.
 */