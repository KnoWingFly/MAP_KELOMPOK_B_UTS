package com.example.map_kelompok_b_uts.detection.face

import android.Manifest
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*================================== Theme Colors ==================================*/

private val PurpleAccent = Color(0xFF9575CD)
private val TealAccent = Color(0xFF4CAF93)
private val LightBlueAccent = Color(0xFF4FC3F7)
private val ErrorRed = Color(0xFFE57373)

/*================================== Face Detection Screen ==================================*/

/**
 * Main screen for depression detection feature.
 * Handles camera permission, image selection, and displays detection history.
 */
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
                imageUri = (state as DetectionState.Result).item.localUri ?: (state.item.imageUrl.takeIf { it.isNotEmpty() }?.let { android.net.Uri.parse(it) } ?: android.net.Uri.EMPTY)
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
            Box(modifier = Modifier.fillMaxSize()) {
                ErrorContent(
                    message = state.message,
                    onRetry = { viewModel.returnToIdle() }
                )
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
        else -> {
            Box(modifier = Modifier.fillMaxSize()) {
                FaceDetectionScreenContent(
                    uiState = uiState,
                    onCameraClick = { cameraPermissionLauncher?.launch(Manifest.permission.CAMERA) },
                    onGalleryClick = { galleryLauncher.launch("image/*") },
                    onClearHistory = { viewModel.clearHistory() },
                    onDeleteItem = { itemId -> viewModel.deleteHistoryItem(itemId) },
                    onViewItem = { item -> viewModel.viewHistoryItem(item) },
                    onShowInfo = { viewModel.showInfoDialog() },
                    onDismissInfo = { viewModel.hideInfoDialog() },
                    onThresholdChange = { viewModel.updateThreshold(it) }
                )
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}

@Composable
private fun ErrorContent(
    message: String,
    onRetry: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "error")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .scale(pulseScale)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                ErrorRed.copy(alpha = 0.2f),
                                Color.Transparent
                            )
                        ),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Error,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = ErrorRed
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Analysis Failed",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.Refresh, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Go Back", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun FaceDetectionScreenContent(
    uiState: FaceDetectionUiState,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onClearHistory: () -> Unit,
    onDeleteItem: (String) -> Unit,
    onViewItem: (DetectionHistoryItem) -> Unit,
    onShowInfo: () -> Unit,
    onDismissInfo: () -> Unit,
    onThresholdChange: (Float) -> Unit
) {
    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(100)
        isVisible = true
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(animationSpec = tween(500)) + slideInVertically(
                        initialOffsetY = { -50 },
                        animationSpec = tween(500, easing = EaseOutCubic)
                    )
                ) {
                    ScreenHeader(onShowInfo = onShowInfo)
                }
            }
            item {
                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(animationSpec = tween(500, delayMillis = 100)) + slideInVertically(
                        initialOffsetY = { 50 },
                        animationSpec = tween(500, delayMillis = 100, easing = EaseOutCubic)
                    )
                ) {
                    InstructionCard(
                        onCameraClick = onCameraClick,
                        onGalleryClick = onGalleryClick
                    )
                }
            }
            item {
                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(animationSpec = tween(500, delayMillis = 200)) + slideInVertically(
                        initialOffsetY = { 50 },
                        animationSpec = tween(500, delayMillis = 200, easing = EaseOutCubic)
                    )
                ) {
                    SensitivityCard(
                        threshold = uiState.threshold,
                        onThresholdChange = onThresholdChange
                    )
                }
            }
            item {
                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(animationSpec = tween(500, delayMillis = 300)) + slideInVertically(
                        initialOffsetY = { 50 },
                        animationSpec = tween(500, delayMillis = 300, easing = EaseOutCubic)
                    )
                ) {
                    FeaturesCard()
                }
            }
            if (uiState.history.isNotEmpty()) {
                item {
                    AnimatedVisibility(
                        visible = isVisible,
                        enter = fadeIn(animationSpec = tween(500, delayMillis = 400)) + slideInVertically(
                            initialOffsetY = { 50 },
                            animationSpec = tween(500, delayMillis = 400, easing = EaseOutCubic)
                        )
                    ) {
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
                                Icon(
                                    Icons.Default.DeleteSweep,
                                    null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Clear All")
                            }
                        }
                    }
                }
                itemsIndexed(uiState.history, key = { _, item -> item.id }) { index, item ->
                    AnimatedVisibility(
                        visible = isVisible,
                        enter = fadeIn(animationSpec = tween(500, delayMillis = 500 + (index * 100))) + slideInHorizontally(
                            initialOffsetX = { 100 },
                            animationSpec = tween(500, delayMillis = 500 + (index * 100), easing = EaseOutCubic)
                        )
                    ) {
                        HistoryCard(
                            item = item,
                            onClick = { onViewItem(item) },
                            onDelete = { onDeleteItem(item.id) }
                        )
                    }
                }
            } else {
                item {
                    AnimatedVisibility(
                        visible = isVisible,
                        enter = fadeIn(animationSpec = tween(500, delayMillis = 400)) + slideInVertically(
                            initialOffsetY = { 50 },
                            animationSpec = tween(500, delayMillis = 400, easing = EaseOutCubic)
                        )
                    ) {
                        EmptyHistoryCard()
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (uiState.showInfoDialog) {
        InfoDialog(onDismiss = onDismissInfo)
    }
}

@Composable
private fun ScreenHeader(onShowInfo: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "header")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                PurpleAccent,
                                PurpleAccent.copy(alpha = 0.7f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = glowAlpha),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Icon(
                    imageVector = Icons.Default.Psychology,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column {
                Text(
                    text = "AI Depression Checker",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Depression Identification",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
            }
        }
        Surface(
            onClick = onShowInfo,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    Icons.Outlined.Info,
                    "Info",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun InstructionCard(onCameraClick: () -> Unit, onGalleryClick: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "instruction")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val cameraInteractionSource = remember { MutableInteractionSource() }
    val isCameraPressed by cameraInteractionSource.collectIsPressedAsState()
    val cameraScale by animateFloatAsState(
        targetValue = if (isCameraPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "cameraScale"
    )

    val galleryInteractionSource = remember { MutableInteractionSource() }
    val isGalleryPressed by galleryInteractionSource.collectIsPressedAsState()
    val galleryScale by animateFloatAsState(
        targetValue = if (isGalleryPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "galleryScale"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            PurpleAccent.copy(alpha = 0.15f)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                        )
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(150.dp)
                    .graphicsLayer {
                        translationX = 50f
                        translationY = -50f
                    }
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                PurpleAccent.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        ),
                        CircleShape
                    )
            )
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .scale(pulseScale),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        PurpleAccent.copy(alpha = 0.2f),
                                        Color.Transparent
                                    )
                                ),
                                CircleShape
                            )
                    )
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        PurpleAccent.copy(alpha = 0.15f),
                                        PurpleAccent.copy(alpha = 0.05f)
                                    )
                                ),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.EmojiEmotions,
                            null,
                            modifier = Modifier.size(40.dp),
                            tint = PurpleAccent
                        )
                    }
                }
                Text(
                    "Depression Detection",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Get an AI-based analysis from your facial expression to detect signs of depression.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    lineHeight = 20.sp
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onCameraClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .scale(cameraScale),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        interactionSource = cameraInteractionSource
                    ) {
                        Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Camera", fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = onGalleryClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .scale(galleryScale),
                        shape = RoundedCornerShape(16.dp),
                        interactionSource = galleryInteractionSource
                    ) {
                        Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Gallery", fontWeight = FontWeight.SemiBold)
                    }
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
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                color = LightBlueAccent.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = LightBlueAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Text(
                        "Detection Sensitivity",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = LightBlueAccent.copy(alpha = 0.15f)
                ) {
                    Text(
                        "${(threshold * 100).toInt()}%",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = LightBlueAccent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            Slider(
                value = threshold,
                onValueChange = onThresholdChange,
                valueRange = 0.3f..0.7f,
                steps = 7,
                colors = SliderDefaults.colors(
                    thumbColor = LightBlueAccent,
                    activeTrackColor = LightBlueAccent,
                    inactiveTrackColor = LightBlueAccent.copy(alpha = 0.2f)
                )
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
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun FeaturesCard() {
    val features = listOf(
        Triple(Icons.Default.AutoAwesome, "Analyzes Facial Expressions", PurpleAccent),
        Triple(Icons.Default.Psychology, "Uses AI to Detect Depression Signs", TealAccent),
        Triple(Icons.Default.StackedLineChart, "Provides a Confidence Score", LightBlueAccent),
        Triple(Icons.Default.Cloud, "Processed Securely on Server", PurpleAccent)
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            color = TealAccent.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = TealAccent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Text(
                    "How It Works",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(16.dp))
            features.forEach { (icon, text, color) ->
                FeatureItem(icon = icon, text = text, color = color)
            }
        }
    }
}

@Composable
private fun FeatureItem(icon: ImageVector, text: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(
                    color = color.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                null,
                modifier = Modifier.size(20.dp),
                tint = color
            )
        }
        Spacer(Modifier.width(14.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun HistoryCard(item: DetectionHistoryItem, onClick: () -> Unit, onDelete: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "scale"
    )

    val resultColor = when (item.result.lowercase()) {
        "depression" -> ErrorRed
        "neutral" -> TealAccent
        else -> PurpleAccent
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            resultColor.copy(alpha = 0.2f)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.98f)
                        )
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(100.dp)
                    .graphicsLayer {
                        translationX = 30f
                        translationY = -30f
                    }
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                resultColor.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        ),
                        CircleShape
                    )
            )
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    if (item.localUri != null) {
                        AsyncImage(
                            model = item.localUri,
                            contentDescription = "Detection thumbnail",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ImageNotSupported,
                                    contentDescription = "No image",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "No image",
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            item.result,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = resultColor
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = resultColor.copy(alpha = 0.12f)
                        ) {
                            Text(
                                "${(item.confidence * 100).toInt()}%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = resultColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Schedule,
                            null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                        Text(
                            formatTimestamp(item.timestamp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(resultColor.copy(alpha = 0.1f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(item.confidence)
                                .background(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            resultColor.copy(alpha = 0.6f),
                                            resultColor
                                        )
                                    ),
                                    shape = RoundedCornerShape(2.dp)
                                )
                        )
                    }
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            color = ErrorRed.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                ) {
                    Icon(
                        Icons.Default.Delete,
                        "Delete",
                        tint = ErrorRed,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHistoryCard() {
    val infiniteTransition = rememberInfiniteTransition(label = "empty")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .scale(pulseScale),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    PurpleAccent.copy(alpha = 0.15f),
                                    Color.Transparent
                                )
                            ),
                            CircleShape
                        )
                )
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .background(
                            color = PurpleAccent.copy(alpha = 0.1f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.HistoryToggleOff,
                        null,
                        modifier = Modifier.size(32.dp),
                        tint = PurpleAccent.copy(alpha = 0.7f)
                    )
                }
            }
            Text(
                "No Checkup History Yet",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Use the camera or gallery to start your first depression checkup.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
private fun InfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(
                        color = PurpleAccent.copy(alpha = 0.15f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Info,
                    null,
                    tint = PurpleAccent,
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        title = {
            Text(
                "About Depression Detection",
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    "This feature uses a machine learning model to analyze facial expressions from an image. Your photos are sent securely to our server for processing and are not stored permanently.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                    lineHeight = 22.sp
                )
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = PurpleAccent.copy(alpha = 0.1f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.HealthAndSafety,
                            null,
                            tint = PurpleAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            "Disclaimer: This is not a medical diagnosis. It is an AI-based tool for informational purposes only. Please consult a healthcare professional for any mental health concerns.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = PurpleAccent,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Got it", fontWeight = FontWeight.SemiBold)
            }
        },
        shape = RoundedCornerShape(24.dp)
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