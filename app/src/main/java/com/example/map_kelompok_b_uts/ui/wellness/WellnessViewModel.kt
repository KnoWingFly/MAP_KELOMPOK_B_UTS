package com.example.map_kelompok_b_uts.ui.wellness

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.map_kelompok_b_uts.data.datastore.WellnessDataStore
import com.example.map_kelompok_b_uts.data.model.WellnessGoal
import com.example.map_kelompok_b_uts.data.model.WellnessIconType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/*================================== Wellness ViewModel ================================== */

/**
 * Manages UI state for the main wellness dashboard screen.
 * Fetches and updates wellness goal data from DataStore.
 */
class WellnessViewModel(application: Application) : AndroidViewModel(application) {

    // Handles data persistence using Jetpack DataStore
    private val dataStore = WellnessDataStore(application)

    // Private, mutable list of goals for internal updates
    private val _wellnessGoals = MutableStateFlow<List<WellnessGoal>>(emptyList())
    // Public, read-only version for the UI to observe
    val wellnessGoals: StateFlow<List<WellnessGoal>> = _wellnessGoals.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // Load initial data when the ViewModel is created
    init {
        loadWellnessGoals()
    }

    /**
     * Loads all wellness goals by combining multiple flows from DataStore.
     */
    private fun loadWellnessGoals() {
        viewModelScope.launch {
            _isLoading.value = true

            /*
             * This uses a nested 'combine' structure.
             * Each 'combine' block gathers all the necessary flows (current, target, lastUpdated)
             * for a single WellnessGoal.
             * We nest them to ensure all goals are created before updating the final _wellnessGoals list.
             */
            combine(
                dataStore.getCurrentValue("sleep", 0f),
                dataStore.getTargetValue("sleep", 8f),
                dataStore.getLastUpdated("sleep")
            ) { current, target, updated ->
                WellnessGoal(
                    id = "sleep",
                    title = "Sleep Quality",
                    description = "Track your sleep Quality",
                    iconType = WellnessIconType.SLEEP,
                    currentValue = current,
                    targetValue = target,
                    unit = "hours",
                    lastUpdated = updated
                )
            }.collect { sleepGoal ->

                combine(
                    dataStore.getCurrentValue("hydration", 0f),
                    dataStore.getTargetValue("hydration", 8f),
                    dataStore.getLastUpdated("hydration")
                ) { current, target, updated ->
                    WellnessGoal(
                        id = "hydration",
                        title = "Hydration Level",
                        description = "Stay hydrated throughout the day",
                        iconType = WellnessIconType.HYDRATION,
                        currentValue = current,
                        targetValue = target,
                        unit = "glasses",
                        lastUpdated = updated
                    )
                }.collect { hydrationGoal ->

                    combine(
                        dataStore.getCurrentValue("energy", 0f),
                        dataStore.getTargetValue("energy", 10000f),
                        dataStore.getLastUpdated("energy")
                    ) { current, target, updated ->
                        WellnessGoal(
                            id = "energy",
                            title = "Energy Level",
                            description = "See the steps for today",
                            iconType = WellnessIconType.ENERGY,
                            currentValue = current,
                            targetValue = target,
                            unit = "steps",
                            lastUpdated = updated
                        )
                    }.collect { energyGoal ->

                        combine(
                            dataStore.getCurrentValue("health", 0f),
                            dataStore.getTargetValue("health", 3f),
                            dataStore.getLastUpdated("health")
                        ) { current, target, updated ->
                            WellnessGoal(
                                id = "health",
                                title = "Health Reminder",
                                description = "Reminder for your health",
                                iconType = WellnessIconType.HEALTH_REMINDER,
                                currentValue = current,
                                targetValue = target,
                                unit = "tasks",
                                lastUpdated = updated
                            )
                        }.collect { healthGoal ->

                            // Once all goals are collected, update the final list
                            _wellnessGoals.value = listOf(
                                sleepGoal,
                                hydrationGoal,
                                energyGoal,
                                healthGoal
                            )
                            _isLoading.value = false
                        }
                    }
                }
            }
        }
    }

    /**
     * Saves the new current value for a specific goal to DataStore.
     *//*
    fun updateCurrentValue(goalId: String, newValue: Float) {
        viewModelScope.launch {
            dataStore.saveCurrentValue(goalId, newValue)
        }
    }

    *//**
     * Saves the new target value for a specific goal to DataStore.
     *//*
    fun updateTargetValue(goalId: String, newTarget: Float) {
        viewModelScope.launch {
            dataStore.saveTargetValue(goalId, newTarget)
        }
    }

    *//**
     * Manually triggers a reload of all wellness goal data.
     *//*
    fun refreshGoals() {
        loadWellnessGoals()
    }*/
}

/*================================== More Explanation ================================== */
/*
 * 1. AndroidViewModel: A ViewModel that includes the Application context, useful for context-dependent singletons like DataStore.
 *
 * 2. viewModelScope: A coroutine scope tied to the ViewModel's lifecycle. It automatically cancels jobs when the ViewModel is destroyed.
 *
 * 3. MutableStateFlow: An observable state-holder flow that emits the current and subsequent state updates to its collectors.
 *
 * 4. combine: A flow operator that combines multiple flows into a single flow. It emits a new value whenever any of the source flows emit.
 *
 * 5. collect: A terminal operator that starts listening for values emitted by a flow.
 */