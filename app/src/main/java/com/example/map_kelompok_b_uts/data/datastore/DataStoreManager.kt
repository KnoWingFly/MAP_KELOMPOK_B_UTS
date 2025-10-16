package com.example.map_kelompok_b_uts.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

/*================================== DataStore Manager ================================== */

/**
 * Manages and provides singleton instances of different DataStores.
 */
object DataStoreManager {

    // Creates a singleton DataStore for detection history, tied to the app context.
    private val Context.detectionHistoryStore: DataStore<Preferences> by preferencesDataStore(
        name = "detection_history"
    )

    // Creates a singleton DataStore for onboarding preferences.
    private val Context.onboardingStore: DataStore<Preferences> by preferencesDataStore(
        name = "onboarding_prefs"
    )

    /**
     * Provides the singleton DataStore for detection history.
     */
    fun getDetectionHistoryDataStore(context: Context): DataStore<Preferences> {
        return context.detectionHistoryStore
    }

    /**
     * Provides the singleton DataStore for onboarding status.
     */
    fun getOnboardingDataStore(context: Context): DataStore<Preferences> {
        return context.onboardingStore
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. object: A Kotlin keyword to declare a singleton class. Only one instance of this class will ever exist.
 *
 * 2. preferencesDataStore: A property delegate that creates and manages a singleton instance of Preferences DataStore.
 */