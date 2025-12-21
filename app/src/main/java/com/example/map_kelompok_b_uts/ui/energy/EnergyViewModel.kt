package com.example.map_kelompok_b_uts.ui.energy

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.map_kelompok_b_uts.data.model.EnergyHistory
import com.example.map_kelompok_b_uts.data.model.EnergyMetrics
import com.example.map_kelompok_b_uts.data.repo.EnergyRepository
import com.example.map_kelompok_b_uts.data.repo.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/*================================== Energy ViewModel ==================================*/

/** Manages energy tracking state including steps, history, and notification preferences */
class EnergyViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = EnergyRepository()
    private val settingsRepository = SettingsRepository.getInstance(application)

    private val _currentMetrics = MutableStateFlow(
        EnergyMetrics(
            stepsCount = 0,
            stepsGoal = 10000,
            durationMinutes = 0,
            durationSeconds = 0,
            distanceKm = 0f,
            caloriesKcal = 0,
            timestamp = System.currentTimeMillis()
        )
    )
    val currentMetrics: StateFlow<EnergyMetrics> = _currentMetrics.asStateFlow()

    private val _energyHistory = MutableStateFlow<List<EnergyHistory>>(emptyList())
    val energyHistory: StateFlow<List<EnergyHistory>> = _energyHistory.asStateFlow()

    private val _notificationEnabled = MutableStateFlow(true)
    val notificationEnabled: StateFlow<Boolean> = _notificationEnabled.asStateFlow()

    init {
        observeCurrentMetrics()
        observeHistory()
        loadNotificationPreference()
    }

    private fun observeCurrentMetrics() {
        viewModelScope.launch {
            combine(
                repository.getCurrentMetrics(),
                settingsRepository.settings
            ) { metrics, settings ->
                metrics.copy(stepsGoal = settings.dailyStepGoal)
            }.collect { metrics ->
                _currentMetrics.value = metrics
            }
        }
    }

    private fun observeHistory() {
        viewModelScope.launch {
            repository.getEnergyHistory().collect { history ->
                _energyHistory.value = history
            }
        }
    }

    private fun loadNotificationPreference() {
        viewModelScope.launch {
            val enabled = repository.getNotificationPreference()
            _notificationEnabled.value = enabled
        }
    }

    fun updateStepsGoal(goal: Int) {
        viewModelScope.launch {
            settingsRepository.setDailyStepGoal(goal)
        }
    }

    fun toggleNotification(enabled: Boolean) {
        viewModelScope.launch {
            repository.setNotificationPreference(enabled)
            _notificationEnabled.value = enabled
        }
    }
}