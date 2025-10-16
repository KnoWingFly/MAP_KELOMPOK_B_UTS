package com.example.map_kelompok_b_uts.detection.face

import android.Manifest
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.map_kelompok_b_uts.detection.camera.CameraScreen
import com.example.map_kelompok_b_uts.detection.result.DetectionResultScreen
import com.example.map_kelompok_b_uts.detection.models.DetectionHistoryItem
import com.example.map_kelompok_b_uts.detection.models.DetectionState
import com.example.map_kelompok_b_uts.detection.models.FaceDetectionUiState
import com.example.map_kelompok_b_uts.detection.viewmodels.FaceDetectionViewModel
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

/*================================== Face Detection Screen ================================== */

/**
 * Stateful component that manages the screen's logic and navigates between different states.
 */
@Composable
fun FaceDetectionScreen(
    viewModel: FaceDetectionViewModel = viewModel(),
    onCameraStateChange: (isCameraActive: Boolean) -> Unit = {}
) {
    // Subscribes the UI to state changes from the ViewModel.
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // Notifies the parent composable whenever the camera's active state changes.
    LaunchedEffect(uiState.currentState) {
        val isCameraActive = uiState.currentState is DetectionState.CameraOpen
        onCameraStateChange(isCameraActive)
    }

    // Modern way to handle picking an image from the gallery.
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            // Copy to internal storage for reliable, long-term access.
            val copiedUri = copyImageToInternalStorage(context, it)
            viewModel.processImage(copiedUri ?: it)
        }
    }

    // Modern way to handle the camera permission request.
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.openCamera()
        }
    }

    // This block acts as a router, displaying different content based on the current state.
    when (val state = uiState.currentState) {
        is DetectionState.CameraOpen -> {
            CameraScreen(
                onClose = { viewModel.closeCamera() },
                onPhotoCaptured = { uri ->
                    viewModel.closeCamera()
                    viewModel.processImage(uri)
                }
            )
        }
        is DetectionState.Processing, is DetectionState.Result -> {
            // Show result screen, displaying the image immediately while processing.
            val imageUri: Uri
            val detectionItem: DetectionHistoryItem?

            if (state is DetectionState.Processing) {
                imageUri = state.imageUri
                detectionItem = null
            } else {
                imageUri = (state as DetectionState.Result).item.imageUri
                detectionItem = state.item
            }

            DetectionResultScreen(
                imageUri = imageUri,
                detectionItem = detectionItem,
                isProcessing = state is DetectionState.Processing,
                processingProgress = uiState.processingProgress,
                onClose = { viewModel.returnToIdle() }
            )
        }
        else -> {
            // Default idle state, show the main screen content.
            FaceDetectionScreenContent(
                uiState = uiState,
                onCameraClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                onGalleryClick = { galleryLauncher.launch("image/*") },
                onClearHistory = { viewModel.clearHistory() },
                onDeleteItem = { itemId -> viewModel.deleteHistoryItem(itemId) },
                onShowInfo = { viewModel.showInfoDialog() },
                onDismissInfo = { viewModel.hideInfoDialog() }
            )
        }
    }
}

/**
 * The stateless UI content for the main Mood Checker screen. Easy to preview.
 */
@Composable
private fun FaceDetectionScreenContent(
    uiState: FaceDetectionUiState,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onClearHistory: () -> Unit,
    onDeleteItem: (String) -> Unit,
    onShowInfo: () -> Unit,
    onDismissInfo: () -> Unit
) {
    // Using LazyColumn for performance, especially with a long history list.
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Screen header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "AI Mood Checker",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onShowInfo) {
                    Icon(Icons.Outlined.Info, "Info")
                }
            }
        }
        // Main instruction and action card
        item {
            InstructionCard(
                onCameraClick = onCameraClick,
                onGalleryClick = onGalleryClick
            )
        }
        // "How It Works" feature list
        item { FeaturesCard() }
        // History section, only shown if history is not empty
        if (uiState.history.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Checkup History", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onClearHistory) {
                        Text("Clear All")
                    }
                }
            }
            items(uiState.history) { item ->
                HistoryCard(
                    item = item,
                    onDelete = { onDeleteItem(item.id) }
                )
            }
        } else {
            // Placeholder for when history is empty
            item { EmptyHistoryCard() }
        }
    }

    if (uiState.showInfoDialog) {
        InfoDialog(onDismiss = onDismissInfo)
    }
}

/*================================== UI Components ================================== */

/**
 * Card with Camera and Gallery buttons to start a checkup.
 */
@Composable
private fun InstructionCard(onCameraClick: () -> Unit, onGalleryClick: () -> Unit) {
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
            Icon(Icons.Default.EmojiEmotions, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
            Text("Mood & Emotion Checkup", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Text(
                "Get an AI-based mood analysis from your facial expression.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onCameraClick, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Camera")
                }
                OutlinedButton(onClick = onGalleryClick, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Gallery")
                }
            }
        }
    }
}

/**
 * A card explaining the features of the mood analysis.
 */
@Composable
private fun FeaturesCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("How It Works", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            FeatureItem(Icons.Default.AutoAwesome, "Analyzes Facial Expressions")
            FeatureItem(Icons.Default.Psychology, "Identifies Key Emotion Indicators")
            FeatureItem(Icons.Default.StackedLineChart, "Provides a Mood Confidence Score")
            FeatureItem(Icons.Default.HighQuality, "Ensures Image is Clear for Analysis")
        }
    }
}

/**
 * A single row used inside the FeaturesCard.
 */
@Composable
private fun FeatureItem(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
        Icon(icon, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * Displays a single item from the checkup history.
 */
@Composable
private fun HistoryCard(item: DetectionHistoryItem, onDelete: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = item.imageUri,
                contentDescription = "Detection thumbnail",
                modifier = Modifier.size(80.dp).clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )
            Column(Modifier.weight(1f)) {
                Text(item.result, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Confidence: ${(item.confidence * 100).toInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    formatTimestamp(item.timestamp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/**
 * A placeholder card shown when the checkup history is empty.
 */
@Composable
private fun EmptyHistoryCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(Icons.Default.HistoryToggleOff, null, modifier = Modifier.size(48.dp))
            Text("No Checkup History Yet", style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            Text(
                "Use the camera or gallery to start your first mood checkup.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * An AlertDialog with info about the feature and a privacy notice.
 */
@Composable
private fun InfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Info, null) },
        title = { Text("About Mood Checker") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("How it works:", style = MaterialTheme.typography.titleSmall)
                Text(
                    "1. Capture a photo or select one from your gallery.\n" +
                            "2. Our ML model analyzes the image locally on your device.\n" +
                            "3. You'll get results on your detected mood and a confidence score.\n" +
                            "4. Your checkups are saved to your private history.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
                Text("Privacy Notice:", style = MaterialTheme.typography.titleSmall)
                Text(
                    "All processing is done on your device. Your photos are never uploaded to any server.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Got it") }
        }
    )
}

/*================================== Helper Functions ================================== */

/**
 * Formats a timestamp into a readable date and time string.
 * @param timestamp The time in milliseconds since epoch.
 * @return A formatted string like "Oct 16, 2025 • 12:12".
 */
private fun formatTimestamp(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

/**
 * Copies an image URI to the app's private internal storage.
 * This ensures the app has persistent access, even if the original is deleted.
 * @param context The application context.
 * @param uri The URI of the image to copy.
 * @return A new URI pointing to the copied file, or null if it failed.
 */
private fun copyImageToInternalStorage(context: Context, uri: Uri): Uri? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return null

        // Create a unique file in our app's private directory
        val storageDir = File(context.filesDir, "detection_images").apply { mkdirs() }
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val imageFile = File(storageDir, "IMG_${timeStamp}.jpg")

        // Copy data from the source URI to our new file
        inputStream.use { input ->
            imageFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        Uri.fromFile(imageFile)
    } catch (e: Exception) {
        Log.e("FaceDetectionScreen", "Failed to copy image", e)
        null
    }
}

/*================================== Preview Composables ================================== */

@Preview(name = "Mood Checker Screen Light", showBackground = true)
@Composable
private fun FaceDetectionScreenPreviewLight() {
    MAPUTSTheme (darkTheme = false) {
        FaceDetectionScreenContent(
            uiState = FaceDetectionUiState(history = emptyList()),
            onCameraClick = {},
            onGalleryClick = {},
            onClearHistory = {},
            onDeleteItem = {},
            onShowInfo = {},
            onDismissInfo = {}
        )
    }
}

@Preview(name = "Mood Checker with History Light", showBackground = true)
@Composable
private fun FaceDetectionScreenPreviewWithHistory() {
    MAPUTSTheme (darkTheme = false) {
        FaceDetectionScreenContent(
            uiState = FaceDetectionUiState(
                history = listOf(
                    DetectionHistoryItem("1", Uri.EMPTY, System.currentTimeMillis(), "Happy", 0.95f),
                    DetectionHistoryItem("2", Uri.EMPTY, System.currentTimeMillis() - 3600000, "Neutral", 0.72f)
                )
            ),
            onCameraClick = {},
            onGalleryClick = {},
            onClearHistory = {},
            onDeleteItem = {},
            onShowInfo = {},
            onDismissInfo = {}
        )
    }
}

@Preview(name = "Mood Checker Screen Dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun FaceDetectionScreenPreviewDark() {
    MAPUTSTheme (darkTheme = true) {
        FaceDetectionScreenContent(
            uiState = FaceDetectionUiState(history = emptyList()),
            onCameraClick = {},
            onGalleryClick = {},
            onClearHistory = {},
            onDeleteItem = {},
            onShowInfo = {},
            onDismissInfo = {}
        )
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. ViewModel: A class that stores and manages UI-related data in a lifecycle-conscious way.
 *
 * 2. collectAsState: Collects values from a Flow and represents them as Compose State, triggering recomposition on new values.
 *
 * 3. rememberLauncherForActivityResult: A Compose API to handle starting activities for a result (e.g., gallery, permissions).
 *
 * 4. LaunchedEffect: Runs a coroutine when the composable enters the composition, tied to its lifecycle.
 *
 * 5. LazyColumn: A vertically scrolling list that only composes and lays out visible items for performance.
 *
 * 6. ContentResolver: Provides access to content models, used here to open a data stream from a gallery URI.
 */