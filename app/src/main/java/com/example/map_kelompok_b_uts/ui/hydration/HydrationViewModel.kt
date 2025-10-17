package com.example.map_kelompok_b_uts.ui.hydration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.map_kelompok_b_uts.data.model.HourlyIntake
import com.example.map_kelompok_b_uts.data.model.HydrationData
import com.example.map_kelompok_b_uts.data.model.HydrationSession
import com.example.map_kelompok_b_uts.data.model.WeeklyChallenge
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

/*================================== Hydration ViewModel ================================== */

/**
 * Manages UI state and business logic for the hydration tracking feature.
 */
class HydrationViewModel : ViewModel() {

    // Private mutable state for internal updates
    private val _hydrationData = MutableStateFlow(createInitialData())
    // Public read-only state exposed to the UI
    val hydrationData: StateFlow<HydrationData> = _hydrationData.asStateFlow()

    private val _weeklyChallenges = MutableStateFlow(createWeeklyChallenges())
    val weeklyChallenges: StateFlow<List<WeeklyChallenge>> = _weeklyChallenges.asStateFlow()

    private val _weeklyProgress = MutableStateFlow(23) // Mock progress
    val weeklyProgress: StateFlow<Int> = _weeklyProgress.asStateFlow()

    private val _hourlyData = MutableStateFlow(generateHourlyData())
    val hourlyData: StateFlow<List<HourlyIntake>> = _hourlyData.asStateFlow()

    // Controls the water fill animation
    private val _isAnimating = MutableStateFlow(false)
    val isAnimating: StateFlow<Boolean> = _isAnimating.asStateFlow()

    // Runs when the ViewModel is first created
    init {
        checkAndResetDaily()
    }

    /**
     * Adds a new water intake session and updates relevant states.
     */
    fun addWater(cups: Float) {
        // Run this logic in a coroutine tied to the ViewModel's lifecycle
        viewModelScope.launch {
            _isAnimating.value = true

            val currentData = _hydrationData.value
            val calendar = Calendar.getInstance()
            val hour = calendar.get(Calendar.HOUR_OF_DAY)

            val newSession = HydrationSession(
                timestamp = System.currentTimeMillis(),
                cupsAdded = cups,
                hour = hour
            )

            // Create new lists/values instead of modifying old ones (immutability)
            val updatedSessions = currentData.sessions + newSession
            val newCups = (currentData.currentCups + cups).coerceAtMost(currentData.targetCups)

            _hydrationData.value = currentData.copy(
                currentCups = newCups,
                sessions = updatedSessions
            )

            updateHourlyData(hour, cups)

            // Small delay to allow animation to be visible
            delay(500)
            _isAnimating.value = false
        }
    }

    /*================================== Helper Functions ================================== */

    /**
     * Updates the aggregated water intake for a specific hour.
     */
    private fun updateHourlyData(hour: Int, cups: Float) {
        // Create a modifiable copy to work with
        val currentHourly = _hourlyData.value.toMutableList()
        val existingIndex = currentHourly.indexOfFirst { it.hour == hour }

        if (existingIndex != -1) {
            // If entry for this hour exists, update it
            currentHourly[existingIndex] = currentHourly[existingIndex].copy(
                cups = currentHourly[existingIndex].cups + cups
            )
        } else {
            // Otherwise, add a new entry
            currentHourly.add(HourlyIntake(hour, cups))
        }

        _hourlyData.value = currentHourly.sortedBy { it.hour }
    }

    /**
     * Checks if the date has changed and resets daily data if needed.
     */
    private fun checkAndResetDaily() {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val currentDate = dateFormat.format(Date())

        if (_hydrationData.value.date != currentDate) {
            _hydrationData.value = createInitialData()
            _hourlyData.value = generateHourlyData()
        }
    }

    /*================================== Initial/Dummy Data Generators ================================== */

    /**
     * Creates the initial state for daily hydration data.
     */
    private fun createInitialData(): HydrationData {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val currentDate = dateFormat.format(Date())

        return HydrationData(
            date = currentDate,
            currentCups = 4.5f,
            targetCups = 8f,
            sessions = generateDummySessions()
        )
    }

    /**
     * Generates sample session data for demonstration purposes.
     */
    private fun generateDummySessions(): List<HydrationSession> {
        return listOf(
            HydrationSession(System.currentTimeMillis() - 3600000 * 3, 1f, 8),
            HydrationSession(System.currentTimeMillis() - 3600000 * 2, 1.5f, 10),
            HydrationSession(System.currentTimeMillis() - 3600000, 1f, 12),
            HydrationSession(System.currentTimeMillis() - 1800000, 1f, 13)
        )
    }

    /**
     * Creates a list of weekly challenges and their completion status based on hardcoded progress.
     */
    private fun createWeeklyChallenges(): List<WeeklyChallenge> {
        val daysCompletedThisWeek = 3
        val challengeLevels = listOf("Beginner", "Easy", "Medium", "Hard")
        val requirements = mapOf(
            "Beginner" to 2,
            "Easy" to 3,
            "Medium" to 5,
            "Hard" to 7
        )

        return challengeLevels.map { level ->
            WeeklyChallenge(
                level = level,
                completed = daysCompletedThisWeek >= (requirements[level] ?: Int.MAX_VALUE)
            )
        }
    }

    /**
     * Generates initial hourly data for the chart.
     */
    private fun generateHourlyData(): List<HourlyIntake> {
        return listOf(
            HourlyIntake(8, 1f),
            HourlyIntake(10, 1.5f),
            HourlyIntake(12, 1f),
            HourlyIntake(13, 1f),
            HourlyIntake(15, 0f),
            HourlyIntake(17, 0f)
        )
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. ViewModel: Stores and manages UI-related data, surviving configuration changes like screen rotation.
 *
 * 2. viewModelScope: A coroutine scope tied to the ViewModel's lifecycle. Automatically cancelled when the ViewModel is cleared.
 *
 * 3. MutableStateFlow: An observable state-holder. Emits updates to observers (like the UI) when its value changes.
 *
 * 4. asStateFlow(): Creates a read-only StateFlow from a MutableStateFlow to prevent UI from directly changing the state.
 *
 * 5. init { ... }: An initializer block. Code inside runs once when an instance of the class is created.
 *
 * 6. launch: A coroutine builder that starts a new background task without blocking the main thread.
 *
 * 7. toMutableList(): Creates a new, modifiable list from a read-only one. Necessary for adding or changing items.
 *
 * 8. indexOfFirst { ... }: Finds the index of the first item in a list that matches a condition.
 */