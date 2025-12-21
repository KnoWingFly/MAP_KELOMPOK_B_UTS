package com.example.map_kelompok_b_uts.utils

import androidx.compose.runtime.*
import androidx.navigation.NavHostController

/*================================== Navigation Utils ==================================*/

/**
 * Creates a debounced callback that prevents rapid successive calls
 */
@Composable
fun rememberDebouncedCallback(
    delayMillis: Long = 500L,
    callback: () -> Unit
): () -> Unit {
    var lastClickTime by remember { mutableLongStateOf(0L) }

    return {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastClickTime >= delayMillis) {
            lastClickTime = currentTime
            callback()
        }
    }
}

/**
 * Creates a safe back navigation handler that prevents navigation issues
 */
@Composable
fun rememberSafeBackHandler(
    navController: NavHostController,
    startDestination: String
): () -> Unit {
    return rememberDebouncedCallback(delayMillis = 300L) {
        val currentRoute = navController.currentBackStackEntry?.destination?.route
        if (currentRoute != startDestination) {
            navController.popBackStack()
        }
    }
}