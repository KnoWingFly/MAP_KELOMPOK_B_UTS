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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
 * Main screen with ViewModel - handles state management
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FaceDetectionScreen(
    viewModel: FaceDetectionViewModel = viewModel(),
    onCameraStateChange: (isCameraActive: Boolean) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(uiState.currentState) {
        val isCameraActive = uiState.currentState is DetectionState.CameraOpen
        onCameraStateChange(isCameraActive)
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val copiedUri = copyImageToInternalStorage(context, it)
            viewModel.processImage(copiedUri ?: it)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.openCamera()
        }
    }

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
            val detectionItem = if (state is DetectionState.Result) state.item else null
            DetectionResultScreen(
                detectionItem = detectionItem,
                isProcessing = state is DetectionState.Processing,
                processingProgress = uiState.processingProgress,
                onClose = { viewModel.returnToIdle() }
            )
        }
        else -> {
            // Call the stateless UI content composable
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
 * Stateless UI content - can be previewed
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Face Detection") },
                actions = {
                    IconButton(onClick = onShowInfo) {
                        Icon(Icons.Default.Info, "Info")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                InstructionCard(
                    onCameraClick = onCameraClick,
                    onGalleryClick = onGalleryClick
                )
            }

            item { FeaturesCard() }

            if (uiState.history.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Detection History", style = MaterialTheme.typography.titleLarge)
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
                item { EmptyHistoryCard() }
            }
        }
    }

    if (uiState.showInfoDialog) {
        InfoDialog(onDismiss = onDismissInfo)
    }
}

/*================================== UI Components ================================== */

/**
 * Main card with "Camera" and "Gallery" action buttons.
 */
@Composable
private fun InstructionCard(onCameraClick: () -> Unit, onGalleryClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(Icons.Default.Face, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
            Text("Face Detection", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Text(
                "Capture or select a photo to detect faces using our ML model",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onCameraClick, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Camera")
                }
                OutlinedButton(onClick = onGalleryClick, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Gallery")
                }
            }
        }
    }
}

/**
 * A simple card listing the features of the detection model.
 */
@Composable
private fun FeaturesCard() {
    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("What We Detect", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            FeatureItem(Icons.Default.CheckCircle, "Face presence and positioning")
            FeatureItem(Icons.Default.CheckCircle, "Facial landmarks detection")
            FeatureItem(Icons.Default.CheckCircle, "Confidence score analysis")
            FeatureItem(Icons.Default.CheckCircle, "Image quality assessment")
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
 * Displays a single item from the detection history.
 */
@Composable
private fun HistoryCard(item: DetectionHistoryItem, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = item.imageUri,
                contentDescription = "Detection thumbnail",
                modifier = Modifier.size(80.dp).clip(RoundedCornerShape(8.dp)),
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
 * A placeholder card shown when the detection history is empty.
 */
@Composable
private fun EmptyHistoryCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(Icons.Default.HistoryToggleOff, null, modifier = Modifier.size(48.dp))
            Text("No detection history yet", style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            Text(
                "Capture or select a photo to get started",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * An AlertDialog that provides information about the feature and a privacy notice.
 */
@Composable
private fun InfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Info, null) },
        title = { Text("About Face Detection") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("How it works:", style = MaterialTheme.typography.titleSmall)
                Text(
                    "1. Capture a photo or select one from your gallery.\n" +
                            "2. Our ML model analyzes the image locally.\n" +
                            "3. You'll get results on face presence and confidence.\n" +
                            "4. Detections are saved to your history.",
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
 * Formats a timestamp
 */
private fun formatTimestamp(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

/**
 * Copies an image from a given URI to the app's private internal storage
 */
private fun copyImageToInternalStorage(context: Context, uri: Uri): Uri? {
    return try {
        // Get an input stream to read the original image data
        val inputStream = context.contentResolver.openInputStream(uri) ?: return null

        // Create a destination directory in the app's private files area
        val storageDir = File(context.filesDir, "detection_images").apply { mkdirs() }
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val imageFile = File(storageDir, "IMG_${timeStamp}.jpg")

        // Copy the data from the input stream to the output stream (app new file)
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

@Preview(name = "Face Detection Screen Light", showBackground = true)
@Composable
private fun FaceDetectionScreenPreviewLight() {
    MAPUTSTheme (darkTheme = false) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            FaceDetectionScreenContent(
                uiState = FaceDetectionUiState(
                    currentState = DetectionState.Idle,
                    history = emptyList(),
                    showInfoDialog = false,
                    processingProgress = 0f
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
}

@Preview(name = "Face Detection with History", showBackground = true)
@Composable
private fun FaceDetectionScreenPreviewWithHistory() {
    MAPUTSTheme (darkTheme = false) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            FaceDetectionScreenContent(
                uiState = FaceDetectionUiState(
                    currentState = DetectionState.Idle,
                    history = listOf(
                        DetectionHistoryItem(
                            id = "1",
                            imageUri = Uri.EMPTY,
                            result = "Face detected",
                            confidence = 0.95f,
                            timestamp = System.currentTimeMillis()
                        ),
                        DetectionHistoryItem(
                            id = "2",
                            imageUri = Uri.EMPTY,
                            result = "No face detected",
                            confidence = 0.12f,
                            timestamp = System.currentTimeMillis() - 3600000
                        )
                    ),
                    showInfoDialog = false,
                    processingProgress = 0f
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
}

@Preview(name = "Face Detection Dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun FaceDetectionScreenPreviewDark() {
    MAPUTSTheme (darkTheme = true) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            FaceDetectionScreenContent(
                uiState = FaceDetectionUiState(
                    currentState = DetectionState.Idle,
                    history = emptyList(),
                    showInfoDialog = false,
                    processingProgress = 0f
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
}

@Preview(name = "Face Detection with History", showBackground = true)
@Composable
private fun FaceDetectionScreenPreviewWithHistoryDark() {
    MAPUTSTheme (darkTheme = true) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            FaceDetectionScreenContent(
                uiState = FaceDetectionUiState(
                    currentState = DetectionState.Idle,
                    history = listOf(
                        DetectionHistoryItem(
                            id = "1",
                            imageUri = Uri.EMPTY,
                            result = "Face detected",
                            confidence = 0.95f,
                            timestamp = System.currentTimeMillis()
                        ),
                        DetectionHistoryItem(
                            id = "2",
                            imageUri = Uri.EMPTY,
                            result = "No face detected",
                            confidence = 0.12f,
                            timestamp = System.currentTimeMillis() - 3600000
                        )
                    ),
                    showInfoDialog = false,
                    processingProgress = 0f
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
}

/*================================== More Explanation ================================== */
/*
 * 1. ViewModel: A class that stores and manages UI-related data in a lifecycle-conscious way.
 *
 * 2. collectAsState: A Jetpack Compose function to collect values from a Flow and represent them as a State.
 *
 * 3. rememberLauncherForActivityResult: A modern Jetpack Compose API to handle starting activities for a result (e.g., gallery, permissions).
 *
 * 4. LaunchedEffect: A composable for running suspend functions in response to state changes, tied to the composable's lifecycle.
 *
 * 5. Scaffold: A standard Material Design layout component providing slots for top bars, bottom bars, FABs, etc.
 *
 * 6. LazyColumn: A vertically scrolling list that only composes and lays out the currently visible items. The Compose equivalent of RecyclerView.
 *
 * 7. ContentResolver: Provides applications access to the content model, used here to open a stream from a gallery URI.
 *
 * Note: Im to tired type this comment all one by one so i use AI for help
 */