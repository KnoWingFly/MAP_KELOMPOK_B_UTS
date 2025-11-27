package com.example.map_kelompok_b_uts.ui.splash

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.example.map_kelompok_b_uts.data.local.OnboardingPreferences
import com.example.map_kelompok_b_uts.data.repo.AuthRepository
import com.example.map_kelompok_b_uts.ui.auth.AuthActivity
import com.example.map_kelompok_b_uts.ui.main.MainMenuActivity
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme
import com.google.firebase.FirebaseApp // <-- ADD THIS IMPORT
import com.google.firebase.appcheck.FirebaseAppCheck // <-- ADD THIS IMPORT
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory // <-- ADD THIS IMPORT
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Splash activity that checks authentication and onboarding status before routing to appropriate screen.
 */
@SuppressLint("CustomSplashScreen")
class SplashActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MAPUTSTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SplashScreen()
                }
            }
        }

        // --- START OF APP CHECK FIX ---
        // This code initializes App Check and tells it to
        // generate a debug token in your Logcat.
        FirebaseApp.initializeApp(this)
        val firebaseAppCheck = FirebaseAppCheck.getInstance()
        firebaseAppCheck.installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        )
        // --- END OF APP CHECK FIX ---

        // Check status and navigate after splash screen is rendered
        lifecycleScope.launch {
            checkStatusAndNavigate()
        }
    }

    /**
     * Checks onboarding completion and authentication status, then navigates to appropriate screen.
     */
    private suspend fun checkStatusAndNavigate() {
        // Minimum splash duration for better UX (adjust as needed)
        delay(1500)

        val onboardingPrefs = OnboardingPreferences(this)
        val authRepository = AuthRepository(this)

        // Get onboarding status
        val isOnboardingCompleted = onboardingPrefs.isOnboardingCompleted.first()

        // Determine destination
        val destination = when {
            // User hasn't completed onboarding -> Go to AuthActivity (shows onboarding)
            !isOnboardingCompleted -> AuthActivity::class.java

            // User completed onboarding AND is logged in -> Go to Dashboard
            authRepository.currentUser != null -> MainMenuActivity::class.java

            // User completed onboarding but NOT logged in -> Go to AuthActivity (shows login)
            else -> AuthActivity::class.java
        }

        // Navigate to destination
        startActivity(Intent(this, destination))
        finish()
    }
}