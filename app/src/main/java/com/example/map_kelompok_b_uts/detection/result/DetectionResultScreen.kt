package com.example.map_kelompok_b_uts.detection.result

import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.map_kelompok_b_uts.detection.models.DetectionHistoryItem
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme

/*================================== Detection Result Screen ================================== */

/**
 * A stateful wrapper that displays the mood analysis result, handling both
 * the processing and final result states.
 */
@Composable
fun DetectionResultScreen(
    imageUri: Uri,
    detectionItem: DetectionHistoryItem?,
    isProcessing: Boolean,
    processingProgress: Float,
    onClose: () -> Unit
) {
    // This composable is kept simple to pass state down to the stateless content.
    DetectionResultScreenContent(
        imageUri = imageUri,
        detectionItem = detectionItem,
        isProcessing = isProcessing,
        processingProgress = processingProgress,
        onClose = onClose
    )
}

/**
 * The stateless UI content for the detection result screen.
 */
@Composable
private fun DetectionResultScreenContent(
    imageUri: Uri,
    detectionItem: DetectionHistoryItem?,
    isProcessing: Boolean,
    processingProgress: Float,
    onClose: () -> Unit
) {
    // across all screens, matching the Dashboard and FaceDetection screens.
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()), // Makes content scrollable if it overflows
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header with title and close button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // DESIGN-NOTE: Standardized typography to match section headers in the Dashboard.
                Text(
                    text = "Analysis Result",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, "Close", tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
                }
            }

            // The user's image being analyzed
            AsyncImage(
                model = imageUri,
                contentDescription = "Analyzed Image",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f) // Ensures the image is a square
                    .shadow(4.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp)),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Show either the progress indicator or the final results.
            if (isProcessing) {
                ProcessingIndicator(progress = processingProgress)
            } else if (detectionItem != null) {
                DetectionResults(
                    detectionItem = detectionItem,
                    onClose = onClose
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/*================================== UI Components ================================== */

/**
 * A card showing animated progress while the ML model is working.
 */
@Composable
private fun ProcessingIndicator(progress: Float) {
    // Animates the progress value smoothly instead of jumping.
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(500), // Smooth animation spec
        label = "ProcessingProgressAnimation"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        // DESIGN-NOTE: Explicitly using `surface` color for cards to match the dashboard.
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(modifier = Modifier.size(64.dp))
            Text("Analyzing your expression...", style = MaterialTheme.typography.titleMedium)
            Text(
                "${(animatedProgress * 100).toInt()}%",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                strokeCap = StrokeCap.Round // Makes the progress bar ends rounded
            )
        }
    }
}

/**
 * A card that displays the final mood analysis results.
 */
@Composable
private fun DetectionResults(
    detectionItem: DetectionHistoryItem,
    onClose: () -> Unit
) {
    val resultColor = getMoodColor(detectionItem.result)
    val resultIcon = getMoodIcon(detectionItem.result)
    val animatedConfidence by animateFloatAsState(
        targetValue = detectionItem.confidence,
        animationSpec = tween(durationMillis = 1000),
        label = "ConfidenceAnimation"
    )

    // Helper to get descriptive text for confidence
    fun getConfidenceText(confidence: Float): String {
        return when {
            confidence > 0.85f -> "High Confidence"
            confidence > 0.60f -> "Medium Confidence"
            else -> "Low Confidence"
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(4.dp, RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(imageVector = resultIcon, "Result Icon", modifier = Modifier.size(64.dp), tint = resultColor)
                Text(detectionItem.result, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                // DESIGN-NOTE: Adjusted typography and color for secondary text to match the dashboard style.
                Text(
                    getConfidenceText(animatedConfidence),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(8.dp))

                /*
                 * Custom progress bar built by layering Boxes.
                 */
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .clip(RoundedCornerShape(14.dp))
                            // DESIGN-NOTE: Using `surfaceVariant` for the track background, a common pattern in the dashboard.
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedConfidence)
                                .background(resultColor)
                        )
                    }
                    Text(
                        text = "${(animatedConfidence * 100).toInt()}%",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                // Static analysis details
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Analysis Details",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                    InfoRow(title = "Expression Clarity:", value = "Good")
                    InfoRow(title = "Face Orientation:", value = "Frontal")
                    InfoRow(title = "Image Quality:", value = "Sufficient")
                }
            }
        }
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
            Text("Done", style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/**
 * A simple row for displaying a key-value pair, with consistent styling.
 */
@Composable
private fun InfoRow(title: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

/*================================== Helper Functions ================================== */

/**
 * Returns a color based on the detected mood string.
 */
private fun getMoodColor(mood: String): Color {
    return when (mood.lowercase()) {
        "happy", "joyful" -> Color(0xFF4CAF93)
        "neutral" -> Color(0xFFFFC107)
        "sad", "depressed" -> Color(0xFFE57373)
        "surprised" -> Color(0xFF4FC3F7)
        else -> Color.Gray
    }
}

/**
 * Returns an icon based on the detected mood string.
 */
private fun getMoodIcon(mood: String): ImageVector {
    return when (mood.lowercase()) {
        "happy", "joyful" -> Icons.Default.SentimentVerySatisfied
        "neutral" -> Icons.Default.SentimentNeutral
        "sad", "depressed" -> Icons.Default.SentimentVeryDissatisfied
        "surprised" -> Icons.Default.Bolt
        else -> Icons.Default.CheckCircle
    }
}

/*================================== Preview Composable ================================== */

@Preview(name = "Processing State", showBackground = true)
@Composable
private fun DetectionResultProcessingPreview() {
    MAPUTSTheme {
        DetectionResultScreen(
            imageUri = Uri.EMPTY,
            detectionItem = null,
            isProcessing = true,
            processingProgress = 0.65f,
            onClose = {}
        )
    }
}

@Preview(name = "Result - Happy", showBackground = true)
@Composable
private fun DetectionResultHappyPreview() {
    MAPUTSTheme {
        DetectionResultScreen(
            imageUri = Uri.EMPTY,
            detectionItem = DetectionHistoryItem("1", Uri.EMPTY, System.currentTimeMillis(), "Happy", 0.92f),
            isProcessing = false,
            processingProgress = 1.0f,
            onClose = {}
        )
    }
}

@Preview(name = "Result - Sad", showBackground = true)
@Composable
private fun DetectionResultSadPreview() {
    MAPUTSTheme {
        DetectionResultScreen(
            imageUri = Uri.EMPTY,
            detectionItem = DetectionHistoryItem("1", Uri.EMPTY, System.currentTimeMillis(), "Sad", 0.82f),
            isProcessing = false,
            processingProgress = 1.0f,
            onClose = {}
        )
    }
}

@Preview(name = "Result - Neutral (Dark)", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DetectionResultNeutralDarkPreview() {
    MAPUTSTheme(darkTheme = true) {
        DetectionResultScreen(
            imageUri = Uri.EMPTY,
            detectionItem = DetectionHistoryItem("1", Uri.EMPTY, System.currentTimeMillis(), "Neutral", 0.75f),
            isProcessing = false,
            processingProgress = 1.0f,
            onClose = {}
        )
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. @Composable: Marks a function as a Jetpack Compose UI component.
 *
 * 2. Uri: Uniform Resource Identifier, a reference to data (like an image file path).
 *
 * 3. rememberScrollState: Creates and remembers state for a scrollable component, like its current position.
 *
 * 4. animateFloatAsState: Animates a float value when its target changes, triggering UI recomposition for each frame.
 *
 * 5. Coil / AsyncImage: A library for loading images from URLs or Uris asynchronously into the UI.
 *
 * 6. Modifier: An object that adds behavior to composables (e.g., padding, size, click listeners).
 *
 * 7. StrokeCap: Defines the shape drawn at the end of a line or stroke, like 'Round'.
 *
 * 8. @Preview: Annotation to show a preview of a composable within Android Studio without running on a device.
 */