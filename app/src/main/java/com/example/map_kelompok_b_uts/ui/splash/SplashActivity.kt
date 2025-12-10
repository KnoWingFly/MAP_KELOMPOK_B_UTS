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
import com.example.map_kelompok_b_uts.data.local.SessionPreferences
import com.example.map_kelompok_b_uts.data.repo.AuthRepository
import com.example.map_kelompok_b_uts.ui.auth.AuthActivity
import com.example.map_kelompok_b_uts.ui.main.MainMenuActivity
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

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

        FirebaseApp.initializeApp(this)
        val firebaseAppCheck = FirebaseAppCheck.getInstance()
        firebaseAppCheck.installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        )

        lifecycleScope.launch {
            checkStatusAndNavigate()
        }
    }

    private suspend fun checkStatusAndNavigate() {
        delay(1500)

        val onboardingPrefs = OnboardingPreferences(this)
        val sessionPrefs = SessionPreferences(this)
        val authRepository = AuthRepository(this)

        val isOnboardingCompleted = onboardingPrefs.isOnboardingCompleted.first()
        val rememberMe = sessionPrefs.getRememberMeSync()

        if (!rememberMe && authRepository.currentUser != null) {
            authRepository.signOut()
            sessionPrefs.clearSession()
        }

        val destination = when {
            !isOnboardingCompleted -> AuthActivity::class.java
            authRepository.currentUser != null -> MainMenuActivity::class.java
            else -> AuthActivity::class.java
        }

        startActivity(Intent(this, destination))
        finish()
    }
}