package com.example.map_kelompok_b_uts.detection.camera

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/*================================== Camera Screen UI ================================== */

/**
 * A full-screen camera implemented with CameraX and Jetpack Compose.
 * Handles live preview, photo capture, and a confirmation step.
 *
 * @param onClose Callback triggered to close the camera screen.
 * @param onPhotoCaptured Callback triggered with the URI of the confirmed photo.
 */
@Composable
fun CameraScreen(
    onClose: () -> Unit,
    onPhotoCaptured: (Uri) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // State for camera lens (back/front)
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    // The actual Android View that displays the camera feed
    val preview = remember { PreviewView(context) }
    // The CameraX use case for taking pictures
    var imageCapture: ImageCapture? by remember { mutableStateOf(null) }
    // Holds the URI of the photo after it's taken, to show the confirmation screen
    var capturedImageUri: Uri? by remember { mutableStateOf(null) }

    // Sets up and re-binds the camera whenever the lens facing changes
    LaunchedEffect(lensFacing) {
        val cameraProvider = context.getCameraProvider()
        cameraProvider.unbindAll() // Clear previous bindings

        // Configure the preview use case
        val previewUseCase = Preview.Builder().build().also {
            it.surfaceProvider = preview.surfaceProvider
        }

        // Configure the image capture use case
        val imageCaptureUseCase = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .build()
        imageCapture = imageCaptureUseCase

        val cameraSelector = CameraSelector.Builder()
            .requireLensFacing(lensFacing)
            .build()

        // Bind the use cases to the lifecycle
        try {
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                cameraSelector,
                previewUseCase,
                imageCaptureUseCase
            )
        } catch (e: Exception) {
            Log.e("CameraScreen", "Camera binding failed", e)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // This logic swaps between the live camera feed and the captured image preview
        if (capturedImageUri == null) {
            // Show live camera preview
            AndroidView(
                factory = { preview },
                modifier = Modifier.fillMaxSize()
            )
            // Show the face guide overlay
            FaceOverlay(modifier = Modifier.fillMaxSize())
        } else {
            // Show the captured image for user confirmation
            CapturedImagePreview(
                imageUri = capturedImageUri!!,
                onConfirm = {
                    onPhotoCaptured(capturedImageUri!!)
                    capturedImageUri = null // Reset state to allow another capture
                },
                onRetake = {
                    capturedImageUri = null // Discard image and return to camera
                }
            )
        }

        // Top controls are only shown during live preview
        if (capturedImageUri == null) {
                // Close button
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp),
                    colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = 0.5f))
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close Camera", tint = Color.White)
                }
                // Flip camera button
                IconButton(
                    onClick = {
                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                            CameraSelector.LENS_FACING_FRONT
                        } else {
                            CameraSelector.LENS_FACING_BACK
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                        .padding(bottom = 25.dp)
                        .padding(end = 24.dp)
                        .size(50.dp),
                    colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = 0.5f))

                ) {
                    Icon(imageVector = Icons.Default.FlipCameraAndroid, contentDescription = "Flip Camera", tint = Color.White)
                }

        }

        // Capture button is only shown during live preview
        if (capturedImageUri == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp)
                    .align(Alignment.BottomCenter),
                contentAlignment = Alignment.Center
            ) {
                // The main shutter button
                FilledTonalButton(
                    onClick = {
                        imageCapture?.let { capture ->
                            val photoFile = context.createImageFile()
                            val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

                            // Asynchronously take the picture
                            capture.takePicture(
                                outputOptions,
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                        capturedImageUri = Uri.fromFile(photoFile) // Triggers the confirmation UI
                                    }
                                    override fun onError(exc: ImageCaptureException) {
                                        Log.e("CameraScreen", "Photo capture failed: ${exc.message}", exc)
                                    }
                                }
                            )
                        }
                    },
                    modifier = Modifier.size(72.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color.White)
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Capture Photo",
                        tint = Color.Black,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }

        // Instruction text is only shown during live preview
        if (capturedImageUri == null) {
            Card(
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .align(Alignment.TopCenter)
                    .offset(y = 100.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.7f))
            ) {
                Text(
                    text = "Position your face within the oval",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

/*================================== UI Components ================================== */

/**
 * Displays the captured image with "Confirm" and "Retake" buttons.
 */
@Composable
fun CapturedImagePreview(
    imageUri: Uri,
    onConfirm: () -> Unit,
    onRetake: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        // Use Coil's AsyncImage to easily load the image from its URI
        AsyncImage(
            model = imageUri,
            contentDescription = "Captured Photo",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )

        // Bottom action buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(32.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onRetake,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f))
            ) {
                Icon(imageVector = Icons.Default.Refresh, contentDescription = "Retake Photo", tint = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("Retake", color = Color.White)
            }
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(imageVector = Icons.Default.Done, contentDescription = "Confirm Photo", tint = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("Confirm", color = Color.White)
            }
        }
    }
}

/**
 * Draws a dashed oval on the screen as a visual guide for face positioning.
 */
@Composable
fun FaceOverlay(modifier: Modifier = Modifier) {
    // Canvas allows for custom drawing in Compose
    Canvas(modifier = modifier) {
        val ovalWidth = size.width * 0.7f
        val ovalHeight = size.height * 0.5f
        val topLeftX = (size.width - ovalWidth) / 2
        val topLeftY = (size.height - ovalHeight) / 2

        // Draw the dashed oval shape
        drawOval(
            color = Color.White,
            topLeft = Offset(topLeftX, topLeftY),
            size = Size(ovalWidth, ovalHeight),
            style = Stroke(
                width = 4.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 20f), 0f)
            )
        )
    }
}

/*================================== CameraX Helpers ================================== */

/**
 * A suspend function to safely get the CameraProvider instance, avoiding callback hell.
 */
private suspend fun Context.getCameraProvider(): ProcessCameraProvider = suspendCoroutine { continuation ->
    ProcessCameraProvider.getInstance(this).also { cameraProvider ->
        cameraProvider.addListener({
            continuation.resume(cameraProvider.get())
        }, ContextCompat.getMainExecutor(this))
    }
}

/**
 * Creates a unique, temporary image file in the app's cache directory.
 */
private fun Context.createImageFile(): File {
    val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    // Use cacheDir for temporary files that don't need to persist permanently
    val storageDir = File(cacheDir, "camera_images").apply { mkdirs() }
    return File(storageDir, "DETECTION_${timeStamp}.jpg")
}

/*================================== More Explanation ================================== */
/*
 * 1. CameraX: A Jetpack library to simplify camera app development.
 *
 * 2. LaunchedEffect: A coroutine builder in Compose for running side-effects when a key changes.
 *
 * 3. suspendCoroutine: A coroutine builder to convert callback-based APIs into suspend functions.
 *
 * 4. AndroidView: A composable that allows embedding a traditional Android View (like PreviewView) into a Compose UI.
 *
 * 5. AsyncImage (Coil): A composable from the Coil library for loading images asynchronously from a URL, URI, or file.
 *
 * 6. PathEffect: Used in custom drawing to create effects like dashed or dotted lines.
 *
 * 7. use case (CameraX): Represents a single camera function, like preview (Preview) or image capture (ImageCapture).
 */