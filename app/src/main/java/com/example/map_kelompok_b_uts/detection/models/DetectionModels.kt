package com.example.map_kelompok_b_uts.detection.models

import android.net.Uri
import java.util.UUID

/*================================== Detection Data Models ==================================*/

/** A single detection result stored in history */
data class DetectionHistoryItem(
    val id: String = UUID.randomUUID().toString(),
    val imageUrl: String = "",
    val localUri: Uri? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val result: String = "Face Detected",      // Either "Depression" or "Neutral"
    val confidence: Float = 0.95f              // Confidence score from the ML API
)

/** Represents the current state of the detection feature */
sealed class DetectionState {
    object Idle : DetectionState()
    object CameraOpen : DetectionState()
    data class Processing(val imageUri: Uri) : DetectionState()
    data class Result(val item: DetectionHistoryItem) : DetectionState()
    data class Error(val message: String) : DetectionState()
}

/** UI state container for the FaceDetectionScreen */
data class FaceDetectionUiState(
    val currentState: DetectionState = DetectionState.Idle,
    val history: List<DetectionHistoryItem> = emptyList(),
    val showInfoDialog: Boolean = false,
    val processingProgress: Float = 0f,
    val threshold: Float = 0.5f
)