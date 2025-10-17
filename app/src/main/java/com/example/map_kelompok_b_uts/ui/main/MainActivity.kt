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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.map_kelompok_b_uts.ui.dashboard.DashboardScreen
import com.example.map_kelompok_b_uts.data.repo.AuthRepository
import com.example.map_kelompok_b_uts.detection.face.FaceDetectionScreen
import com.example.map_kelompok_b_uts.ui.auth.AuthActivity
import com.example.map_kelompok_b_uts.ui.auth.AuthViewModel
import com.example.map_kelompok_b_uts.ui.auth.AuthViewModelFactory
import com.example.map_kelompok_b_uts.ui.main.components.BottomNavigationBar
import com.example.map_kelompok_b_uts.ui.more.MoreScreen
import com.example.map_kelompok_b_uts.ui.navigation.Screen
import com.example.map_kelompok_b_uts.ui.profile.ProfileScreen
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme
import com.jakewharton.threetenabp.AndroidThreeTen

class MainMenuActivity : ComponentActivity() {
    private lateinit var authViewModel: AuthViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        AndroidThreeTen.init(this)
        super.onCreate(savedInstanceState)

        val authRepository = AuthRepository(this)
        authViewModel = ViewModelProvider(this, AuthViewModelFactory(authRepository))[AuthViewModel::class.java]

        setContent {
            // STEP 1: Hoist the theme state here.
            // This state will now control the theme for the whole app.
            var userSelectedDarkMode by remember { mutableStateOf<Boolean?>(null) }
            val isDarkMode = userSelectedDarkMode ?: isSystemInDarkTheme()

            // STEP 2: Apply the theme at the top level.
            // All composables inside will now use this theme.
            MAPUTSTheme(darkTheme = isDarkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val authState by authViewModel.authState.collectAsStateWithLifecycle()
                    val context = LocalContext.current

                    LaunchedEffect(authState.isSignedIn) {
                        if (!authState.isSignedIn) {
                            val intent = Intent(context, AuthActivity::class.java)
                            context.startActivity(intent)
                            (context as? ComponentActivity)?.finish()
                        }
                    }

                    if (authState.isSignedIn) {
                        val mainViewModel: MainViewModel = viewModel()
                        MainMenuContent(
                            email = authState.user?.email,
                            viewModel = mainViewModel,
                            // STEP 3: Pass the state and the function to change it down.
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

// STEP 4: Update MainMenuContent to accept the new parameters.
@Composable
fun MainMenuContent(
    email: String?,
    viewModel: MainViewModel,
    isDarkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val selectedRoute by viewModel.selectedRoute.collectAsStateWithLifecycle()
    var isBottomBarVisible by rememberSaveable { mutableStateOf(true) }
    var isInSleepSession by rememberSaveable { mutableStateOf(false) }
    var isCameraActive by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(selectedRoute, isInSleepSession, isCameraActive) {
        val hideForFaceDetection = selectedRoute == Screen.FaceDetection.route && isCameraActive
        val hideForSleepSession = isInSleepSession
        isBottomBarVisible = !hideForFaceDetection && !hideForSleepSession
    }

    Scaffold(
        bottomBar = {
            if (isBottomBarVisible) {
                BottomNavigationBar(
                    selectedRoute = selectedRoute,
                    onRouteSelected = { route -> viewModel.selectRoute(route) }
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (selectedRoute) {
                Screen.Dashboard.route -> {
                    DashboardScreen(
                        email = email,
                        onNavigateToCamera = {
                            viewModel.selectRoute(Screen.FaceDetection.route)
                        }
                    )
                }
                Screen.Profile.route -> {
                    ProfileScreen(
                        email = email,
                        isDarkMode = isDarkMode,
                        onDarkModeChange = onDarkModeChange,
                        onSignOut = onSignOut
                    )
                }
                Screen.FaceDetection.route -> {
                    FaceDetectionScreen(
                        onCameraStateChange = { isActive ->
                            isCameraActive = isActive
                        }
                    )
                }
                Screen.More.route -> {
                    MoreScreen()
                }
            }
        }
    }
}
