package com.example.map_kelompok_b_uts.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.example.map_kelompok_b_uts.data.repo.dataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/*================================== Onboarding Preferences ================================== */

/**
 * Manages onboarding completion state using Jetpack DataStore.
 */
class OnboardingPreferences(private val context: Context) {

    // Keys for DataStore preferences
    companion object {
        private val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    /**
     * Emits true if onboarding is completed, false otherwise.
     */
    val isOnboardingCompleted: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            // Defaults to false if the key doesn't exist yet.
            preferences[ONBOARDING_COMPLETED] ?: false
        }

    /**
     * Marks the onboarding process as completed.
     */
    suspend fun setOnboardingCompleted() {
        context.dataStore.edit { preferences ->
            preferences[ONBOARDING_COMPLETED] = true
        }
    }

    /**
     * Resets the onboarding completion status.
     */
    suspend fun clearOnboardingCompleted() {
        context.dataStore.edit { preferences ->
            preferences.remove(ONBOARDING_COMPLETED)
        }
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. DataStore: Modern data storage to replace SharedPreferences, works asynchronously with Flows.
 *
 * 2. Flow: A stream of data that can be collected asynchronously. Part of Kotlin Coroutines.
 *
 * 3. suspend function: A function that can be paused and resumed, for non-blocking async code.
 *
 * 4. map: An operator that transforms each item emitted by a Flow.
 *
 * 5. companion object: An object tied to a class, used for static-like members/constants.
 *
 * 6. booleanPreferencesKey: A type-safe key for accessing a boolean value in DataStore.
 */