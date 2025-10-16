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
import com.example.map_kelompok_b_uts.ui.more.MoreScreen
import com.example.map_kelompok_b_uts.ui.navigation.Screen
import com.example.map_kelompok_b_uts.ui.profile.ProfileScreen
import com.example.map_kelompok_b_uts.ui.setting.SettingsScreen
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme

import com.jakewharton.threetenabp.AndroidThreeTen

/*================================== Activity Definition ================================== */
/**
 * Manages the bottom navigation bar and switches between different content screens.
 */
class MainMenuActivity : ComponentActivity() {
    // ViewModel to check if the user is signed in.
    private lateinit var authViewModel: AuthViewModel

    /*================================== Activity Lifecycle ================================== */
    /**
     * Sets up the activity, initializes ViewModels, and defines the Compose UI.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        // Allows the app to draw under the status and navigation bars.
        enableEdgeToEdge()
        AndroidThreeTen.init(this)
        super.onCreate(savedInstanceState)

        /*
         * If they are not logged in, we immediately redirect them to the AuthActivity.
         */
        val authRepository = AuthRepository(this)
        authViewModel = ViewModelProvider(
            this,
            AuthViewModelFactory(authRepository)
        )[AuthViewModel::class.java]

        // Entry point for the Jetpack Compose UI.
        setContent {
            MAPUTSTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Safely collect auth state from the ViewModel, aware of the UI lifecycle.
                    val authState by authViewModel.authState.collectAsStateWithLifecycle()
                    val context = LocalContext.current

                    /*
                     * If the user signs out, it navigates them back to the login screen.
                     */
                    LaunchedEffect(authState.isSignedIn) {
                        if (!authState.isSignedIn) {
                            val intent = Intent(context, AuthActivity::class.java)
                            context.startActivity(intent)
                            // Finish this activity so the user can't press "back" to get here.
                            (context as ComponentActivity).finish()
                        }
                    }

                    // Only show the main content if the user is authenticated.
                    if (authState.isSignedIn) {
                        MainMenuContent(
                            email = authState.user?.email,
                            onSignOut = { authViewModel.signOut() }
                        )
                    }
                }
            }
        }
    }
}

/*================================== Main UI Content ================================== */
/**
 * Composable that holds the Scaffold, Bottom Navigation, and the screen content.
 */
@Composable
fun MainMenuContent(
    email: String?,
    onSignOut: () -> Unit
) {
    // ViewModel for this specific screen's state, like the selected nav route.
    val viewModel: MainViewModel = viewModel()
    val selectedRoute by viewModel.selectedRoute.collectAsStateWithLifecycle()

    // Controls the bottom bar's visibility. `rememberSaveable` survives screen rotation.
    var isBottomBarVisible by rememberSaveable { mutableStateOf(true) }

    // This effect ensures the nav bar reappears when navigating away from the camera screen.
    LaunchedEffect(selectedRoute) {
        if (selectedRoute != Screen.FaceDetection.route) {
            isBottomBarVisible = true
        }
    }

    Scaffold(
        bottomBar = {
            // Conditionally show the bottom nav bar.
            if (isBottomBarVisible) {
                BottomNavigationBar(
                    selectedRoute = selectedRoute,
                    onRouteSelected = { route ->
                        viewModel.selectRoute(route)
                    }
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // This is the navigation router. It swaps the screen content.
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
                    /*
                     * For open camera, so its turn off/ hide the navigation
                     */
                    FaceDetectionScreen(
                        onCameraStateChange = { isCameraActive ->
                            isBottomBarVisible = !isCameraActive
                        }
                    )
                }
                Screen.Settings.route -> {
                    SettingsScreen()
                }
                Screen.More.route -> {
                    MoreScreen()
                }
            }
        }
    }
}


/*================================== More Explanation ================================== */
/*
 * 1. ComponentActivity: Base class for activities that use Jetpack components like Compose.
 *
 * 2. enableEdgeToEdge(): Makes the app UI extend into the system bar areas (status/navigation).
 *
 * 3. ViewModelProvider: A utility that provides ViewModels, handling their lifecycle correctly.
 *
 * 4. setContent: The entry point function to build a Compose UI within an Activity.
 *
 * 5. collectAsStateWithLifecycle: A lifecycle-aware way to collect from a Flow and represent it as Compose State.
 *
 * 6. LaunchedEffect: A composable function to run suspend functions (side-effects) safely within the composition.
 *
 * 7. rememberSaveable: Remembers a value across activity/process recreation, unlike `remember`.
 *
 * 8. Scaffold: A standard Material Design layout that provides slots for top bars, bottom bars, FABs, etc.
 */