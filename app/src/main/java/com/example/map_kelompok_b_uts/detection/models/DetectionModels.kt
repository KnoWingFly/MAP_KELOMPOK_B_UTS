package com.example.map_kelompok_b_uts.detection.models

import android.net.Uri
import java.util.UUID

/*================================== Data Models & States ================================== */

/**
 * Represents a single face detection record for the history list.
 */
data class DetectionHistoryItem(
    // Generate a unique ID for each history item automatically
    val id: String = UUID.randomUUID().toString(),
    val imageUri: Uri,
    val timestamp: Long = System.currentTimeMillis(),
    val result: String = "Face Detected", // Placeholder result
    val confidence: Float = 0.95f // Placeholder confidence score
)

/**
 * Defines all possible states for the detection screen UI.
 */
sealed class DetectionState {
    /** The default state, waiting for user input. */
    object Idle : DetectionState()

    /** The camera view is active. */
    object CameraOpen : DetectionState()

    /** An image is being analyzed, show a progress indicator. */
    data class Processing(val imageUri: Uri) : DetectionState()

    /** Analysis is complete, show the result. */
    data class Result(val item: DetectionHistoryItem) : DetectionState()

    /** An error occurred during processing. */
    data class Error(val message: String) : DetectionState()
}

/**
 * A single data class holding the entire UI state for the face detection screen.
 */
data class FaceDetectionUiState(
    val currentState: DetectionState = DetectionState.Idle,
    val history: List<DetectionHistoryItem> = emptyList(),
    val showInfoDialog: Boolean = false,
    val processingProgress: Float = 0f // For the loading indicator, from 0.0 to 1.0
)

/*================================== More Explanation ================================== */
/*
 * 1. data class: A concise Kotlin class for holding data, auto-generates useful methods like toString(), equals(), etc.
 *
 * 2. sealed class: A special type of class that restricts inheritance, ensuring all possible subclasses are known at compile time.
 *
 * 3. UUID (Universally Unique Identifier): A standard for generating unique random IDs.
 *
 * 4. Uri (Uniform Resource Identifier): Represents a reference to a resource, like an image file path.
 */