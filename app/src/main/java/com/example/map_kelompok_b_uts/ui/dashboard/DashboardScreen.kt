package com.example.map_kelompok_b_uts.ui.dashboard

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme
import com.example.map_kelompok_b_uts.utils.NotificationHelper

/*================================== Dashboard Screen ================================== */
/**
 * Main dashboard screen. Handles notification permission logic and UI state.
 */
@Composable
fun DashboardScreen(
    email: String?,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    // Helper class to encapsulate notification logic.
    val notificationHelper = remember { NotificationHelper(context) }
    // State for managing the snackbar's visibility and message.
    var showSnackbar by remember { mutableStateOf(false) }
    var snackbarMessage by remember { mutableStateOf("") }

    /*
     * This is the modern way to request runtime permissions in Compose.
     * It registers a callback for the permission result.
     */
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val success = notificationHelper.showTestNotification()
            snackbarMessage = if (success) "Test notification sent!" else "Failed to send notification"
        } else {
            snackbarMessage = "Notification permission denied"
        }
        showSnackbar = true
    }

    // Pass state and event handlers down to the stateless UI component.
    DashboardScreenContent(
        showSnackbar = showSnackbar,
        snackbarMessage = snackbarMessage,
        onTestNotification = {
            // Android 13 (Tiramisu) and newer require runtime permission for notifications.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                // Older versions don't need explicit permission.
                val success = notificationHelper.showTestNotification()
                snackbarMessage = if (success) "Test notification sent!" else "Failed to send notification"
                showSnackbar = true
            }
        },
        onDismissSnackbar = { showSnackbar = false }
    )
}

/*================================== Screen Content ================================== */
/**
 * Stateless UI for the dashboard screen. Separated for easy previewing.
 */
@Composable
private fun DashboardScreenContent(
    showSnackbar: Boolean,
    snackbarMessage: String,
    onTestNotification: () -> Unit,
    onDismissSnackbar: () -> Unit
) {
    // Provides a standard Material Design layout structure.
    Scaffold(
        snackbarHost = {
            // Only compose the Snackbar when it's needed.
            if (showSnackbar) {
                Snackbar(
                    modifier = Modifier.padding(16.dp),
                    action = {
                        TextButton(onClick = onDismissSnackbar) {
                            Text("OK")
                        }
                    }
                ) {
                    Text(snackbarMessage)
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.Center
        ) {
            MainMenuCard(onTestNotification = onTestNotification)
        }
    }
}

/*================================== UI Components ================================== */
/**
 * Displays the main card with the "Test Notification" button.
 */
@Composable
private fun MainMenuCard(onTestNotification: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Text(
                text = "Main Menu",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = "Notification Icon",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp)
            )

            Button(
                onClick = onTestNotification,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = null, // Text describes the action
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Test Notification")
            }
        }
    }
}

/*================================== Preview Composables ================================== */

@Preview(name = "Dashboard Light", showBackground = true)
@Composable
private fun DashboardScreenPreviewLight() {
    MAPUTSTheme(darkTheme = false) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            DashboardScreenContent(
                showSnackbar = false,
                snackbarMessage = "",
                onTestNotification = {},
                onDismissSnackbar = {}
            )
        }
    }
}

@Preview(name = "Dashboard Dark", showBackground = true)
@Composable
private fun DashboardScreenPreviewDark() {
    MAPUTSTheme(darkTheme = true) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            DashboardScreenContent(
                showSnackbar = false,
                snackbarMessage = "",
                onTestNotification = {},
                onDismissSnackbar = {}
            )
        }
    }
}

@Preview(name = "Dashboard with Snackbar", showBackground = true)
@Composable
private fun DashboardScreenWithSnackbarPreview() {
    MAPUTSTheme(darkTheme = false) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            DashboardScreenContent(
                showSnackbar = true,
                snackbarMessage = "Test notification sent!",
                onTestNotification = {},
                onDismissSnackbar = {}
            )
        }
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. @Composable: Marks function as a Jetpack Compose UI component.
 *
 * 2. remember: Keeps state across recompositions, preserving value.

 *
 * 3. LocalContext.current: Provides the Android application Context within a composable.
 *
 * 4. rememberLauncherForActivityResult: A Compose hook to handle results from activities/permissions.
 *
 * 5. ActivityResultContracts: Defines standard contracts for activity results, like requesting a permission.
 *
 * 6. Build.VERSION.SDK_INT: Integer representing the Android API level of the device.
 *
 * 7. Scaffold: A standard Material Design layout component with slots for top bar, snackbar, etc.
 */