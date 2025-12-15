package com.example.map_kelompok_b_uts.detection.models

import android.net.Uri
import java.util.UUID

data class DetectionHistoryItem(
    val id: String = UUID.randomUUID().toString(),
    val imageUrl: String = "",
    val localUri: Uri? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val result: String = "Face Detected",
    val confidence: Float = 0.95f
)

sealed class DetectionState {
    object Idle : DetectionState()
    object CameraOpen : DetectionState()
    data class Processing(val imageUri: Uri) : DetectionState()
    data class Result(val item: DetectionHistoryItem) : DetectionState()
    data class Error(val message: String) : DetectionState()
}

data class FaceDetectionUiState(
    val currentState: DetectionState = DetectionState.Idle,
    val history: List<DetectionHistoryItem> = emptyList(),
    val showInfoDialog: Boolean = false,
    val processingProgress: Float = 0f,
    val threshold: Float = 0.5f
)