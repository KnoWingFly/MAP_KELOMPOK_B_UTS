package com.example.map_kelompok_b_uts.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.example.map_kelompok_b_uts.data.datastore.DataStoreManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/*================================== Onboarding Preferences ================================== */

/**
 * Manages saving and reading whether the user has completed onboarding.
 */
class OnboardingPreferences(private val context: Context) {

    // Singleton DataStore instance for onboarding
    private val dataStore: DataStore<Preferences> = DataStoreManager.getOnboardingDataStore(context.applicationContext)

    companion object {
        // Type-safe key for our boolean flag
        private val ONBOARDING_COMPLETED_KEY = booleanPreferencesKey("onboarding_completed")
    }

    /**
     * A reactive stream that emits `true` if onboarding is complete, `false` otherwise.
     */
    val isOnboardingCompleted: Flow<Boolean> = dataStore.data.map { preferences ->
        // Return stored value, or false if it's not set yet
        preferences[ONBOARDING_COMPLETED_KEY] ?: false
    }

    /**
     * Sets the onboarding status to complete.
     */
    suspend fun setOnboardingCompleted() {
        dataStore.edit { preferences ->
            preferences[ONBOARDING_COMPLETED_KEY] = true
        }
    }

    /**
     * Resets the onboarding status to incomplete. its for debugging only
     */
    suspend fun resetOnboarding() {
        dataStore.edit { preferences ->
            preferences[ONBOARDING_COMPLETED_KEY] = false
        }
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. DataStore: Modern data storage to replace SharedPreferences, works asynchronously with Flows.
 *
 * 2. Flow: A stream of data that can be collected asynchronously. Part of Kotlin Coroutines.
 *
 * 3. suspend fun: A function that can be paused and resumed, for non-blocking async code.
 *
 * 4. map: An operator that transforms each item emitted by a Flow.
 *
 * 5. companion object: An object tied to a class, used for static-like members/constants.
 */