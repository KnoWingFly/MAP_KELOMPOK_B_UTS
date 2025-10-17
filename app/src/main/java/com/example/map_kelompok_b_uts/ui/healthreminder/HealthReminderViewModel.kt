package com.example.map_kelompok_b_uts.ui.healthreminder

import androidx.lifecycle.ViewModel
import com.example.map_kelompok_b_uts.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/*================================== Health Reminder ViewModel ================================== */

/**
 * Manages UI state and data for the HealthReminderScreen.
 */
class HealthReminderViewModel : ViewModel() {

    // Private mutable state flow, only changeable within the ViewModel
    private val _reminders = MutableStateFlow<List<HealthReminderItem>>(emptyList())
    // Public immutable state flow, for UI to observe safely
    val reminders: StateFlow<List<HealthReminderItem>> = _reminders

    // `init` block runs when the ViewModel is first created
    init {
        loadDummyReminders()
    }

    /**
     * Populates the reminder list with initial dummy data.
     */
    private fun loadDummyReminders() {
        _reminders.value = listOf(
            HealthReminderItem(
                id = 1,
                title = "Drink with\nOrange Juice",
                subtitle = "boost your energy 10% with\nvit-C on it",
                imageResId = R.drawable.juice
            ),
            HealthReminderItem(
                id = 2,
                title = "Jogging\nfor 20 Minutes",
                subtitle = "improve your heart and\nsugar control level.",
                imageResId = R.drawable.jogging
            ),
            HealthReminderItem(
                id = 3,
                title = "Workout\nfor 2 hours\nper day",
                subtitle = "increase your stamina\nand strengthen your body",
                imageResId = R.drawable.gym
            )
        )
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. ViewModel: A class designed to store and manage UI-related data in a lifecycle-conscious way.
 *
 * 2. MutableStateFlow: A state-holder observable flow that emits current and new state updates to its collectors.
 *
 * 3. StateFlow: A read-only version of MutableStateFlow, used to expose state to the UI.

 */