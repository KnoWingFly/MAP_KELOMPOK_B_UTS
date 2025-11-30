package com.example.map_kelompok_b_uts.ui.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.map_kelompok_b_uts.data.repo.EnergyRepository
import com.example.map_kelompok_b_uts.data.repo.SleepRepository
import com.example.map_kelompok_b_uts.data.repository.HydrationRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * ViewModel for the main dashboard that aggregates wellness data
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val sleepRepository = SleepRepository()
    private val hydrationRepository = HydrationRepository()
    private val energyRepository = EnergyRepository()

    // Sleep data
    private val _sleepHours = MutableStateFlow(0f)
    val sleepHours: StateFlow<Float> = _sleepHours.asStateFlow()

    private val _sleepTarget = MutableStateFlow(8f)
    val sleepTarget: StateFlow<Float> = _sleepTarget.asStateFlow()

    // Hydration data
    private val _currentCups = MutableStateFlow(0f)
    val currentCups: StateFlow<Float> = _currentCups.asStateFlow()

    private val _targetCups = MutableStateFlow(15.5f)
    val targetCups: StateFlow<Float> = _targetCups.asStateFlow()

    // Energy/Steps data
    private val _currentSteps = MutableStateFlow(0)
    val currentSteps: StateFlow<Int> = _currentSteps.asStateFlow()

    private val _stepsGoal = MutableStateFlow(8000)
    val stepsGoal: StateFlow<Int> = _stepsGoal.asStateFlow()

    private val _distance = MutableStateFlow(0f)
    val distance: StateFlow<Float> = _distance.asStateFlow()

    private val _calories = MutableStateFlow(0)
    val calories: StateFlow<Int> = _calories.asStateFlow()

    init {
        observeSleepData()
        observeHydrationData()
        observeEnergyData()
    }

    private fun observeSleepData() {
        viewModelScope.launch {
            sleepRepository.getSleepQuality().collect { result ->
                result.onSuccess { quality ->
                    _sleepHours.value = quality.lastNightHours
                    // Target is typically 8 hours
                    _sleepTarget.value = 8f
                }
            }
        }
    }

    private fun observeHydrationData() {
        viewModelScope.launch {
            // Get hydration settings for target
            val settings = hydrationRepository.getOrCreateHydrationSettings()
            _targetCups.value = settings.targetCups

            // Observe today's sessions
            hydrationRepository.observeTodaySessions().collect { sessions ->
                val totalCups = sessions.sumOf { it.cupsAdded.toDouble() }.toFloat()
                _currentCups.value = totalCups
            }
        }
    }

    private fun observeEnergyData() {
        viewModelScope.launch {
            // Get steps goal
            val goal = energyRepository.getStepsGoal()
            _stepsGoal.value = goal

            // Observe current metrics (combines Firestore + Live service data)
            energyRepository.getCurrentMetrics().collect { metrics ->
                _currentSteps.value = metrics.stepsCount
                _distance.value = metrics.distanceKm
                _calories.value = metrics.caloriesKcal
            }
        }
    }
}