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
 * Manages state and logic for the wellness goals screen.
 * Connects to DataStore to fetch and update wellness data.
 */
class WellnessViewModel(application: Application) : AndroidViewModel(application) {

    // Handles reading/writing to our local DataStore
    private val dataStore = WellnessDataStore(application)

    // Internal state for wellness goals, mutable only within the ViewModel
    private val _wellnessGoals = MutableStateFlow<List<WellnessGoal>>(emptyList())
    /** Exposes the list of wellness goals to the UI. */
    val wellnessGoals: StateFlow<List<WellnessGoal>> = _wellnessGoals.asStateFlow()

    // Internal loading state
    private val _isLoading = MutableStateFlow(true)
    /** Exposes loading state to the UI. */
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        // Load initial data when ViewModel is created
        loadWellnessGoals()
    }

    /*
     * Fetches all goal data from DataStore.
     */
    private fun loadWellnessGoals() {
        viewModelScope.launch {
            _isLoading.value = true

            /*
             * Nested `combine` calls. This structure ensures we wait for all data to be fetched before updating the final UI state.
             */

            // 1. Sleep Goal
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

                // 2. Hydration Goal
                combine(
                    dataStore.getCurrentValue("hydration", 0f),
                    dataStore.getTargetValue("hydration", 8f),
                    dataStore.getLastUpdated("hydration")
                ) { current, target, updated ->
                    WellnessGoal(
                        id = "hydration",
                        title = "Hydration Level",
                        description = "Get to know your hydration more deeply",
                        iconType = WellnessIconType.HYDRATION,
                        currentValue = current,
                        targetValue = target,
                        unit = "glasses",
                        lastUpdated = updated
                    )
                }.collect { hydrationGoal ->

                    // 3. Energy (Steps) Goal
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

                        // 4. Health Reminder Goal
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

                            // Finally, update the UI state with the complete list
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

    /** Saves a new current value for a goal to DataStore. */
    fun updateCurrentValue(goalId: String, newValue: Float) {
        viewModelScope.launch {
            dataStore.saveCurrentValue(goalId, newValue)
        }
    }

    /** Saves a new target value for a goal to DataStore. */
    fun updateTargetValue(goalId: String, newTarget: Float) {
        viewModelScope.launch {
            dataStore.saveTargetValue(goalId, newTarget)
        }
    }

    /** Re-fetches all goal data, useful for pull-to-refresh. */
    fun refreshGoals() {
        loadWellnessGoals()
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. AndroidViewModel: A ViewModel that includes the Application context. Useful for singletons like databases or DataStore.
 *
 * 2. viewModelScope: A coroutine scope tied to the ViewModel's lifecycle. Automatically cancels jobs when ViewModel is cleared.
 *
 * 3. MutableStateFlow: A state-holder observable flow that emits updates to its collectors. The private, mutable version.
 *
 * 4. StateFlow: A read-only version of MutableStateFlow. Used to expose state to the UI safely.
 *
 * 5. asStateFlow(): Converts a MutableStateFlow into a read-only StateFlow.
 *
 * 6. combine: A flow operator that merges multiple flows into one. Emits a new value whenever any of the source flows emit.
 *
 * 7. launch: A coroutine builder. It starts a new coroutine without blocking the current thread.
 */