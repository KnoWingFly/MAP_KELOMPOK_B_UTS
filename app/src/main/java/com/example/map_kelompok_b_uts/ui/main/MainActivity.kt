package com.example.map_kelompok_b_uts.ui.main

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import com.example.map_kelompok_b_uts.ui.navigation.Screen
import com.example.map_kelompok_b_uts.ui.profile.ProfileScreen
import com.example.map_kelompok_b_uts.ui.setting.SettingsScreen
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme
import com.example.map_kelompok_b_uts.ui.wellness.WellnessNavigationWrapper
import com.jakewharton.threetenabp.AndroidThreeTen

import com.jakewharton.threetenabp.AndroidThreeTen

/*================================== Activity Definition ================================== */
/**
 * Main activity that hosts the primary user interface after login.
 */
class MainMenuActivity : ComponentActivity() {
    private lateinit var authViewModel: AuthViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        // Allows the app to draw under the status and navigation bars.
        enableEdgeToEdge()
        AndroidThreeTen.init(this)
        super.onCreate(savedInstanceState)
        // Make app content draw behind system bars
        enableEdgeToEdge()
        // Initialize the ThreeTen backport for date/time handling
        AndroidThreeTen.init(this)

        // Set up ViewModel for authentication
        val authRepository = AuthRepository(this)
        authViewModel = ViewModelProvider(
            this,
            AuthViewModelFactory(authRepository)
        )[AuthViewModel::class.java]

        setContent {
            MAPUTSTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Observe authentication state in a lifecycle-aware way
                    val authState by authViewModel.authState.collectAsStateWithLifecycle()
                    val context = LocalContext.current

                    // Redirect to login screen if user is not signed in
                    LaunchedEffect(authState.isSignedIn) {
                        if (!authState.isSignedIn) {
                            val intent = Intent(context, AuthActivity::class.java)
                            context.startActivity(intent)
                            // Finish this activity to prevent user from going back
                            (context as? ComponentActivity)?.finish()
                        }
                    }

                    // Show main content only if user is signed in
                    if (authState.isSignedIn) {
                        val mainViewModel: MainViewModel = viewModel()
                        MainMenuContent(
                            email = authState.user?.email,
                            viewModel = mainViewModel
                        )
                    }
                }
            }
        }
    }
}

/*================================== Main UI Content ================================== */
/**
 * Main content layout with bottom navigation and screen switching.
 */
@Composable
fun MainMenuContent(
    email: String?,
    viewModel: MainViewModel
) {
    // State for the currently selected navigation route
    val selectedRoute by viewModel.selectedRoute.collectAsStateWithLifecycle()

    // States to control bottom bar visibility from child screens
    var isBottomBarVisible by rememberSaveable { mutableStateOf(true) }
    var isInSleepSession by rememberSaveable { mutableStateOf(false) }
    var isCameraActive by rememberSaveable { mutableStateOf(false) }

    // Logic to dynamically show/hide the bottom navigation bar
    LaunchedEffect(selectedRoute, isInSleepSession, isCameraActive) {
        val hideForFaceDetection = selectedRoute == Screen.FaceDetection.route && isCameraActive
        val hideForSleepSession = isInSleepSession

        // Hide bar if camera is active or a sleep session is running
        isBottomBarVisible = !hideForFaceDetection && !hideForSleepSession
    }

    Scaffold(
        bottomBar = {
            // Conditionally display the bottom navigation bar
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
            // Navigation logic to switch between screens
            when (selectedRoute) {
                Screen.Dashboard.route -> {
                    DashboardScreen(
                        email = email,
                        /*onSignOut = onSignOut*/
                        // for navigate to Camera
                        onNavigateToCamera = {
                            viewModel.selectRoute(Screen.FaceDetection.route)
                        }
                    )
                }
                Screen.Profile.route -> {
                    ProfileScreen()
                }
                Screen.FaceDetection.route -> {
                    FaceDetectionScreen(
                        // Callback to update camera state
                        onCameraStateChange = { isActive ->
                            isCameraActive = isActive
                        }
                    )
                }
                Screen.Settings.route -> {
                    SettingsScreen()
                }
                Screen.More.route -> {
                    WellnessNavigationWrapper(
                        onBackToMain = {
                            viewModel.selectRoute(Screen.Dashboard.route)
                        },
                        // Callback to update sleep session state
                        onNavigateToSleepSession = { isSleeping ->
                            isInSleepSession = isSleeping
                        }
                    )
                }
            }
        }
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. ComponentActivity: Base class for activities that use Jetpack Compose for UI.
 *
 * 2. enableEdgeToEdge: Allows the app UI to draw under the system status and navigation bars.
 *
 * 3. ViewModelProvider: A utility for creating and retaining ViewModel instances.
 *
 * 4. collectAsStateWithLifecycle: A lifecycle-aware way to collect a Flow and represent it as Compose State.
 *
 * 5. rememberSaveable: Remembers a value across configuration changes and process death.
 *
 * 6. LaunchedEffect: Runs a coroutine when a key changes, useful for side-effects like navigation.
 *
 * 7. Scaffold: A basic Material Design layout structure providing slots for top bars, bottom bars, etc.
 */