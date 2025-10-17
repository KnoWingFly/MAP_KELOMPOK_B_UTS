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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.map_kelompok_b_uts.detection.camera.CameraScreen
import com.example.map_kelompok_b_uts.detection.models.DetectionHistoryItem
import com.example.map_kelompok_b_uts.detection.models.DetectionState
import com.example.map_kelompok_b_uts.detection.models.FaceDetectionUiState
import com.example.map_kelompok_b_uts.detection.result.DetectionResultScreen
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
 * The stateless UI content for the main Mood Checker screen.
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
    // to ensure consistency with the DashboardScreen.
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        // Using LazyColumn for performance, especially with a long history list.
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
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
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    IconButton(onClick = onShowInfo) {
                        Icon(Icons.Outlined.Info, "Info", tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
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
                        Text(
                            "Checkup History",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        TextButton(onClick = onClearHistory) {
                            Text("Clear All")
                        }
                    }
                }
                // Using a key helps Compose efficiently update the list.
                items(uiState.history, key = { it.id }) { item ->
                    HistoryCard(
                        item = item,
                        onDelete = { onDeleteItem(item.id) }
                    )
                }
            } else {
                // Placeholder for when history is empty
                item { EmptyHistoryCard() }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    // Show dialog conditionally based on state.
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
        shape = RoundedCornerShape(20.dp),
        // DESIGN-NOTE: Using `surface` color for cards to match the dashboard.
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(Icons.Default.EmojiEmotions, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
            Text(
                "Mood & Emotion Checkup",
                // DESIGN-NOTE: Using specific font sizes and weights for consistency.
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                "Get an AI-based mood analysis from your facial expression.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // DESIGN-NOTE: Buttons now use a 12.dp rounded corner shape like in the dashboard.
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
 * A card explaining the features of the mood analysis. Styled like `ActivityCard`.
 */
@Composable
private fun FeaturesCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                "How It Works",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(16.dp))
            FeatureItem(Icons.Default.AutoAwesome, "Analyzes Facial Expressions")
            FeatureItem(Icons.Default.Psychology, "Identifies Key Emotion Indicators")
            FeatureItem(Icons.Default.StackedLineChart, "Provides a Mood Confidence Score")
            FeatureItem(Icons.Default.HighQuality, "Ensures Image is Clear for Analysis")
        }
    }
}

/**
 * A single row used inside the FeaturesCard, with consistent spacing and styling.
 */
@Composable
private fun FeatureItem(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
        Icon(icon, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(16.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * Displays a single item from the checkup history, styled like the `ActivityCard`.
 */
@Composable
private fun HistoryCard(item: DetectionHistoryItem, onDelete: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = item.imageUri,
                contentDescription = "Detection thumbnail",
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.result, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    "Confidence: ${(item.confidence * 100).toInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(Icons.Default.HistoryToggleOff, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "No Checkup History Yet",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Use the camera or gallery to start your first mood checkup.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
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
        title = { Text("About Mood Checker", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    "This feature uses a machine learning model to analyze facial expressions from an image. All processing happens securely on your device—your photos are never uploaded to any server.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                )
                Text(
                    "Disclaimer: This is not a medical diagnosis. It is an AI-based tool for informational purposes only. Please consult a healthcare professional for any mental health concerns.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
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
 */
private fun formatTimestamp(timestamp: Long): String {
    // Defines date format for display
    val sdf = SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

/**
 * Copies an image URI to the app's private internal storage.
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
    MAPUTSTheme(darkTheme = false) {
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
    MAPUTSTheme(darkTheme = false) {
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
    MAPUTSTheme(darkTheme = true) {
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
 * 1. viewModel: An Architecture Component that stores UI-related data and survives config changes.
 *
 * 2. collectAsState: Collects values from a StateFlow and represents the latest value as a Compose State.
 *
 * 3. LaunchedEffect: Runs a coroutine when a key changes. Used for side-effects tied to the UI lifecycle.
 *
 * 4. rememberLauncherForActivityResult: The modern Compose way to handle activity results like permissions or file picking.
 *
 * 5. ActivityResultContracts: Pre-built contracts for common intents (e.g., RequestPermission, GetContent).
 *
 * 6. LazyColumn: A vertically scrolling list that only composes visible items, for better performance.
 */