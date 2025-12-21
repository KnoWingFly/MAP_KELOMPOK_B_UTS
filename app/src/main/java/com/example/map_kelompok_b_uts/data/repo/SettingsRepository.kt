package com.example.map_kelompok_b_uts.data.repo

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/*================================== App Settings Models ==================================*/

/** Stores general app settings synced with Firestore */
data class AppSettings(
    val sleepRemindersEnabled: Boolean = true,  
    val hydrationRemindersEnabled: Boolean = true,
    val dailyStepGoal: Int = 10000,
    val dailyWaterGoal: Int = 8,
    val isDarkMode: Boolean? = null  // null means follow system
)

/*================================== Settings Repository ==================================*/

/**
 * Manages app-wide settings like reminders and daily goals.
 * Uses Firestore for cloud sync and provides a singleton for consistent state.
 */
class SettingsRepository(context: Context) {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun getUserId(): String? = auth.currentUser?.uid

    private fun getSettingsRef() =
        getUserId()?.let { firestore.collection("users").document(it).collection("settings").document("appSettings") }

    init {
        loadSettings()
    }

    private fun loadSettings() {
        getSettingsRef()?.addSnapshotListener { snapshot, error ->
            if (error != null) return@addSnapshotListener

            val settings = if (snapshot != null && snapshot.exists()) {
                AppSettings(
                    sleepRemindersEnabled = snapshot.getBoolean("sleepRemindersEnabled") ?: true,
                    hydrationRemindersEnabled = snapshot.getBoolean("hydrationRemindersEnabled") ?: true,
                    dailyStepGoal = snapshot.getLong("dailyStepGoal")?.toInt() ?: 10000,
                    dailyWaterGoal = snapshot.getLong("dailyWaterGoal")?.toInt() ?: 8,
                    isDarkMode = if (snapshot.contains("isDarkMode")) snapshot.getBoolean("isDarkMode") else null
                )
            } else {
                AppSettings()
            }

            _settings.value = settings
        }
    }

    fun getSettingsFlow(): Flow<AppSettings> = callbackFlow {
        val listener = getSettingsRef()?.addSnapshotListener { snapshot, error ->
            if (error != null) return@addSnapshotListener

            val settings = if (snapshot != null && snapshot.exists()) {
                AppSettings(
                    sleepRemindersEnabled = snapshot.getBoolean("sleepRemindersEnabled") ?: true,
                    hydrationRemindersEnabled = snapshot.getBoolean("hydrationRemindersEnabled") ?: true,
                    dailyStepGoal = snapshot.getLong("dailyStepGoal")?.toInt() ?: 10000,
                    dailyWaterGoal = snapshot.getLong("dailyWaterGoal")?.toInt() ?: 8,
                    isDarkMode = if (snapshot.contains("isDarkMode")) snapshot.getBoolean("isDarkMode") else null
                )
            } else {
                AppSettings()
            }

            trySend(settings)
        }

        awaitClose { listener?.remove() }
    }

    suspend fun setSleepReminders(enabled: Boolean) {
        _settings.value = _settings.value.copy(sleepRemindersEnabled = enabled)
        saveSettings()
    }

    suspend fun setHydrationReminders(enabled: Boolean) {
        _settings.value = _settings.value.copy(hydrationRemindersEnabled = enabled)
        saveSettings()
    }

    suspend fun setDailyStepGoal(goal: Int) {
        _settings.value = _settings.value.copy(dailyStepGoal = goal)
        saveSettings()
    }

    suspend fun setDailyWaterGoal(goal: Int) {
        _settings.value = _settings.value.copy(dailyWaterGoal = goal)
        saveSettings()
    }

    suspend fun setDarkMode(isDarkMode: Boolean?) {
        _settings.value = _settings.value.copy(isDarkMode = isDarkMode)
        saveSettings()
    }

    suspend fun resetToDefaults() {
        _settings.value = AppSettings()
        saveSettings()
    }

    private suspend fun saveSettings() {
        try {
            val data = hashMapOf<String, Any?>(
                "sleepRemindersEnabled" to _settings.value.sleepRemindersEnabled,
                "hydrationRemindersEnabled" to _settings.value.hydrationRemindersEnabled,
                "dailyStepGoal" to _settings.value.dailyStepGoal,
                "dailyWaterGoal" to _settings.value.dailyWaterGoal,
                "isDarkMode" to _settings.value.isDarkMode
            )

            getSettingsRef()?.set(data)?.await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getCacheSize(context: Context): Long {
        var size: Long = 0
        context.cacheDir?.let { cacheDir ->
            cacheDir.walkTopDown().forEach { file ->
                if (file.isFile) {
                    size += file.length()
                }
            }
        }
        return size
    }

    fun clearCache(context: Context): Long {
        val cacheDir = context.cacheDir
        val freedSpace = getCacheSize(context)
        cacheDir?.deleteRecursively()
        return freedSpace
    }

    companion object {
        @Volatile
        private var INSTANCE: SettingsRepository? = null

        fun getInstance(context: Context): SettingsRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SettingsRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
