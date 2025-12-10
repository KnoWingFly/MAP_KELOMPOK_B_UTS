package com.example.map_kelompok_b_uts.detection.face

import android.Manifest
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.activity.compose.ManagedActivityResultLauncher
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
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.launch

@Composable
fun FaceDetectionScreen(
    viewModel: FaceDetectionViewModel = viewModel(),
    onCameraStateChange: (isCameraActive: Boolean) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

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

    var cameraPermissionLauncher: ManagedActivityResultLauncher<String, Boolean>? = null

    cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.openCamera()
        } else {
            scope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = "Camera permission is required. If prompt doesn't show, please enable in settings.",
                    actionLabel = "Retry"
                )
                if (result == SnackbarResult.ActionPerformed) {
                    cameraPermissionLauncher?.launch(Manifest.permission.CAMERA)
                }
            }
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
        is DetectionState.Error -> {
            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
            ) { paddingValues ->
                ErrorContent(
                    modifier = Modifier.padding(paddingValues),
                    message = state.message,
                    onRetry = { viewModel.returnToIdle() }
                )
            }
        }
        else -> {
            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
            ) { paddingValues ->
                FaceDetectionScreenContent(
                    modifier = Modifier.padding(paddingValues),
                    uiState = uiState,
                    onCameraClick = { cameraPermissionLauncher?.launch(Manifest.permission.CAMERA) },
                    onGalleryClick = { galleryLauncher.launch("image/*") },
                    onClearHistory = { viewModel.clearHistory() },
                    onDeleteItem = { itemId -> viewModel.deleteHistoryItem(itemId) },
                    onShowInfo = { viewModel.showInfoDialog() },
                    onDismissInfo = { viewModel.hideInfoDialog() },
                    onThresholdChange = { viewModel.updateThreshold(it) }
                )
            }
        }
    }
}

@Composable
private fun ErrorContent(
    modifier: Modifier = Modifier,
    message: String,
    onRetry: () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Error,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Analysis Failed",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Go Back")
            }
        }
    }
}

@Composable
private fun FaceDetectionScreenContent(
    modifier: Modifier = Modifier,
    uiState: FaceDetectionUiState,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onClearHistory: () -> Unit,
    onDeleteItem: (String) -> Unit,
    onShowInfo: () -> Unit,
    onDismissInfo: () -> Unit,
    onThresholdChange: (Float) -> Unit
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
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
            item {
                InstructionCard(
                    onCameraClick = onCameraClick,
                    onGalleryClick = onGalleryClick
                )
            }
            item {
                SensitivityCard(
                    threshold = uiState.threshold,
                    onThresholdChange = onThresholdChange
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
                items(uiState.history, key = { it.id }) { item ->
                    HistoryCard(
                        item = item,
                        onDelete = { onDeleteItem(item.id) }
                    )
                }
            } else {
                item { EmptyHistoryCard() }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (uiState.showInfoDialog) {
        InfoDialog(onDismiss = onDismissInfo)
    }
}

@Composable
private fun InstructionCard(onCameraClick: () -> Unit, onGalleryClick: () -> Unit) {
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
            Icon(Icons.Default.EmojiEmotions, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
            Text(
                "Depression Detection",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                "Get an AI-based analysis from your facial expression to detect signs of depression.",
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

@Composable
private fun SensitivityCard(
    threshold: Float,
    onThresholdChange: (Float) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Detection Sensitivity",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    "${(threshold * 100).toInt()}%",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = threshold,
                onValueChange = onThresholdChange,
                valueRange = 0.3f..0.7f,
                steps = 7
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "More Sensitive",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Text(
                    "Less Sensitive",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
            Text(
                "Lower values detect depression more easily, higher values require stronger indicators.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        }
    }
}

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
            FeatureItem(Icons.Default.Psychology, "Uses AI to Detect Depression Signs")
            FeatureItem(Icons.Default.StackedLineChart, "Provides a Confidence Score")
            FeatureItem(Icons.Default.Cloud, "Processed Securely on Server")
        }
    }
}

@Composable
private fun FeatureItem(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
        Icon(icon, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(16.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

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
                "Use the camera or gallery to start your first depression checkup.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun InfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Info, null) },
        title = { Text("About Depression Detection", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    "This feature uses a machine learning model to analyze facial expressions from an image. Your photos are sent securely to our server for processing and are not stored permanently.",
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

private fun formatTimestamp(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

private fun copyImageToInternalStorage(context: Context, uri: Uri): Uri? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return null
        val storageDir = File(context.filesDir, "detection_images").apply { mkdirs() }
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val imageFile = File(storageDir, "IMG_${timeStamp}.jpg")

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