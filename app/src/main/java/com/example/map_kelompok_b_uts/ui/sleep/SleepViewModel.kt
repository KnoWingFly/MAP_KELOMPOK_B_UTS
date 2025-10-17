package com.example.map_kelompok_b_uts.ui.sleep

import android.util.Log
import androidx.lifecycle.ViewModel
import com.example.map_kelompok_b_uts.data.model.SleepQuality
import com.example.map_kelompok_b_uts.data.model.SleepSchedule
import com.example.map_kelompok_b_uts.data.model.SleepStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.threeten.bp.LocalDateTime

/*================================== Sleep View Model ================================== */
/**
 * Manages UI state and business logic for all sleep-related features.
 */
class SleepViewModel : ViewModel() {

    // Private mutable state for internal updates
    private val _sleepQuality = MutableStateFlow(
        SleepQuality(
            score = 80,
            averageDuration = "6-8 Hours",
            sleepStatus = "Good",
            lastNightHours = 7.5f
        )
    )
    // Public read-only state for UI to observe
    val sleepQuality: StateFlow<SleepQuality> = _sleepQuality.asStateFlow()

    private val _sleepSchedules = MutableStateFlow<List<SleepSchedule>>(emptyList())
    val sleepSchedules: StateFlow<List<SleepSchedule>> = _sleepSchedules.asStateFlow()

    // Tracks the ID of the currently active sleep session, if any.
    private val _activeSleepSessionId = MutableStateFlow<String?>(null)
/*    val activeSleepSessionId: StateFlow<String?> = _activeSleepSessionId.asStateFlow()*/

    // Records the exact start time of a sleep session.
    private val _sleepStartTime = MutableStateFlow<LocalDateTime?>(null)
    val sleepStartTime: StateFlow<LocalDateTime?> = _sleepStartTime.asStateFlow()

    /**
     * Starts a sleep session by recording the current time.
     */
    fun startSleepSession(scheduleId: String) {
        _activeSleepSessionId.value = scheduleId
        _sleepStartTime.value = LocalDateTime.now()
        Log.d("SleepViewModel", "Starting sleep session for schedule ID: $scheduleId at ${_sleepStartTime.value}")
    }

    /**
     * Ends the sleep session and updates sleep quality stats.
     */
    fun endSleepSession(durationMinutes: Long) {
        val durationHours = durationMinutes / 60f

        // Update sleep quality data with the results from the last session.
        val newScore = calculateSleepScore(durationHours)
        _sleepQuality.value = _sleepQuality.value.copy(
            lastNightHours = durationHours,
            score = newScore,
            sleepStatus = when {
                newScore >= 85 -> "Excellent"
                newScore >= 70 -> "Good"
                newScore >= 50 -> "Fair"
                else -> "Poor"
            }
        )

        // Reset active session state.
        _activeSleepSessionId.value = null
        _sleepStartTime.value = null

        Log.d("SleepViewModel", "Sleep session ended. Duration: ${durationHours}h, Score: $newScore")
    }

    /**
     * Gets a descriptive status based on the current sleep score.
     */
    fun getSleepStatus(): SleepStatus {
        return SleepStatus.fromScore(_sleepQuality.value.score)
    }

    /**
     * Calculates a sleep score out of 100 based on hours slept.
     */
    fun calculateSleepScore(hours: Float, qualityFactor: Float = 0.9f): Int {
        val hourScore = when {
            hours < 4 -> 30
            hours < 6 -> 50
            hours in 6.0..9.0 -> 90 // Ideal range
            hours > 9 -> 70
            else -> 60
        }
        // Ensure score is between 0 and 100
        return (hourScore * qualityFactor).toInt().coerceIn(0, 100)
    }

    // --- Schedule Management Functions ---

    /**
     * Adds a new sleep schedule to the list.
     */
    fun addSchedule(schedule: SleepSchedule) {
        _sleepSchedules.value = _sleepSchedules.value + schedule
    }

    /**
     * Updates an existing schedule in the list.
     */
    /*fun updateSchedule(scheduleId: String, newSchedule: SleepSchedule) {
        _sleepSchedules.value = _sleepSchedules.value.map {
            if (it.id == scheduleId) newSchedule else it
        }
    }*/

    /**
     * Removes a schedule from the list.
     */
    fun deleteSchedule(scheduleId: String) {
        _sleepSchedules.value = _sleepSchedules.value.filter { it.id != scheduleId }
    }

    /**
     * Directly updates the entire sleep quality object.
     */
    /*fun updateSleepQuality(quality: SleepQuality) {
        _sleepQuality.value = quality
    }*/

    /**
     * Toggles the enabled state of a specific schedule.
     */
    /*fun toggleSchedule(scheduleId: String) {
        _sleepSchedules.value = _sleepSchedules.value.map { schedule ->
            if (schedule.id == scheduleId) {
                schedule.copy(isEnabled = !schedule.isEnabled)
            } else {
                schedule
            }
        }
    }*/
}


/*================================== More Explanation ================================== */
/*
 * 1. ViewModel: A class designed to store and manage UI-related data in a lifecycle-conscious way. Survives config changes.
 *
 * 2. MutableStateFlow: A state-holder observable flow that emits current and new state updates to its collectors.
 *
 * 3. StateFlow: A read-only version of MutableStateFlow, used to expose state to the UI safely.
 *
 * 4. asStateFlow(): Extension function to convert a MutableStateFlow into a read-only StateFlow.
 *
 * 5. copy(): A function provided by data classes to create a new object with some properties changed.

 *
 * 6. coerceIn(): Kotlin extension function to ensure a value falls within a specified range.
 */