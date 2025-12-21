package com.example.map_kelompok_b_uts.detection.viewmodels

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.map_kelompok_b_uts.data.remote.DepressionApiClient
import com.example.map_kelompok_b_uts.data.repo.DetectionRepository
import com.example.map_kelompok_b_uts.detection.models.DetectionHistoryItem
import com.example.map_kelompok_b_uts.detection.models.DetectionState
import com.example.map_kelompok_b_uts.detection.models.FaceDetectionUiState
import com.example.map_kelompok_b_uts.utils.ImageProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody

/*================================== Face Detection ViewModel ==================================*/

/**
 * Manages the UI state for depression detection.
 * Handles camera control, image processing, and API communication.
 */
class FaceDetectionViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = DetectionRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(FaceDetectionUiState())

    val uiState: StateFlow<FaceDetectionUiState> = _uiState.asStateFlow()

    init {
        loadHistory()  // Load detection history from repository when ViewModel is created
    }

    private fun loadHistory() {
        viewModelScope.launch {
            repository.historyFlow.collect { historyList ->
                _uiState.update { it.copy(history = historyList) }
            }
        }
    }

    fun openCamera() {
        _uiState.update { it.copy(currentState = DetectionState.CameraOpen) }
    }

    fun closeCamera() {
        _uiState.update { it.copy(currentState = DetectionState.Idle) }
    }

    fun updateThreshold(value: Float) {
        _uiState.update { it.copy(threshold = value) }
    }

    fun processImage(imageUri: Uri) {
        viewModelScope.launch {
            try {
                _uiState.update {
                    it.copy(
                        currentState = DetectionState.Processing(imageUri),
                        processingProgress = 0f
                    )
                }

                _uiState.update { it.copy(processingProgress = 0.2f) }

                val processedFile = withContext(Dispatchers.IO) {
                    ImageProcessor.processImageForApi(getApplication(), imageUri)
                }

                if (processedFile == null) {
                    _uiState.update {
                        it.copy(currentState = DetectionState.Error("Failed to process image"))
                    }
                    return@launch
                }

                _uiState.update { it.copy(processingProgress = 0.5f) }

                val requestBody = processedFile.asRequestBody("image/jpeg".toMediaTypeOrNull())
                val multipartBody = MultipartBody.Part.createFormData("file", processedFile.name, requestBody)

                val threshold = _uiState.value.threshold

                _uiState.update { it.copy(processingProgress = 0.7f) }

                val response = withContext(Dispatchers.IO) {
                    DepressionApiClient.service.predictDepression(multipartBody, threshold)
                }

                _uiState.update { it.copy(processingProgress = 0.9f) }

                if (response.isSuccessful && response.body() != null) {
                    val apiResponse = response.body()!!

                    val resultLabel = apiResponse.prediction.replaceFirstChar { it.uppercase() }

                    val detectionItem = DetectionHistoryItem(
                        localUri = imageUri,
                        confidence = apiResponse.confidence,
                        result = resultLabel
                    )

                    repository.saveDetection(detectionItem)

                    _uiState.update {
                        it.copy(
                            currentState = DetectionState.Result(detectionItem),
                            processingProgress = 1f
                        )
                    }
                } else {
                    val errorMessage = response.errorBody()?.string() ?: "API request failed"
                    _uiState.update {
                        it.copy(currentState = DetectionState.Error(errorMessage))
                    }
                }

                withContext(Dispatchers.IO) {
                    processedFile.delete()
                }

            } catch (e: Exception) {
                val errorMessage = when {
                    e.message?.contains("Unable to resolve host") == true -> "No internet connection"
                    e.message?.contains("timeout") == true -> "Request timed out. Please try again"
                    else -> e.message ?: "Unknown error occurred"
                }
                _uiState.update {
                    it.copy(currentState = DetectionState.Error(errorMessage))
                }
            }
        }
    }

    fun returnToIdle() {
        _uiState.update {
            it.copy(
                currentState = DetectionState.Idle,
                processingProgress = 0f
            )
        }
    }

    fun showInfoDialog() {
        _uiState.update { it.copy(showInfoDialog = true) }
    }

    fun hideInfoDialog() {
        _uiState.update { it.copy(showInfoDialog = false) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun deleteHistoryItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteDetection(itemId)
        }
    }

    fun viewHistoryItem(item: DetectionHistoryItem) {
        _uiState.update {
            it.copy(currentState = DetectionState.Result(item))
        }
    }
}