package com.example.map_kelompok_b_uts.ui.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.map_kelompok_b_uts.data.repo.EnergyRepository
import com.example.map_kelompok_b_uts.data.repo.SleepRepository
import com.example.map_kelompok_b_uts.data.repo.UserProfileRepository
import com.example.map_kelompok_b_uts.data.repository.HydrationRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/*================================== Main ViewModel ==================================*/

/** Aggregates wellness data from all repositories for dashboard display */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val sleepRepository = SleepRepository()
    private val hydrationRepository = HydrationRepository()
    private val energyRepository = EnergyRepository()
    private val userProfileRepository = UserProfileRepository()

    private val _username = MutableStateFlow("")
    val username: StateFlow<String> = _username.asStateFlow()

    private val _email = MutableStateFlow("")
    val email: StateFlow<String> = _email.asStateFlow()

    private val _sleepHours = MutableStateFlow(0f)
    val sleepHours: StateFlow<Float> = _sleepHours.asStateFlow()

    private val _sleepTarget = MutableStateFlow(8f)
    val sleepTarget: StateFlow<Float> = _sleepTarget.asStateFlow()

    private val _sleepScore = MutableStateFlow(0)
    val sleepScore: StateFlow<Int> = _sleepScore.asStateFlow()

    private val _currentCups = MutableStateFlow(0f)
    val currentCups: StateFlow<Float> = _currentCups.asStateFlow()

    private val _targetCups = MutableStateFlow(15.5f)
    val targetCups: StateFlow<Float> = _targetCups.asStateFlow()

    private val _currentSteps = MutableStateFlow(0)
    val currentSteps: StateFlow<Int> = _currentSteps.asStateFlow()

    private val _stepsGoal = MutableStateFlow(8000)
    val stepsGoal: StateFlow<Int> = _stepsGoal.asStateFlow()

    private val _distance = MutableStateFlow(0f)
    val distance: StateFlow<Float> = _distance.asStateFlow()

    private val _calories = MutableStateFlow(0)
    val calories: StateFlow<Int> = _calories.asStateFlow()

    init {
        observeUsername()
        observeSleepData()
        observeHydrationData()
        observeEnergyData()
    }

    private fun observeUsername() {
        viewModelScope.launch {
            try {
                val currentUser = FirebaseAuth.getInstance().currentUser ?: return@launch
                _email.value = currentUser.email ?: ""

                val document = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(currentUser.uid)
                    .get()
                    .await()

                val fetchedUsername = document.getString("username") ?: ""
                _username.value = fetchedUsername
            } catch (e: Exception) {
                _username.value = ""
            }
        }
    }

    fun refreshUsername() {
        observeUsername()
    }

    private fun observeSleepData() {
        viewModelScope.launch {
            sleepRepository.getSleepQuality().collect { result ->
                result.onSuccess { quality ->
                    _sleepHours.value = quality.lastNightHours
                    _sleepScore.value = quality.score
                    _sleepTarget.value = 8f
                }
            }
        }
    }

    private fun observeHydrationData() {
        viewModelScope.launch {
            // Get target cups from settings repository (same source as HydrationViewModel)
            val settingsRepo = com.example.map_kelompok_b_uts.data.repo.SettingsRepository.getInstance(getApplication())
            settingsRepo.settings.collect { settings ->
                _targetCups.value = settings.dailyWaterGoal.toFloat()
            }
        }
        viewModelScope.launch {
            hydrationRepository.observeTodaySessions().collect { sessions ->
                val totalCups = sessions.sumOf { it.cupsAdded.toDouble() }.toFloat()
                _currentCups.value = totalCups
            }
        }
    }

    private fun observeEnergyData() {
        viewModelScope.launch {
            val goal = energyRepository.getStepsGoal()
            _stepsGoal.value = goal

            energyRepository.getCurrentMetrics().collect { metrics ->
                _currentSteps.value = metrics.stepsCount
                _distance.value = metrics.distanceKm
                _calories.value = metrics.caloriesKcal
            }
        }
    }
}