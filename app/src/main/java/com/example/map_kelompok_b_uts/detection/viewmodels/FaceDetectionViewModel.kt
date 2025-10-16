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
 * Handles image processing simulation and history persistence.
 */
class FaceDetectionViewModel(application: Application) : AndroidViewModel(application) {

    /*================================== State & Repository ================================== */

    // Handles data operations like saving/loading detection history.
    private val repository = DetectionRepository(application.applicationContext)

    // Private mutable state, only the ViewModel can change it.
    private val _uiState = MutableStateFlow(FaceDetectionUiState())

    // Public read-only state for the UI to observe.
    val uiState: StateFlow<FaceDetectionUiState> = _uiState.asStateFlow()

    /*================================== Initialization ================================== */

    init {
        // Load history as soon as the ViewModel is created.
        loadHistory()
    }

    /**
     * Loads detection history from the repository.
     */
    private fun loadHistory() {
        // Launch a coroutine that lives as long as the ViewModel.
        viewModelScope.launch {
            // Listen for any changes in the history data and update the UI.
            repository.historyFlow.collect { historyList ->
                _uiState.update { it.copy(history = historyList) }
            }
        }
    }

    /*================================== UI Event Handlers ================================== */

    /**
     * Puts the UI in a state to show the camera.
     */
    fun openCamera() {
        _uiState.update { it.copy(currentState = DetectionState.CameraOpen) }
    }

    /**
     * Closes the camera and returns to the default screen.
     */
    fun closeCamera() {
        _uiState.update { it.copy(currentState = DetectionState.Idle) }
    }

    /**
     * Simulates ML analysis on a given image and saves the result.
     */
    fun processImage(imageUri: Uri) {
        viewModelScope.launch {
            try {
                // Set state to Processing to show loading indicators in UI.
                _uiState.update {
                    it.copy(
                        currentState = DetectionState.Processing,
                        processingProgress = 0f
                    )
                }

                /*
                 * Fake a delay to simulate a real ML model processing the image.
                 */
                for (i in 1..10) {
                    delay(150)
                    _uiState.update { it.copy(processingProgress = i / 10f) }
                }

                // Generate a random confidence score for demo purposes.
                val confidence = (85..98).random() / 100f

                val detectionItem = DetectionHistoryItem(
                    imageUri = imageUri,
                    confidence = confidence,
                    result = if (confidence > 0.9f) "Face Detected - High Confidence"
                    else "Face Detected - Medium Confidence"
                )

                // Save the result to our persistent storage.
                repository.saveDetection(detectionItem)

                // Update UI to show the final result.
                // The history list updates automatically via the flow in loadHistory().
                _uiState.update {
                    it.copy(
                        currentState = DetectionState.Result(detectionItem),
                        processingProgress = 1f
                    )
                }

            } catch (e: Exception) {
                // If anything goes wrong, show an error state.
                _uiState.update {
                    it.copy(
                        currentState = DetectionState.Error(
                            e.message ?: "Unknown error occurred"
                        )
                    )
                }
            }
        }
    }

    /**
     * Resets the UI back to its initial, idle state.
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
     * Triggers the info dialog to be shown.
     */
    fun showInfoDialog() {
        _uiState.update { it.copy(showInfoDialog = true) }
    }

    /**
     * Triggers the info dialog to be hidden.
     */
    fun hideInfoDialog() {
        _uiState.update { it.copy(showInfoDialog = false) }
    }


    /*================================== History Management ================================== */

    /**
     * Clears the entire detection history.
     */
    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    /**
     * Deletes a single item from the history.
     */
    fun deleteHistoryItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteDetection(itemId)
        }
    }
}


/*================================== More Explanation ================================== */
/*
 * 1. AndroidViewModel: ViewModel that includes the Application context.
 *
 * 2. viewModelScope: Coroutine scope tied to ViewModel lifecycle; auto-cancels when ViewModel is cleared.
 *
 * 3. MutableStateFlow: A state-holder observable flow that emits current and new state updates.
 *
 * 4. StateFlow: A read-only version of MutableStateFlow, used to expose state to the UI.
 *
 * 5. asStateFlow(): Converts a MutableStateFlow to a read-only StateFlow.
 *
 * 6. .update {}: A thread-safe way to update the value of a MutableStateFlow.
 *
 * 7. .collect {}: A terminal flow operator that collects values emitted by the flow.
 *
 * 8. Uri: Uniform Resource Identifier; a reference to a resource, like an image file path.
 */