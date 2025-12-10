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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.map_kelompok_b_uts.detection.models.DetectionHistoryItem

@Composable
fun DetectionResultScreen(
    imageUri: Uri,
    detectionItem: DetectionHistoryItem?,
    isProcessing: Boolean,
    processingProgress: Float,
    onClose: () -> Unit
) {
    DetectionResultScreenContent(
        imageUri = imageUri,
        detectionItem = detectionItem,
        isProcessing = isProcessing,
        processingProgress = processingProgress,
        onClose = onClose
    )
}

@Composable
private fun DetectionResultScreenContent(
    imageUri: Uri,
    detectionItem: DetectionHistoryItem?,
    isProcessing: Boolean,
    processingProgress: Float,
    onClose: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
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

@Composable
private fun ProcessingIndicator(progress: Float) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(500),
        label = "ProcessingProgressAnimation"
    )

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
                strokeCap = StrokeCap.Round
            )
        }
    }
}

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

    fun getConfidenceText(confidence: Float): String {
        return when {
            confidence > 0.85f -> "High Confidence"
            confidence > 0.60f -> "Medium Confidence"
            else -> "Low Confidence"
        }
    }

    fun getResultDescription(result: String): String {
        return when (result.lowercase()) {
            "depression" -> "Signs of depression detected in facial expression"
            "neutral" -> "No significant signs of depression detected"
            else -> "Analysis complete"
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
                Text(
                    getResultDescription(detectionItem.result),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Text(
                    getConfidenceText(animatedConfidence),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(8.dp))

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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Analysis Details",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                    InfoRow(title = "Model:", value = "Depression Detection AI")
                    InfoRow(title = "Image Processing:", value = "Grayscale Converted")
                    InfoRow(title = "Analysis Type:", value = "Facial Expression")
                }
            }
        }

        if (detectionItem.result.lowercase() == "depression") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(2.dp, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.HealthAndSafety,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Text(
                        "If you're feeling overwhelmed, please consider reaching out to a mental health professional. This tool is for informational purposes only.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        Button(onClick = onClose, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
            Text("Done", style = MaterialTheme.typography.bodyLarge)
        }
    }
}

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

private fun getMoodColor(mood: String): Color {
    return when (mood.lowercase()) {
        "depression" -> Color(0xFFE57373)
        "neutral" -> Color(0xFF4CAF93)
        else -> Color.Gray
    }
}

private fun getMoodIcon(mood: String): ImageVector {
    return when (mood.lowercase()) {
        "depression" -> Icons.Default.SentimentVeryDissatisfied
        "neutral" -> Icons.Default.SentimentSatisfied
        else -> Icons.Default.CheckCircle
    }
}