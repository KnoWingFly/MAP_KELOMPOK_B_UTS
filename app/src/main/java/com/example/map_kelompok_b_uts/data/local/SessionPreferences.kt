package com.example.map_kelompok_b_uts.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.example.map_kelompok_b_uts.data.datastore.DataStoreManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/*================================== Session Preferences ==================================*/

/**
 * Handles the "Remember Me" login preference using DataStore.
 */
class SessionPreferences(context: Context) {

    private val dataStore: DataStore<Preferences> = DataStoreManager.getSessionDataStore(context.applicationContext)

    companion object {
        private val REMEMBER_ME_KEY = booleanPreferencesKey("remember_me")
    }

    val rememberMe: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[REMEMBER_ME_KEY] ?: false
    }

    suspend fun getRememberMeSync(): Boolean {
        return dataStore.data.first()[REMEMBER_ME_KEY] ?: false
    }

    suspend fun setRememberMe(value: Boolean) {
        dataStore.edit { preferences ->
            preferences[REMEMBER_ME_KEY] = value
        }
    }

    suspend fun clearSession() {
        dataStore.edit { preferences ->
            preferences.clear()
        }
    }
}
