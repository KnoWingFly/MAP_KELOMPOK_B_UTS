package com.example.map_kelompok_b_uts.ui.sleep

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.map_kelompok_b_uts.data.model.NotificationPreferences
import com.example.map_kelompok_b_uts.data.model.SleepHistory
import com.example.map_kelompok_b_uts.data.model.SleepQuality
import com.example.map_kelompok_b_uts.data.model.SleepSchedule
import com.example.map_kelompok_b_uts.data.model.SleepStatus
import com.example.map_kelompok_b_uts.data.repo.NotificationPreferencesRepository
import com.example.map_kelompok_b_uts.data.repo.SleepRepository
import com.example.map_kelompok_b_uts.notifications.SleepNotificationScheduler
import com.example.map_kelompok_b_uts.notifications.SleepSessionService
import com.example.map_kelompok_b_uts.sensors.SleepAnalyzer
import com.example.map_kelompok_b_uts.sensors.SensorSnapshot
import com.example.map_kelompok_b_uts.sensors.SensorTracker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.threeten.bp.LocalDateTime
import org.threeten.bp.LocalDate

/*================================== Sleep ViewModel ==================================*/

/** Manages sleep session tracking, history, quality calculation, and sensor data */
class SleepViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SleepRepository()
    private val notificationRepository = NotificationPreferencesRepository()
    private val notificationScheduler = SleepNotificationScheduler(application)
    private val sensorTracker = SensorTracker(application)

    private val _sleepQuality = MutableStateFlow(
        SleepQuality(
            score = 0,
            averageDuration = "No Data",
            sleepStatus = "No Data Yet",
            lastNightHours = 0f
        )
    )
    val sleepQuality: StateFlow<SleepQuality> = _sleepQuality.asStateFlow()

    private val _sleepSchedules = MutableStateFlow<List<SleepSchedule>>(emptyList())
    val sleepSchedules: StateFlow<List<SleepSchedule>> = _sleepSchedules.asStateFlow()

    private val _sleepHistory = MutableStateFlow<List<SleepHistory>>(emptyList())
    val sleepHistory: StateFlow<List<SleepHistory>> = _sleepHistory.asStateFlow()

    private val _notificationPreferences = MutableStateFlow(NotificationPreferences())
    val notificationPreferences: StateFlow<NotificationPreferences> = _notificationPreferences.asStateFlow()

    private val _activeSleepSessionId = MutableStateFlow<String?>(null)

    private val _sleepStartTime = MutableStateFlow<LocalDateTime?>(null)
    val sleepStartTime: StateFlow<LocalDateTime?> = _sleepStartTime.asStateFlow()

    private val _currentSensorData = MutableStateFlow<SensorSnapshot?>(null)
    val currentSensorData: StateFlow<SensorSnapshot?> = _currentSensorData.asStateFlow()

    private val _sensorHistory = MutableStateFlow<List<SensorSnapshot>>(emptyList())
    val sensorHistory: StateFlow<List<SensorSnapshot>> = _sensorHistory.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isCalibrating = MutableStateFlow(false)
    val isCalibrating: StateFlow<Boolean> = _isCalibrating.asStateFlow()

    private val _audioPermissionDenied = MutableStateFlow(false)
    val audioPermissionDenied: StateFlow<Boolean> = _audioPermissionDenied.asStateFlow()

    init {
        checkActiveSession()
        observeSleepSchedules()
        observeSleepQuality()
        observeSleepHistory()
        observeNotificationPreferences()
        observeCalibrationStatus()
        observeAudioPermission()
    }

    private fun checkActiveSession() {
        val activeSession = SleepSessionService.getActiveSession(getApplication())
        if (activeSession != null) {
            Log.d("SleepViewModel", "Restoring active session: ${activeSession.first} from ${activeSession.second}")
            _activeSleepSessionId.value = activeSession.first
            _sleepStartTime.value = activeSession.second
            // Don't restart tracking - just observe existing sensor data
            startObservingSensors()
        } else {
            Log.d("SleepViewModel", "No active session found")
        }
    }

    private fun observeSleepSchedules() {
        viewModelScope.launch {
            try {
                repository.getSleepSchedules().collect { result ->
                    result.onSuccess { schedules ->
                        _sleepSchedules.value = schedules
                        rescheduleNotifications()
                    }.onFailure { error ->
                        if (!isPermissionDenied(error)) {
                            _errorMessage.value = "Failed to load schedules: ${error.message}"
                        }
                        Log.e("SleepViewModel", "Error loading schedules", error)
                    }
                }
            } catch (e: Exception) {
                Log.e("SleepViewModel", "Schedules collector cancelled", e)
            }
        }
    }

    private fun observeSleepQuality() {
        viewModelScope.launch {
            try {
                repository.getSleepQuality().collect { result ->
                    result.onSuccess { quality ->
                        _sleepQuality.value = quality
                    }.  onFailure { error ->
                        if (!isPermissionDenied(error)) {
                            _errorMessage.value = "Failed to load sleep quality: ${error.message}"
                        }
                        Log.e("SleepViewModel", "Error loading sleep quality", error)
                    }
                }
            } catch (e: Exception) {
                Log.e("SleepViewModel", "Sleep quality collector cancelled", e)
            }
        }
    }

    private fun observeSleepHistory() {
        viewModelScope.launch {
            try {
                repository.getSleepHistory().collect { result ->
                    result.onSuccess { history ->
                        _sleepHistory.value = history
                        calculateSleepQualityFromHistory(history)
                    }.onFailure { error ->
                        if (!isPermissionDenied(error)) {
                            _errorMessage.value = "Failed to load sleep history: ${error.message}"
                        }
                        Log.e("SleepViewModel", "Error loading sleep history", error)
                    }
                }
            } catch (e: Exception) {
                Log.e("SleepViewModel", "Sleep history collector cancelled", e)
            }
        }
    }

    private fun observeNotificationPreferences() {
        viewModelScope.launch {
            try {
                notificationRepository.getNotificationPreferences().collect { result ->
                    result.onSuccess { preferences ->
                        _notificationPreferences.value = preferences
                        rescheduleNotifications()
                    }.onFailure { error ->
                        if (!isPermissionDenied(error)) {
                            _errorMessage.value = "Failed to load notification preferences: ${error.message}"
                        }
                        Log.e("SleepViewModel", "Error loading notification preferences", error)
                    }
                }
            } catch (e: Exception) {
                Log.e("SleepViewModel", "Notification preferences collector cancelled", e)
            }
        }
    }

    private fun isPermissionDenied(error: Throwable): Boolean {
        return error.message?.contains("PERMISSION_DENIED") == true ||
               error.cause?.message?.contains("PERMISSION_DENIED") == true
    }

    private fun observeCalibrationStatus() {
        viewModelScope.launch {
            sensorTracker.isCalibrating.collect {
                _isCalibrating.value = it
            }
        }
    }

    private fun observeAudioPermission() {
        viewModelScope.launch {
            sensorTracker.audioPermissionDenied.collect {
                _audioPermissionDenied.value = it
            }
        }
    }

    fun startSleepSession(scheduleId: String) {
        val existingSession = SleepSessionService.getActiveSession(getApplication())
        if (existingSession != null && existingSession.first == scheduleId) {
            Log.d("SleepViewModel", "Session already active for schedule ID: $scheduleId, restoring state")
            _activeSleepSessionId.value = existingSession.first
            _sleepStartTime.value = existingSession.second
            startObservingSensors()
            return
        }

        val startTime = LocalDateTime.now()
        _activeSleepSessionId.value = scheduleId
        _sleepStartTime.value = startTime


        SleepSessionService.startSession(getApplication(), scheduleId, startTime)
        sensorTracker.startTracking(viewModelScope)

        startObservingSensors()

        Log.d("SleepViewModel", "Started sleep session for schedule ID: $scheduleId at $startTime")
    }

    private fun startObservingSensors() {
        viewModelScope.launch {
            sensorTracker.getSnapshotsFlow().collect { snapshots ->
                _sensorHistory.value = snapshots
                if (snapshots.isNotEmpty()) {
                    _currentSensorData.value = snapshots.last()
                }
            }
        }
    }

    fun endSleepSession(durationMinutes: Long, shouldSave: Boolean = true): SleepHistory? {
        val scheduleId = _activeSleepSessionId.value
        val startTime = _sleepStartTime.value ?: LocalDateTime.now().minusMinutes(durationMinutes)
        val endTime = LocalDateTime.now()

        val sensorSnapshots = sensorTracker.stopTracking()

        _activeSleepSessionId.value = null
        _sleepStartTime.value = null
        _sensorHistory.value = emptyList()
        _currentSensorData.value = null

        SleepSessionService.stopSession(getApplication())

        if (!shouldSave) {
            return null
        }

        val sessionStatus = if (durationMinutes >= 5) "COMPLETED" else "EXPIRED"

        val analysisResult = SleepAnalyzer.analyze(
            totalMinutes = durationMinutes,
            snapshots = sensorSnapshots,
            calibrationData = sensorTracker.getCalibrationData(),
            userAverageSleepHours = _sleepQuality.value.lastNightHours
        )

        val sleepHistory = SleepHistory(
            scheduleId = scheduleId,
            startTime = startTime,
            endTime = endTime,
            durationMinutes = durationMinutes,
            remMinutes = analysisResult.remMinutes,
            deepSleepMinutes = analysisResult.deepSleepMinutes,
            lightSleepMinutes = analysisResult.lightSleepMinutes,
            awakeMinutes = analysisResult.awakeMinutes,
            efficiency = analysisResult.efficiency,
            disturbances = analysisResult.disturbances,
            sleepCycles = analysisResult.sleepCycles,
            score = analysisResult.score,
            category = analysisResult.category,
            sensorSnapshots = sensorSnapshots,
            status = sessionStatus
        )

        val durationHours = durationMinutes / 60f
        val updatedQuality = _sleepQuality.value.copy(
            lastNightHours = durationHours,
            score = analysisResult.score,
            sleepStatus = analysisResult.category
        )

        viewModelScope.launch {
            _isLoading.value = true

            repository.saveSleepHistory(sleepHistory).onFailure { error ->
                _errorMessage.value = "Failed to save sleep history: ${error.message}"
                Log.e("SleepViewModel", "Error saving sleep history", error)
            }

            repository.updateSleepQuality(updatedQuality).onSuccess {
                _sleepQuality.value = updatedQuality
                Log.d("SleepViewModel", "Sleep session ended. Duration: ${durationHours}h, Score: ${analysisResult.score}, Status: $sessionStatus")
            }.onFailure { error ->
                _errorMessage.value = "Failed to update sleep quality: ${error.message}"
                Log.e("SleepViewModel", "Error updating sleep quality", error)
            }

            _isLoading.value = false
        }

        return sleepHistory
    }

    fun canStartSession(date: LocalDate): Boolean {
        val today = LocalDate.now()
        return !date.isAfter(today)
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

    private fun calculateSleepQualityFromHistory(history: List<SleepHistory>) {
        if (history.isEmpty()) {
            _sleepQuality.value = SleepQuality(
                score = 0,
                averageDuration = "No Data",
                sleepStatus = "No Data Yet",
                lastNightHours = 0f
            )
            return
        }

        val sevenDaysAgo = org.threeten.bp.LocalDateTime.now().minusDays(7)
        val recentHistory = history.filter { it.endTime.isAfter(sevenDaysAgo) }

        if (recentHistory.isEmpty()) {
            val mostRecent = history.firstOrNull()
            if (mostRecent != null) {
                _sleepQuality.value = SleepQuality(
                    score = mostRecent.score,
                    averageDuration = formatDuration(mostRecent.durationMinutes / 60f),
                    sleepStatus = mostRecent.category,
                    lastNightHours = mostRecent.durationMinutes / 60f
                )
            }
            return
        }

        val averageScore = recentHistory.map { it.score }.average().toInt().coerceIn(0, 100)
        val averageDurationHours = recentHistory.map { it.durationMinutes / 60f }.average().toFloat()
        val lastNight = recentHistory.firstOrNull()
        val lastNightHours = lastNight?.durationMinutes?.div(60f) ?: averageDurationHours

        val status = when {
            averageScore >= 85 -> "Excellent"
            averageScore >= 70 -> "Good"
            averageScore >= 50 -> "Fair"
            else -> "Poor"
        }

        _sleepQuality.value = SleepQuality(
            score = averageScore,
            averageDuration = formatDuration(averageDurationHours),
            sleepStatus = status,
            lastNightHours = lastNightHours
        )

        Log.d("SleepViewModel", "Updated sleep quality from ${recentHistory.size} sessions (7 days): score=$averageScore, avgDuration=${averageDurationHours}h")
    }

    private fun formatDuration(hours: Float): String {
        return when {
            hours < 0.5f -> "< 30 min"
            hours < 1f -> "30-60 min"
            hours < 4f -> "${hours.toInt()}-${(hours + 1).toInt()} Hours"
            hours < 6f -> "4-6 Hours"
            hours < 7f -> "6-7 Hours"
            hours < 8f -> "7-8 Hours"
            hours < 9f -> "8-9 Hours"
            else -> "9+ Hours"
        }
    }

    fun setError(message: String) {
        _errorMessage.value = message
    }

    fun clearError() {
        _errorMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        sensorTracker.stopTracking()
    }
}
