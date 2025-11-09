package com.example.map_kelompok_b_uts.ui.sleep

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.map_kelompok_b_uts.data.model.NotificationPreferences
import com.example.map_kelompok_b_uts.data.model.SleepQuality
import com.example.map_kelompok_b_uts.data.model.SleepSchedule
import com.example.map_kelompok_b_uts.data.model.SleepStatus
import com.example.map_kelompok_b_uts.data.repo.NotificationPreferencesRepository
import com.example.map_kelompok_b_uts.data.repo.SleepRepository
import com.example.map_kelompok_b_uts.notifications.SleepNotificationScheduler
import com.example.map_kelompok_b_uts.notifications.SleepSessionService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.threeten.bp.LocalDateTime

class SleepViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SleepRepository()
    private val notificationRepository = NotificationPreferencesRepository()
    private val notificationScheduler = SleepNotificationScheduler(application)

    private val _sleepQuality = MutableStateFlow(
        SleepQuality(
            score = 80,
            averageDuration = "6-8 Hours",
            sleepStatus = "Good",
            lastNightHours = 7.5f
        )
    )
    val sleepQuality: StateFlow<SleepQuality> = _sleepQuality.asStateFlow()

    private val _sleepSchedules = MutableStateFlow<List<SleepSchedule>>(emptyList())
    val sleepSchedules: StateFlow<List<SleepSchedule>> = _sleepSchedules.asStateFlow()

    private val _notificationPreferences = MutableStateFlow(NotificationPreferences())
    val notificationPreferences: StateFlow<NotificationPreferences> = _notificationPreferences.asStateFlow()

    private val _activeSleepSessionId = MutableStateFlow<String?>(null)

    private val _sleepStartTime = MutableStateFlow<LocalDateTime?>(null)
    val sleepStartTime: StateFlow<LocalDateTime?> = _sleepStartTime.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        checkActiveSession()
        observeSleepSchedules()
        observeSleepQuality()
        observeNotificationPreferences()
    }

    private fun checkActiveSession() {
        val activeSession = SleepSessionService.getActiveSession(getApplication())
        if (activeSession != null) {
            Log.d("SleepViewModel", "Restoring active session: ${activeSession.first} from ${activeSession.second}")
            _activeSleepSessionId.value = activeSession.first
            _sleepStartTime.value = activeSession.second
        } else {
            Log.d("SleepViewModel", "No active session found")
        }
    }

    private fun observeSleepSchedules() {
        viewModelScope.launch {
            repository.getSleepSchedules().collect { result ->
                result.onSuccess { schedules ->
                    _sleepSchedules.value = schedules
                    rescheduleNotifications()
                }.onFailure { error ->
                    _errorMessage.value = "Failed to load schedules: ${error.message}"
                    Log.e("SleepViewModel", "Error loading schedules", error)
                }
            }
        }
    }

    private fun observeSleepQuality() {
        viewModelScope.launch {
            repository.getSleepQuality().collect { result ->
                result.onSuccess { quality ->
                    _sleepQuality.value = quality
                }.onFailure { error ->
                    _errorMessage.value = "Failed to load sleep quality: ${error.message}"
                    Log.e("SleepViewModel", "Error loading sleep quality", error)
                }
            }
        }
    }

    private fun observeNotificationPreferences() {
        viewModelScope.launch {
            notificationRepository.getNotificationPreferences().collect { result ->
                result.onSuccess { preferences ->
                    _notificationPreferences.value = preferences
                    rescheduleNotifications()
                }.onFailure { error ->
                    _errorMessage.value = "Failed to load notification preferences: ${error.message}"
                    Log.e("SleepViewModel", "Error loading notification preferences", error)
                }
            }
        }
    }

    fun startSleepSession(scheduleId: String) {
        val existingSession = SleepSessionService.getActiveSession(getApplication())
        if (existingSession != null && existingSession.first == scheduleId) {
            Log.d("SleepViewModel", "Session already active for schedule ID: $scheduleId, restoring state")
            _activeSleepSessionId.value = existingSession.first
            _sleepStartTime.value = existingSession.second
            return
        }

        val startTime = LocalDateTime.now()
        _activeSleepSessionId.value = scheduleId
        _sleepStartTime.value = startTime

        SleepSessionService.startSession(getApplication(), scheduleId, startTime)

        Log.d("SleepViewModel", "Starting sleep session for schedule ID: $scheduleId at $startTime")
    }

    fun endSleepSession(durationMinutes: Long) {
        val durationHours = durationMinutes / 60f

        val newScore = calculateSleepScore(durationHours)
        val updatedQuality = _sleepQuality.value.copy(
            lastNightHours = durationHours,
            score = newScore,
            sleepStatus = when {
                newScore >= 85 -> "Excellent"
                newScore >= 70 -> "Good"
                newScore >= 50 -> "Fair"
                else -> "Poor"
            }
        )

        viewModelScope.launch {
            _isLoading.value = true
            repository.updateSleepQuality(updatedQuality).onSuccess {
                _sleepQuality.value = updatedQuality
                Log.d("SleepViewModel", "Sleep session ended. Duration: ${durationHours}h, Score: $newScore")
            }.onFailure { error ->
                _errorMessage.value = "Failed to save sleep session: ${error.message}"
                Log.e("SleepViewModel", "Error saving sleep session", error)
            }
            _isLoading.value = false
        }

        SleepSessionService.stopSession(getApplication())

        _activeSleepSessionId.value = null
        _sleepStartTime.value = null
    }

    fun getSleepStatus(): SleepStatus {
        return SleepStatus.fromScore(_sleepQuality.value.score)
    }

    fun calculateSleepScore(hours: Float, qualityFactor: Float = 0.9f): Int {
        val hourScore = when {
            hours < 4 -> 30
            hours < 6 -> 50
            hours in 6.0..9.0 -> 90
            hours > 9 -> 70
            else -> 60
        }
        return (hourScore * qualityFactor).toInt().coerceIn(0, 100)
    }

    fun addSchedule(schedule: SleepSchedule) {
        viewModelScope.launch {
            _isLoading.value = true
            repository.addSleepSchedule(schedule).onSuccess {
                Log.d("SleepViewModel", "Schedule added successfully")
            }.onFailure { error ->
                _errorMessage.value = "Failed to add schedule: ${error.message}"
                Log.e("SleepViewModel", "Error adding schedule", error)
            }
            _isLoading.value = false
        }
    }

    fun updateSchedule(schedule: SleepSchedule) {
        viewModelScope.launch {
            _isLoading.value = true
            repository.updateSleepSchedule(schedule).onSuccess {
                Log.d("SleepViewModel", "Schedule updated successfully")
            }.onFailure { error ->
                _errorMessage.value = "Failed to update schedule: ${error.message}"
                Log.e("SleepViewModel", "Error updating schedule", error)
            }
            _isLoading.value = false
        }
    }

    fun deleteSchedule(scheduleId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            repository.deleteSleepSchedule(scheduleId).onSuccess {
                notificationScheduler.cancelNotification(scheduleId)
                Log.d("SleepViewModel", "Schedule deleted successfully")
            }.onFailure { error ->
                _errorMessage.value = "Failed to delete schedule: ${error.message}"
                Log.e("SleepViewModel", "Error deleting schedule", error)
            }
            _isLoading.value = false
        }
    }

    fun updateNotificationPreferences(preferences: NotificationPreferences) {
        viewModelScope.launch {
            _isLoading.value = true
            notificationRepository.updateNotificationPreferences(preferences).onSuccess {
                Log.d("SleepViewModel", "Notification preferences updated successfully")
                rescheduleNotifications()
            }.onFailure { error ->
                _errorMessage.value = "Failed to update notification preferences: ${error.message}"
                Log.e("SleepViewModel", "Error updating notification preferences", error)
            }
            _isLoading.value = false
        }
    }

    private fun rescheduleNotifications() {
        val schedules = _sleepSchedules.value
        val preferences = _notificationPreferences.value
        if (schedules.isNotEmpty()) {
            notificationScheduler.scheduleNotifications(schedules, preferences)
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}