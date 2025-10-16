package com.example.map_kelompok_b_uts.detection.result

import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SentimentSatisfied
import androidx.compose.material.icons.filled.Warning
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
import coil.compose.AsyncImage
import com.example.map_kelompok_b_uts.detection.models.DetectionHistoryItem
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme

/*================================== Detection Result Screen ================================== */

/**
 * A stateful wrapper that displays the mood analysis result, handling both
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header with title and close button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Analysis Result",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, "Close")
            }
        }

        // The user's image being analyzed
        AsyncImage(
            model = imageUri,
            contentDescription = "Analyzed Image",
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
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

/*================================== UI Components ================================== */

/**
 * A card showing animated progress while the ML model is working.
 */
@Composable
private fun ProcessingIndicator(progress: Float) {
    // Animates the progress value smoothly instead of jumping.
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "ProcessingProgressAnimation")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp)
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
                color = MaterialTheme.colorScheme.primary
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
    val animatedConfidence by animateFloatAsState(targetValue = detectionItem.confidence, label = "ConfidenceAnimation")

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
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(imageVector = resultIcon, "Result Icon", modifier = Modifier.size(64.dp), tint = resultColor)
                Text(detectionItem.result, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(getConfidenceText(animatedConfidence), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(8.dp))

                // Custom progress bar to visualize the confidence score
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .clip(RoundedCornerShape(14.dp))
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
                    Text("Analysis Details", style = MaterialTheme.typography.titleSmall)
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
 * A simple row for displaying a key-value pair.
 */
@Composable
private fun InfoRow(title: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

/*================================== Helper Functions ================================== */

/**
 * Returns a color based on the detected mood string.
 */
@Composable
private fun getMoodColor(mood: String): Color {
    return when (mood.lowercase()) {
        "happy", "joyful" -> Color(0xFF4CAF50) // Green
        "neutral" -> Color(0xFFFFC107) // Amber
        "sad", "depressed" -> MaterialTheme.colorScheme.error
        "surprised" -> Color(0xFF2196F3) // Blue
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

/**
 * Returns an icon based on the detected mood string.
 */
private fun getMoodIcon(mood: String): ImageVector {
    return when (mood.lowercase()) {
        "happy", "joyful" -> Icons.Default.SentimentSatisfied
        "neutral" -> Icons.Default.CheckCircle
        "sad", "depressed" -> Icons.Default.Warning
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
 * 1. animateFloatAsState: A Compose function that animates a float value when its target changes.
 *
 * 2. StrokeCap: Defines the shape used at the ends of a stroked line, like in a progress bar.
 *
 * 3. Coil (AsyncImage): A popular image loading library for Android, simplifies loading images from URLs or URIs.
 */