package com.example.map_kelompok_b_uts.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/*================================== Wellness DataStore ================================== */
/**
 * Manages saving and retrieving wellness goal data using Jetpack DataStore.
 */
class WellnessDataStore(private val context: Context) {

    // Companion object holds the DataStore instance and preference keys.
    companion object {
        // Creates a single instance of DataStore for the entire app.
        private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "wellness_preferences")

        // Keys for Sleep Quality
        val SLEEP_CURRENT_KEY = floatPreferencesKey("sleep_current")
        val SLEEP_TARGET_KEY = floatPreferencesKey("sleep_target")
        val SLEEP_UPDATED_KEY = longPreferencesKey("sleep_updated")

        // Keys for Hydration Level
        val HYDRATION_CURRENT_KEY = floatPreferencesKey("hydration_current")
        val HYDRATION_TARGET_KEY = floatPreferencesKey("hydration_target")
        val HYDRATION_UPDATED_KEY = longPreferencesKey("hydration_updated")

        // Keys for Energy Level
        val ENERGY_CURRENT_KEY = floatPreferencesKey("energy_current")
        val ENERGY_TARGET_KEY = floatPreferencesKey("energy_target")
        val ENERGY_UPDATED_KEY = longPreferencesKey("energy_updated")

        // Keys for Health Reminder
        val HEALTH_CURRENT_KEY = floatPreferencesKey("health_current")
        val HEALTH_TARGET_KEY = floatPreferencesKey("health_target")
        val HEALTH_UPDATED_KEY = longPreferencesKey("health_updated")
    }

    /**
     * Saves a goal's current value and updates its timestamp.
     */
    suspend fun saveCurrentValue(goalId: String, value: Float) {
        context.dataStore.edit { preferences ->
            when (goalId) {
                "sleep" -> {
                    preferences[SLEEP_CURRENT_KEY] = value
                    preferences[SLEEP_UPDATED_KEY] = System.currentTimeMillis()
                }
                "hydration" -> {
                    preferences[HYDRATION_CURRENT_KEY] = value
                    preferences[HYDRATION_UPDATED_KEY] = System.currentTimeMillis()
                }
                "energy" -> {
                    preferences[ENERGY_CURRENT_KEY] = value
                    preferences[ENERGY_UPDATED_KEY] = System.currentTimeMillis()
                }
                "health" -> {
                    preferences[HEALTH_CURRENT_KEY] = value
                    preferences[HEALTH_UPDATED_KEY] = System.currentTimeMillis()
                }
            }
        }
    }

    /**
     * Saves a goal's target value.
     */
    suspend fun saveTargetValue(goalId: String, value: Float) {
        context.dataStore.edit { preferences ->
            when (goalId) {
                "sleep" -> preferences[SLEEP_TARGET_KEY] = value
                "hydration" -> preferences[HYDRATION_TARGET_KEY] = value
                "energy" -> preferences[ENERGY_TARGET_KEY] = value
                "health" -> preferences[HEALTH_TARGET_KEY] = value
            }
        }
    }

    /**
     * Gets a goal's current value as a Flow.
     */
    fun getCurrentValue(goalId: String, defaultValue: Float = 0f): Flow<Float> {
        return context.dataStore.data.map { preferences ->
            when (goalId) {
                "sleep" -> preferences[SLEEP_CURRENT_KEY] ?: defaultValue
                "hydration" -> preferences[HYDRATION_CURRENT_KEY] ?: defaultValue
                "energy" -> preferences[ENERGY_CURRENT_KEY] ?: defaultValue
                "health" -> preferences[HEALTH_CURRENT_KEY] ?: defaultValue
                else -> defaultValue
            }
        }
    }

    /**
     * Gets a goal's target value as a Flow.
     */
    fun getTargetValue(goalId: String, defaultValue: Float = 8f): Flow<Float> {
        return context.dataStore.data.map { preferences ->
            when (goalId) {
                "sleep" -> preferences[SLEEP_TARGET_KEY] ?: defaultValue
                "hydration" -> preferences[HYDRATION_TARGET_KEY] ?: 8f
                "energy" -> preferences[ENERGY_TARGET_KEY] ?: 10000f
                "health" -> preferences[HEALTH_TARGET_KEY] ?: 3f
                else -> defaultValue
            }
        }
    }

    /**
     * Gets a goal's last updated timestamp as a Flow.
     */
    fun getLastUpdated(goalId: String): Flow<Long> {
        return context.dataStore.data.map { preferences ->
            when (goalId) {
                "sleep" -> preferences[SLEEP_UPDATED_KEY] ?: 0L
                "hydration" -> preferences[HYDRATION_UPDATED_KEY] ?: 0L
                "energy" -> preferences[ENERGY_UPDATED_KEY] ?: 0L
                "health" -> preferences[HEALTH_UPDATED_KEY] ?: 0L
                else -> 0L
            }
        }
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. DataStore: Modern data storage to replace SharedPreferences; it's asynchronous and safer.
 *
 * 2. Preferences: A DataStore type that stores simple key-value pairs.
 *
 * 3. preferencesDataStore: A property delegate that creates a single app-wide instance of Preferences DataStore.
 *
 * 4. Flow: From Kotlin Coroutines, it emits a stream of values over time. Great for observing data changes.
 *
 * 5. suspend fun: A function that can be paused and resumed, allowing long tasks without blocking the UI.
 *
 * 6. companion object: A block for static members of a class, shared across all instances.
 *
 * 7. map: An operator to transform each item emitted by a Flow.
 *
 * 8. edit: A function to safely update data in DataStore within a transaction.
 */