package com.example.map_kelompok_b_uts.ui.energy

import androidx.lifecycle.ViewModel
import com.example.map_kelompok_b_uts.data.model.EnergyHistory
import com.example.map_kelompok_b_uts.data.model.EnergyMetrics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

/*================================== Energy ViewModel ================================== */

/**
 * Manages UI state and provides dummy data for the energy tracking feature.
 * In a real app, this would connect to a repository and a real data source.
 */
class EnergyViewModel : ViewModel() {

    // Private mutable state for today's metrics
    private val _currentMetrics = MutableStateFlow(generateDummyMetrics())
    // Public read-only state exposed to the UI
    val currentMetrics: StateFlow<EnergyMetrics> = _currentMetrics.asStateFlow()

    private val _energyHistory = MutableStateFlow<List<EnergyHistory>>(emptyList())
    val energyHistory: StateFlow<List<EnergyHistory>> = _energyHistory.asStateFlow()

    // Runs when the ViewModel is first created
    init {
        generateDummyHistory()
    }

    /**
     * Generates a single set of random metrics for demonstration.
     */
    private fun generateDummyMetrics(): EnergyMetrics {
        val stepsGoal = Random.nextInt(6000, 10000)
        val stepsCount = Random.nextInt(1000, stepsGoal + 2000)
        val durationMinutes = Random.nextInt(15, 120)
        val durationSeconds = Random.nextInt(0, 60)
        val distanceKm = (stepsCount * 0.0008f) + Random.nextFloat() * 0.5f
        val caloriesKcal = (stepsCount * 0.04f).toInt() + Random.nextInt(50, 200)

        return EnergyMetrics(
            stepsCount = stepsCount,
            stepsGoal = stepsGoal,
            durationMinutes = durationMinutes,
            durationSeconds = durationSeconds,
            distanceKm = distanceKm,
            caloriesKcal = caloriesKcal
        )
    }

    /**
     * Creates a dummy list of the last 7 days of activity.
     */
    private fun generateDummyHistory() {
        val history = mutableListOf<EnergyHistory>()
        val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())

        // Loop to create data for the past week
        for (i in 0..6) {
            val date = Date(System.currentTimeMillis() - (i * 24 * 60 * 60 * 1000))
            history.add(
                EnergyHistory(
                    id = "history_$i",
                    date = dateFormat.format(date),
                    metrics = generateDummyMetrics() // Each day gets its own random metrics
                )
            )
        }

        _energyHistory.value = history
    }

    /**
     * Resets today's metrics and history with new random data.
     */
    fun resetMetrics() {
        _currentMetrics.value = generateDummyMetrics()
        generateDummyHistory()
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. ViewModel: Stores and manages UI-related data, surviving configuration changes like screen rotation.
 *
 * 2. MutableStateFlow: An observable state-holder. Emits updates to observers (like the UI) when its value changes.
 *
 * 3. asStateFlow(): Creates a read-only StateFlow from a MutableStateFlow to prevent UI from directly changing the state.
 *
 * 4. init { ... }: An initializer block. Code inside runs once when an instance of the class is created.
 */