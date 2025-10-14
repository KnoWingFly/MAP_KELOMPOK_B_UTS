package com.example.map_kelompok_b_uts.detection.result

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.map_kelompok_b_uts.detection.models.DetectionHistoryItem
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme

/*================================== Detection Result Screen ================================== */

/**
 * Main screen with state management
 */
@Composable
fun DetectionResultScreen(
    detectionItem: DetectionHistoryItem?,
    isProcessing: Boolean,
    processingProgress: Float,
    onClose: () -> Unit
) {
    DetectionResultScreenContent(
        detectionItem = detectionItem,
        isProcessing = isProcessing,
        processingProgress = processingProgress,
        onClose = onClose,
        onSaveToGallery = { /* TODO: Implement save/share logic idk see again later */ }
    )
}

/**
 * Stateless UI content - can be previewed
 */
@Composable
private fun DetectionResultScreenContent(
    detectionItem: DetectionHistoryItem?,
    isProcessing: Boolean,
    processingProgress: Float,
    onClose: () -> Unit,
    onSaveToGallery: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with a close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Detection Result",
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, "Close")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Only show the main content if we have an image to work with
            if (detectionItem != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f), // Maintain a 4:3 aspect ratio
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    AsyncImage(
                        model = detectionItem.imageUri,
                        contentDescription = "Captured Image",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Swap between the loading indicator and the final results
                if (isProcessing) {
                    ProcessingIndicator(progress = processingProgress)
                } else {
                    DetectionResults(
                        detectionItem = detectionItem,
                        onSaveToGallery = onSaveToGallery
                    )
                }
            }
        }
    }
}

/*================================== UI Components ================================== */

/**
 * A card showing animated progress indicators while the ML model is working.
 */
@Composable
private fun ProcessingIndicator(progress: Float) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.size(64.dp),
                color = ProgressIndicatorDefaults.circularColor,
                strokeWidth = 6.dp,
                trackColor = ProgressIndicatorDefaults.circularIndeterminateTrackColor,
                strokeCap = ProgressIndicatorDefaults.CircularDeterminateStrokeCap,
            )
            Text("Analyzing face...", style = MaterialTheme.typography.titleMedium)
            Text(
                "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary
            )
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = ProgressIndicatorDefaults.linearColor,
                trackColor = ProgressIndicatorDefaults.linearTrackColor,
                strokeCap = ProgressIndicatorDefaults.LinearStrokeCap,
            )
        }
    }
}

/**
 * A card that displays the final detection results and confidence score.
 */
@Composable
private fun DetectionResults(
    detectionItem: DetectionHistoryItem,
    onSaveToGallery: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Success",
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            Text(detectionItem.result, style = MaterialTheme.typography.titleLarge)

            Text(
                "Confidence: ${(detectionItem.confidence * 100).toInt()}%",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary
            )

            // A progress bar representing the confidence score
            LinearProgressIndicator(
                progress = { detectionItem.confidence },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp)),
                // Change bar color based on confidence level
                color = when {
                    detectionItem.confidence > 0.9f -> Color(0xFF4CAF50) // Green
                    detectionItem.confidence > 0.7f -> Color(0xFFFFC107) // Amber
                    else -> Color(0xFFFF9800) // Orange
                },
                trackColor = ProgressIndicatorDefaults.linearTrackColor,
                strokeCap = ProgressIndicatorDefaults.LinearStrokeCap,
            )

            // Placeholder for future, more detailed ML insights
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Detection Details", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "• Face landmarks detected: ✓\n• Face orientation: Frontal\n• Image quality: Good",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(24.dp))

    // Example action button
    Button(
        onClick = onSaveToGallery,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
    ) {
        Text("Save to Gallery")
    }
}

/*================================== Preview Composables ================================== */

@Preview(name = "Processing State Light", showBackground = true)
@Composable
private fun DetectionResultProcessingPreviewLight() {
    MAPUTSTheme (darkTheme = false) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            DetectionResultScreenContent(
                detectionItem = DetectionHistoryItem(
                    id = "1",
                    imageUri = Uri.EMPTY,
                    result = "Processing...",
                    confidence = 0.0f,
                    timestamp = System.currentTimeMillis()
                ),
                isProcessing = true,
                processingProgress = 0.65f,
                onClose = {},
                onSaveToGallery = {}
            )
        }
    }
}

@Preview(name = "Result Success High Confidence", showBackground = true)
@Composable
private fun DetectionResultSuccessPreviewLight() {
    MAPUTSTheme (darkTheme = false) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            DetectionResultScreenContent(
                detectionItem = DetectionHistoryItem(
                    id = "1",
                    imageUri = Uri.EMPTY,
                    result = "Face detected",
                    confidence = 0.95f,
                    timestamp = System.currentTimeMillis()
                ),
                isProcessing = false,
                processingProgress = 1.0f,
                onClose = {},
                onSaveToGallery = {}
            )
        }
    }
}

@Preview(name = "Result Medium Confidence", showBackground = true)
@Composable
private fun DetectionResultMediumConfidencePreview() {
    MAPUTSTheme (darkTheme = false) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            DetectionResultScreenContent(
                detectionItem = DetectionHistoryItem(
                    id = "1",
                    imageUri = Uri.EMPTY,
                    result = "Face detected",
                    confidence = 0.75f,
                    timestamp = System.currentTimeMillis()
                ),
                isProcessing = false,
                processingProgress = 1.0f,
                onClose = {},
                onSaveToGallery = {}
            )
        }
    }
}

@Preview(name = "Result Low Confidence", showBackground = true)
@Composable
private fun DetectionResultLowConfidencePreview() {
    MAPUTSTheme (darkTheme = false) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            DetectionResultScreenContent(
                detectionItem = DetectionHistoryItem(
                    id = "1",
                    imageUri = Uri.EMPTY,
                    result = "No face detected",
                    confidence = 0.23f,
                    timestamp = System.currentTimeMillis()
                ),
                isProcessing = false,
                processingProgress = 1.0f,
                onClose = {},
                onSaveToGallery = {}
            )
        }
    }
}

@Preview(name = "Processing State Dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DetectionResultProcessingPreviewDark() {
    MAPUTSTheme (darkTheme = true) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            DetectionResultScreenContent(
                detectionItem = DetectionHistoryItem(
                    id = "1",
                    imageUri = Uri.EMPTY,
                    result = "Processing...",
                    confidence = 0.0f,
                    timestamp = System.currentTimeMillis()
                ),
                isProcessing = true,
                processingProgress = 0.45f,
                onClose = {},
                onSaveToGallery = {}
            )
        }
    }
}

@Preview(name = "Result Success Dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DetectionResultSuccessPreviewDark() {
    MAPUTSTheme (darkTheme = true) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            DetectionResultScreenContent(
                detectionItem = DetectionHistoryItem(
                    id = "1",
                    imageUri = Uri.EMPTY,
                    result = "Face detected",
                    confidence = 0.92f,
                    timestamp = System.currentTimeMillis()
                ),
                isProcessing = false,
                processingProgress = 1.0f,
                onClose = {},
                onSaveToGallery = {}
            )
        }
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. @Composable: Marks a Kotlin function as a Jetpack Compose UI component.
 *
 * 2. rememberInfiniteTransition: A Compose API to create a transition that runs indefinitely.
 *
 * 3. animateFloat: Used within a transition to animate a float value between an initial and target value.
 *
 * 4. tween: A standard animation type that moves between values over a specified duration.
 *
 * 5. LinearProgressIndicator: A Material Design component that shows progress in a horizontal bar.
 *
 * 6. aspectRatio: A modifier to force a component to a specific width-to-height ratio.
 */