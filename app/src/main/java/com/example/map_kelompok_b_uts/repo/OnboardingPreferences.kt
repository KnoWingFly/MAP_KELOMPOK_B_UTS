package com.example.map_kelompok_b_uts.repo

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Manages the onboarding completion state using Jetpack DataStore.
class OnboardingPreferences(private val context: Context) {

    // A companion object for hold constants for this class.
    companion object {
        // Defines the key for storing the onboarding completion status.
        private val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    // A Flow that emits the current onboarding completion status.
    val isOnboardingCompleted: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            // Reads the boolean value associated with the ONBOARDING_COMPLETED key.
            preferences[ONBOARDING_COMPLETED] ?: false
        }

    // A suspend function to mark the onboarding process as completed.
    suspend fun setOnboardingCompleted() {
        context.dataStore.edit { preferences ->
            preferences[ONBOARDING_COMPLETED] = true
        }
    }

    // A suspend function to clear or reset the onboarding completion status.
    suspend fun clearOnboardingCompleted() {
        context.dataStore.edit { preferences ->
            preferences.remove(ONBOARDING_COMPLETED)
        }
    }
}