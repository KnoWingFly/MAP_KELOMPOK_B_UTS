package com.example.map_kelompok_b_uts.ui.main

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/*================================== ViewModel Definition ================================== */
/**
 * Manages the UI state for the main screen, specifically tracking the currently selected bottom navigation route.
 */
class MainViewModel : ViewModel() {

    /*================================== State Management ================================== */

    // Private, mutable state for the selected route. Only ViewModel can change this.
    private val _selectedRoute = MutableStateFlow("dashboard")

    // Public, read-only state exposed to the UI for observation.
    val selectedRoute: StateFlow<String> = _selectedRoute.asStateFlow()

    /*================================== Public Functions ================================== */
    /**
     * Updates the currently selected navigation route.
     */
    fun selectRoute(route: String) {
        _selectedRoute.value = route
    }
}


/*================================== More Explanation ================================== */
/*
 * 1. ViewModel: A class designed to store and manage UI-related data in a lifecycle-conscious way.
 *
 * 2. MutableStateFlow: A state-holder observable flow that allows its value to be updated.
 *
 * 3. StateFlow: A read-only version of MutableStateFlow, used to safely expose state to the UI.
 *
 * 4. asStateFlow(): Converts a MutableStateFlow into its read-only StateFlow counterpart.
 */