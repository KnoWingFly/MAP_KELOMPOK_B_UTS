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

/*================================== Navigation Routes ================================== */
/**
 * Defines all navigation routes for the Wellness feature.
 */
sealed class WellnessRoute(val route: String) {
    object WellnessMain : WellnessRoute("wellness_main")
    object SleepQuality : WellnessRoute("sleep_quality")
    object SleepSchedule : WellnessRoute("sleep_schedule")
    object AddSleepSchedule : WellnessRoute("add_sleep_schedule")

    /*
     * Route for the active sleep session.
     * Needs a scheduleId to know which schedule is running.
     */
    object SleepSession : WellnessRoute("sleep_session/{scheduleId}") {
        fun createRoute(scheduleId: String) = "sleep_session/$scheduleId"
    }

    // Route to show results after a sleep session ends.
    object SleepResults : WellnessRoute("sleep_results/{durationMinutes}") {
        fun createRoute(durationMinutes: Long) = "sleep_results/$durationMinutes"
    }
}


/*================================== Navigation Host ================================== */
/**
 * Sets up the navigation graph for all Wellness screens.
 */
@Composable
fun WellnessNavHost(
    navController: NavHostController = rememberNavController(),
    onBackToMain: () -> Unit = {},
    onNavigateToSleepSession: (Boolean) -> Unit
) {
    val sleepViewModel: SleepViewModel = viewModel()

    // Listen to route changes to know when we are in a sleep session.
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    /*
     * This effect runs whenever the currentRoute changes.
     * It tells the parent composable if the sleep session screen is active.
     */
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
                        "sleep" -> navController.navigate(WellnessRoute.SleepQuality.route)
                    }
                }
            )
        }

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
                    navController.navigateUp() // Go back to the previous screen
                }
            )
        }

        composable(
            route = WellnessRoute.SleepSession.route,
            arguments = listOf(navArgument("scheduleId") { type = NavType.StringType })
        ) { backStackEntry ->
            // Get scheduleId from navigation arguments
            val scheduleId = backStackEntry.arguments?.getString("scheduleId") ?: ""
            val sleepStartTime by sleepViewModel.sleepStartTime.collectAsState()

            // Only show the screen if the sleep session has actually started
            sleepStartTime?.let { startTime ->
                SleepSessionScreen(
                    scheduleId = scheduleId,
                    sleepStartTime = startTime,
                    onWakeUp = { durationMinutes ->
                        sleepViewModel.endSleepSession(durationMinutes)
                        navController.navigate(WellnessRoute.SleepResults.createRoute(durationMinutes)) {
                            // Go to results and clear back stack up to schedule screen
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
                    navController.navigate(WellnessRoute.SleepQuality.route) {
                        // Go back to sleep quality and clear history
                        popUpTo(WellnessRoute.SleepQuality.route) {
                            inclusive = false
                        }
                    }
                }
            )
        }
    }
}


/*================================== Navigation Wrapper ================================== */
/**
 * Wraps WellnessNavHost to create and manage its NavController.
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
 * * 1. sealed class: A class with a restricted set of subclasses, useful for representing states or routes.
 *
 * * 2. @Composable: Marks a Kotlin function as a Jetpack Compose UI component.
 *
 * * 3. NavHostController: Manages app navigation within a NavHost.
 *
 * * 4. rememberNavController: Creates and remembers a NavHostController across recompositions.
 *
 *
 * 5. viewModel(): A composable function to get a ViewModel instance scoped to a navigation graph or screen.
 *
 * * 6. currentBackStackEntryAsState: Observes the navigation back stack as a State, triggering recomposition on change.
 *
 * * 7. LaunchedEffect: A composable that runs a suspend function (side-effect) when its key(s) change.
 *
 * * 8. NavHost: A composable that displays destinations from a navigation graph.
 *
 * * 9. composable(): A builder function to add a destination to the NavHost.
 *
 * * 10. popUpTo: A navigation action to clear the back stack up to a specific destination.
 *
 * * 11. collectAsState: Collects values from a Flow and represents the latest value as Compose State.
 *
 */