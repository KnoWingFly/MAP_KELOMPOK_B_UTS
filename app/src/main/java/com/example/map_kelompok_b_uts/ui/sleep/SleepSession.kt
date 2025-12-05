package com.example.map_kelompok_b_uts.ui.sleep

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map_kelompok_b_uts.R
import com.example.map_kelompok_b_uts.sensors.SensorSnapshot
import kotlinx.coroutines.delay
import org.threeten.bp.LocalDateTime
import org.threeten.bp.format.DateTimeFormatter
import org.threeten.bp.temporal.ChronoUnit
import java.util.*

@Composable
fun SleepSessionScreen(
    scheduleId: String,
    sleepStartTime: LocalDateTime,
    currentSensorData: SensorSnapshot?,
    sensorHistory: List<SensorSnapshot>,
    isCalibrating: Boolean,
    onWakeUp: (Long, Boolean) -> Unit,
    onBackPressed: () -> Unit
) {
    var currentTime by remember(sleepStartTime) { mutableStateOf(LocalDateTime.now()) }
    var showDetails by remember { mutableStateOf(false) }
    var showMinDurationDialog by remember { mutableStateOf(false) }
    var showBackDialog by remember { mutableStateOf(false) }

    androidx.activity.compose.BackHandler {
        showBackDialog = true
    }

    LaunchedEffect(sleepStartTime) {
        while (true) {
            currentTime = LocalDateTime.now()
            delay(1000L)
        }
    }

    val elapsedMinutes = remember(sleepStartTime, currentTime) {
        ChronoUnit.MINUTES.between(sleepStartTime, currentTime)
    }
    val hours = elapsedMinutes / 60
    val minutes = elapsedMinutes % 60

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1A237E),
                        Color(0xFF283593),
                        Color(0xFF3949AB)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = formatCurrentTime(currentTime),
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = formatCurrentDate(currentTime),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.7f)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = 0.15f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sleep Duration",
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bedtime,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${hours}h ${minutes}m",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CurrentSensorCard(
                    title = "Movement",
                    value = currentSensorData?.movementIntensity ?: 0f,
                    maxValue = 10f,
                    icon = Icons.Default.Vibration,
                    color = Color(0xFF2196F3),
                    modifier = Modifier.weight(1f)
                )

                CurrentSensorCard(
                    title = "Sound (Relative)",
                    value = currentSensorData?.soundLevel ?: 0f,
                    maxValue = 50f,
                    icon = Icons.Default.Mic,
                    color = Color(0xFFFF9800),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Real-time Activity",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                TextButton(
                    onClick = { showDetails = !showDetails }
                ) {
                    Text(
                        text = if (showDetails) "Hide" else "Show Details",
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (isCalibrating) {
                CalibrationLoadingBox()
            } else if (sensorHistory.isNotEmpty()) {
                RealTimeGraph(
                    sensorHistory = sensorHistory,
                    showDetails = showDetails
                )
            } else {
                CollectingSnapshotBox()
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Good night!",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "Sweet dreams await you",
                fontSize = 16.sp,
                color = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    if (elapsedMinutes < 60) {
                        showMinDurationDialog = true
                    } else {
                        onWakeUp(elapsedMinutes, true)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFB74D)
                )
            ) {
                Icon(
                    imageVector = Icons.Default.WbSunny,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = Color.White
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Tap to Wake Up",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        if (showMinDurationDialog) {
            AlertDialog(
                onDismissRequest = { showMinDurationDialog = false },
                icon = {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                title = {
                    Text("Sleep Session Too Short")
                },
                text = {
                    Text("You slept for less than 1 hour. This session will not be saved to history and results will not be shown. Do you want to end the session?")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showMinDurationDialog = false
                            onWakeUp(elapsedMinutes, false)
                        }
                    ) {
                        Text("End Session")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showMinDurationDialog = false }) {
                        Text("Continue Sleeping")
                    }
                }
            )
        }

        if (showBackDialog) {
            AlertDialog(
                onDismissRequest = { showBackDialog = false },
                icon = {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                title = {
                    Text("Cancel Sleep Session?")
                },
                text = {
                    Text("Are you sure you want to go back? Your sleep session will be cancelled and will not be stored in history.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showBackDialog = false
                            onBackPressed()
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("Cancel Session")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showBackDialog = false }) {
                        Text("Continue")
                    }
                }
            )
        }
    }
}

@Composable
private fun CalibrationLoadingBox() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.1f),
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "Calibrating ambient sound...",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 14.sp
                )
                Text(
                    text = "Please be quiet for 20 seconds",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun CollectingSnapshotBox() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.1f),
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "Collecting first snapshot...",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 14.sp
                )
                Text(
                    text = "Please wait a moment",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 12.sp
                )
            }
        }
    }
}


@Composable
private fun CurrentSensorCard(
    title: String,
    value: Float,
    maxValue: Float,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    val animatedValue by animateFloatAsState(
        targetValue = value,
        animationSpec = tween(300),
        label = "sensor_value"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.15f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(28.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = title,
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.7f)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = String.format("%.1f", animatedValue),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { (animatedValue / maxValue).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = color,
                trackColor = Color.White.copy(alpha = 0.2f)
            )
        }
    }
}

@Composable
private fun RealTimeGraph(
    sensorHistory: List<SensorSnapshot>,
    showDetails: Boolean
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.15f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (showDetails) 300.dp else 200.dp)
            ) {
                val width = size.width
                val height = size.height
                val padding = 40f

                val graphWidth = width - padding * 2
                val graphHeight = height - padding * 2

                drawLine(
                    color = Color.White.copy(alpha = 0.3f),
                    start = Offset(padding, padding),
                    end = Offset(padding, height - padding),
                    strokeWidth = 2f
                )

                drawLine(
                    color = Color.White.copy(alpha = 0.3f),
                    start = Offset(padding, height - padding),
                    end = Offset(width - padding, height - padding),
                    strokeWidth = 2f
                )

                if (sensorHistory.isNotEmpty()) {
                    val maxPoints = 30
                    val displayHistory = if (sensorHistory.size > maxPoints) {
                        sensorHistory.takeLast(maxPoints)
                    } else {
                        sensorHistory
                    }

                    val movementPoints = mutableListOf<Offset>()
                    val soundPoints = mutableListOf<Offset>()

                    displayHistory.forEachIndexed { index, snapshot ->
                        val x = padding + (index.toFloat() / (displayHistory.size - 1).coerceAtLeast(1)) * graphWidth

                        val movementY = height - padding - (snapshot.movementIntensity / 10f) * graphHeight
                        movementPoints.add(Offset(x, movementY.coerceIn(padding, height - padding)))

                        val soundY = height - padding - (snapshot.soundLevel / 50f) * graphHeight
                        soundPoints.add(Offset(x, soundY.coerceIn(padding, height - padding)))
                    }

                    val movementPath = Path().apply {
                        if (movementPoints.isNotEmpty()) {
                            moveTo(movementPoints[0].x, movementPoints[0].y)
                            for (i in 1 until movementPoints.size) {
                                lineTo(movementPoints[i].x, movementPoints[i].y)
                            }
                        }
                    }

                    val soundPath = Path().apply {
                        if (soundPoints.isNotEmpty()) {
                            moveTo(soundPoints[0].x, soundPoints[0].y)
                            for (i in 1 until soundPoints.size) {
                                lineTo(soundPoints[i].x, soundPoints[i].y)
                            }
                        }
                    }

                    drawPath(
                        path = movementPath,
                        color = Color(0xFF2196F3),
                        style = Stroke(width = 3f)
                    )

                    drawPath(
                        path = soundPath,
                        color = Color(0xFFFF9800),
                        style = Stroke(width = 3f)
                    )

                    movementPoints.forEach { point ->
                        drawCircle(
                            color = Color(0xFF2196F3),
                            radius = 4f,
                            center = point
                        )
                    }

                    soundPoints.forEach { point ->
                        drawCircle(
                            color = Color(0xFFFF9800),
                            radius = 4f,
                            center = point
                        )
                    }

                    if (showDetails) {
                        displayHistory.forEachIndexed { index, snapshot ->
                            val x = padding + (index.toFloat() / (displayHistory.size - 1).coerceAtLeast(1)) * graphWidth

                            if (snapshot.movementIntensity > 3f || snapshot.soundLevel > 15f) {
                                drawLine(
                                    color = Color.Red.copy(alpha = 0.5f),
                                    start = Offset(x, padding),
                                    end = Offset(x, height - padding),
                                    strokeWidth = 2f
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                GraphLegend("Movement", Color(0xFF2196F3))
                GraphLegend("Sound (Rel)", Color(0xFFFF9800))
                if (showDetails) {
                    GraphLegend("Alert", Color.Red)
                }
            }

            if (showDetails && sensorHistory.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))

                val latest = sensorHistory.lastOrNull()
                latest?.let {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Color.White.copy(alpha = 0.1f),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Latest Reading:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Movement: %.2f | Sound: %.1f (Rel)".format(
                                it.movementIntensity,
                                it.soundLevel
                            ),
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                        Text(
                            text = "Total Snapshots: ${sensorHistory.size}",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GraphLegend(
    label: String,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(color, RoundedCornerShape(2.dp))
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.9f)
        )
    }
}

private fun formatCurrentTime(time: LocalDateTime): String {
    return time.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.US))
}

private fun formatCurrentDate(time: LocalDateTime): String {
    return time.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.US))
}
