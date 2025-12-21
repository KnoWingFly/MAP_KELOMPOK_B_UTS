package com.example.map_kelompok_b_uts.ui.sleep

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map_kelompok_b_uts.sensors.SensorSnapshot
import kotlinx.coroutines.delay
import org.threeten.bp.LocalDateTime
import org.threeten.bp.format.DateTimeFormatter
import org.threeten.bp.temporal.ChronoUnit
import java.util.*
import kotlin.math.sin
import kotlin.random.Random

/*================================== Sleep Session Screen ==================================*/

/** Active sleep tracking screen with real-time sensor monitoring */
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

    val nightBlue = Color(0xFF0D1B2A)
    val deepBlue = Color(0xFF1B263B)
    val accentPurple = Color(0xFF7B2CBF)
    val sleepGreen = Color(0xFF4CAF93)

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

    val infiniteTransition = rememberInfiniteTransition(label = "stars")
    val starAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "starAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        nightBlue,
                        deepBlue,
                        Color(0xFF1E3A5F)
                    )
                )
            )
    ) {
        StarryBackground(starAlpha = starAlpha)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = formatCurrentTime(currentTime),
                fontSize = 56.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 2.sp
            )
            Text(
                text = formatCurrentDate(currentTime),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.6f)
            )

            Spacer(modifier = Modifier.height(32.dp))

            DurationCard(
                hours = hours,
                minutes = minutes,
                sleepGreen = sleepGreen
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SensorCard(
                    title = "Movement",
                    value = currentSensorData?.movementIntensity ?: 0f,
                    maxValue = 10f,
                    icon = Icons.Default.Vibration,
                    color = Color(0xFF64B5F6),
                    modifier = Modifier.weight(1f)
                )

                SensorCard(
                    title = "Sound",
                    value = currentSensorData?.soundLevel ?: 0f,
                    maxValue = 50f,
                    icon = Icons.Default.Mic,
                    color = Color(0xFFFFB74D),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            ActivityGraphCard(
                sensorHistory = sensorHistory,
                isCalibrating = isCalibrating,
                showDetails = showDetails,
                onToggleDetails = { showDetails = !showDetails }
            )

            Spacer(modifier = Modifier.height(32.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "🌙",
                    fontSize = 48.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Good night!",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Sweet dreams await you",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            WakeUpButton(
                onClick = {
                    if (elapsedMinutes < 60) {
                        showMinDurationDialog = true
                    } else {
                        onWakeUp(elapsedMinutes, true)
                    }
                }
            )

            Spacer(modifier = Modifier.height(32.dp))
        }

        if (showMinDurationDialog) {
            MinDurationDialog(
                onDismiss = { showMinDurationDialog = false },
                onConfirm = {
                    showMinDurationDialog = false
                    onWakeUp(elapsedMinutes, false)
                }
            )
        }

        if (showBackDialog) {
            CancelSessionDialog(
                onDismiss = { showBackDialog = false },
                onConfirm = {
                    showBackDialog = false
                    onBackPressed()
                }
            )
        }
    }
}

@Composable
private fun StarryBackground(starAlpha: Float) {
    val stars = remember {
        List(50) {
            Triple(
                Random.nextFloat(),
                Random.nextFloat(),
                Random.nextFloat() * 3f + 1f
            )
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        stars.forEach { (x, y, size) ->
            val adjustedAlpha = (starAlpha * (0.5f + Random.nextFloat() * 0.5f)).coerceIn(0f, 1f)
            drawCircle(
                color = Color.White.copy(alpha = adjustedAlpha),
                radius = size,
                center = Offset(x * this.size.width, y * this.size.height * 0.6f)
            )
        }
    }
}

@Composable
private fun DurationCard(
    hours: Long,
    minutes: Long,
    sleepGreen: Color
) {
    val pulseAnimation = rememberInfiniteTransition(label = "pulse")
    val scale by pulseAnimation.animateFloat(
        initialValue = 1f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .shadow(16.dp, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            sleepGreen.copy(alpha = 0.2f),
                            sleepGreen.copy(alpha = 0.1f)
                        )
                    )
                )
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bedtime,
                        contentDescription = null,
                        tint = sleepGreen,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "Sleep Duration",
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = hours.toString().padStart(2, '0'),
                        fontSize = 56.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "h",
                        fontSize = 24.sp,
                        color = sleepGreen,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 10.dp, start = 4.dp, end = 12.dp)
                    )
                    Text(
                        text = minutes.toString().padStart(2, '0'),
                        fontSize = 56.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "m",
                        fontSize = 24.sp,
                        color = sleepGreen,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 10.dp, start = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SensorCard(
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

    Card(
        modifier = modifier
            .shadow(8.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            color.copy(alpha = 0.15f),
                            color.copy(alpha = 0.08f)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = title,
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.6f)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = String.format("%.1f", animatedValue),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth((animatedValue / maxValue).coerceIn(0f, 1f))
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(color, color.copy(alpha = 0.7f))
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityGraphCard(
    sensorHistory: List<SensorSnapshot>,
    isCalibrating: Boolean,
    showDetails: Boolean,
    onToggleDetails: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Real-time Activity",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                TextButton(onClick = onToggleDetails) {
                    Text(
                        text = if (showDetails) "Hide" else "Details",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when {
                isCalibrating -> CalibrationBox()
                sensorHistory.isEmpty() -> CollectingBox()
                else -> {
                    RealTimeGraph(
                        sensorHistory = sensorHistory,
                        showDetails = showDetails
                    )
                }
            }
        }
    }
}

@Composable
private fun CalibrationBox() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.05f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(
                color = Color(0xFF64B5F6),
                modifier = Modifier.size(36.dp),
                strokeWidth = 3.dp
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

@Composable
private fun CollectingBox() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.05f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(
                color = Color(0xFFFFB74D),
                modifier = Modifier.size(36.dp),
                strokeWidth = 3.dp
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

@Composable
private fun RealTimeGraph(
    sensorHistory: List<SensorSnapshot>,
    showDetails: Boolean
) {
    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (showDetails) 220.dp else 160.dp)
        ) {
            val width = size.width
            val height = size.height
            val padding = 20f

            val graphWidth = width - padding * 2
            val graphHeight = height - padding * 2

            for (i in 0..4) {
                val y = padding + (graphHeight / 4) * i
                drawLine(
                    color = Color.White.copy(alpha = 0.1f),
                    start = Offset(padding, y),
                    end = Offset(width - padding, y),
                    strokeWidth = 1f
                )
            }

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
                    color = Color(0xFF64B5F6),
                    style = Stroke(width = 3f)
                )

                drawPath(
                    path = soundPath,
                    color = Color(0xFFFFB74D),
                    style = Stroke(width = 3f)
                )

                if (movementPoints.isNotEmpty()) {
                    drawCircle(
                        color = Color(0xFF64B5F6),
                        radius = 6f,
                        center = movementPoints.last()
                    )
                }
                if (soundPoints.isNotEmpty()) {
                    drawCircle(
                        color = Color(0xFFFFB74D),
                        radius = 6f,
                        center = soundPoints.last()
                    )
                }

                if (showDetails) {
                    displayHistory.forEachIndexed { index, snapshot ->
                        val x = padding + (index.toFloat() / (displayHistory.size - 1).coerceAtLeast(1)) * graphWidth
                        if (snapshot.movementIntensity > 3f || snapshot.soundLevel > 15f) {
                            drawLine(
                                color = Color(0xFFEF5350).copy(alpha = 0.3f),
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
            LegendItem("Movement", Color(0xFF64B5F6))
            LegendItem("Sound", Color(0xFFFFB74D))
            if (showDetails) {
                LegendItem("Alert", Color(0xFFEF5350))
            }
        }

        if (showDetails && sensorHistory.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            val latest = sensorHistory.lastOrNull()
            latest?.let {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(12.dp)
                ) {
                    Column {
                        Text(
                            text = "Latest Reading",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Movement: %.2f | Sound: %.1f".format(
                                it.movementIntensity,
                                it.soundLevel
                            ),
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "Total Snapshots: ${sensorHistory.size}",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendItem(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.8f)
        )
    }
}

@Composable
private fun WakeUpButton(onClick: () -> Unit) {
    val pulseAnimation = rememberInfiniteTransition(label = "buttonPulse")
    val buttonScale by pulseAnimation.animateFloat(
        initialValue = 1f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "buttonScale"
    )

    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .scale(buttonScale)
            .shadow(12.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFFFA726),
                            Color(0xFFFFB74D)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.WbSunny,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = Color.White
                )
                Text(
                    text = "Wake Up",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun MinDurationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF64B5F6).copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = Color(0xFF64B5F6),
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        title = {
            Text(
                text = "Too Short",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = "You slept for less than 1 hour. This session won't be saved. End anyway?",
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF64B5F6)
                    )
                ) {
                    Text("End Session")
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Keep Sleeping")
                }
            }
        },
        dismissButton = null
    )
}

@Composable
private fun CancelSessionDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEF5350).copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = Color(0xFFEF5350),
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        title = {
            Text(
                text = "Cancel Session?",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = "Your sleep session will be cancelled and won't be saved.",
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFEF5350)
                    )
                ) {
                    Text("Cancel Session")
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Continue")
                }
            }
        },
        dismissButton = null
    )
}

private fun formatCurrentTime(time: LocalDateTime): String {
    return time.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.US))
}

private fun formatCurrentDate(time: LocalDateTime): String {
    return time.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.US))
}
