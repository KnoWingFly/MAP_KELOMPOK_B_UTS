package com.example.map_kelompok_b_uts.detection.viewmodels

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.map_kelompok_b_uts.data.repo.DetectionRepository
import com.example.map_kelompok_b_uts.detection.models.DetectionHistoryItem
import com.example.map_kelompok_b_uts.detection.models.DetectionState
import com.example.map_kelompok_b_uts.detection.models.FaceDetectionUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/*================================== ViewModel Definition ================================== */

/**
 * Manages UI state and business logic for the Mood Checker feature.
 */
class FaceDetectionViewModel(application: Application) : AndroidViewModel(application) {

    /*================================== State & Repository ================================== */

    // Handles saving & loading detection history from DataStore.
    private val repository = DetectionRepository(application.applicationContext)

    // Private, mutable state that can only be changed within the ViewModel.
    private val _uiState = MutableStateFlow(FaceDetectionUiState())

    // Public, read-only state for the UI to observe.
    val uiState: StateFlow<FaceDetectionUiState> = _uiState.asStateFlow()

    /*================================== Initialization ================================== */

    init {
        // Load history as soon as the ViewModel is created.
        loadHistory()
    }

    /**
     * Observes the history flow from the repository to keep the UI in sync.
     */
    private fun loadHistory() {
        viewModelScope.launch {
            // Collect emissions from the flow and update the UI state.
            repository.historyFlow.collect { historyList ->
                _uiState.update { it.copy(history = historyList) }
            }
        }
    }

    /*================================== UI Event Handlers ================================== */

    /**
     * Sets the state to show the camera.
     */
    fun openCamera() {
        _uiState.update { it.copy(currentState = DetectionState.CameraOpen) }
    }

    /**
     * Closes the camera and returns to the idle screen.
     */
    fun closeCamera() {
        _uiState.update { it.copy(currentState = DetectionState.Idle) }
    }

    /**
     * Simulates ML analysis on an image, generates a mood result, and saves it.
     */
    fun processImage(imageUri: Uri) {
        viewModelScope.launch {
            try {
                // Show the processing/loading UI.
                _uiState.update {
                    it.copy(
                        currentState = DetectionState.Processing(imageUri),
                        processingProgress = 0f
                    )
                }

                // Fake a delay to simulate real ML model processing.
                for (i in 1..10) {
                    delay(150)
                    _uiState.update { it.copy(processingProgress = i / 10f) }
                }

                // Generate fake results for demo purposes.
                val confidence = (70..98).random() / 100f
                val moodResult = simulateMoodAnalysis(confidence)

                val detectionItem = DetectionHistoryItem(
                    imageUri = imageUri,
                    confidence = confidence,
                    result = moodResult
                )

                // Save the result to persistent storage.
                repository.saveDetection(detectionItem)

                // Update UI to show the final result.
                // The history list updates automatically because of the flow in loadHistory().
                _uiState.update {
                    it.copy(
                        currentState = DetectionState.Result(detectionItem),
                        processingProgress = 1f
                    )
                }

            } catch (e: Exception) {
                // If anything goes wrong, update UI to an error state.
                _uiState.update {
                    it.copy(
                        currentState = DetectionState.Error(e.message ?: "Unknown error occurred")
                    )
                }
            }
        }
    }

    /**
     * Resets the UI back to the main screen after viewing a result.
     */
    fun returnToIdle() {
        _uiState.update {
            it.copy(
                currentState = DetectionState.Idle,
                processingProgress = 0f
            )
        }
    }

    /**
     * Shows the information dialog.
     */
    fun showInfoDialog() {
        _uiState.update { it.copy(showInfoDialog = true) }
    }

    /**
     * Hides the information dialog.
     */
    fun hideInfoDialog() {
        _uiState.update { it.copy(showInfoDialog = false) }
    }

    /*================================== History Management ================================== */

    /**
     * Deletes all items from the detection history.
     */
    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    /**
     * Deletes a specific item from the history by its ID.
     */
    fun deleteHistoryItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteDetection(itemId)
        }
    }

    /*================================== Helper Functions ================================== */

    /**
     * Fakes a mood analysis result for the demo.
     */
    private fun simulateMoodAnalysis(confidence: Float): String {
        val possibleMoods = listOf("Happy", "Neutral", "Sad", "Surprised")

        // Return "Neutral" if confidence is low.
        if (confidence < 0.75f) {
            return "Neutral"
        }

        // Otherwise, pick a random mood for the demo.
        return possibleMoods.random()
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. AndroidViewModel: A ViewModel that includes the Application context, useful for accessing system services.
 *
 * 2. viewModelScope: A coroutine scope tied to the ViewModel's lifecycle; automatically cancelled when the ViewModel is cleared.
 *
 * 3. MutableStateFlow: An observable state holder that emits updates to its collectors.
 *
 * 4. asStateFlow: Exposes a mutable flow as a read-only StateFlow to prevent external modification.
 *
 * 5. update: A thread-safe extension function to atomically update the value of a MutableStateFlow.
 */