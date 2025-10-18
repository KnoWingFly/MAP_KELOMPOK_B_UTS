package com.example.map_kelompok_b_uts.ui.splash

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.example.map_kelompok_b_uts.data.local.OnboardingPreferences
import com.example.map_kelompok_b_uts.data.repo.AuthRepository
import com.example.map_kelompok_b_uts.ui.auth.AuthActivity
import com.example.map_kelompok_b_uts.ui.main.MainMenuActivity
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme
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