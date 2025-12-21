package com.example.map_kelompok_b_uts.ui.hydration

import android.annotation.SuppressLint
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.map_kelompok_b_uts.data.model.HourlyIntake
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.exp
import kotlin.math.sin

/*================================== Hydration Detail Screen ==================================*/

/** Main screen for tracking daily water intake with interactive wave animation */
@SuppressLint("DefaultLocale")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HydrationDetailScreen(
    onBackClick: () -> Unit = {},
    viewModel: HydrationViewModel = viewModel()
) {
    val hydrationData by viewModel.hydrationData.collectAsState()
    val hourlyData by viewModel.hourlyData.collectAsState()
    val isAnimating by viewModel.isAnimating.collectAsState()
    val reminderPreferences by viewModel.reminderPreferences.collectAsState()
    val nextReminderTime by viewModel.nextReminderTime.collectAsState()

    var showSettingsDialog by remember { mutableStateOf(false) }
    var showWaterGoalDialog by remember { mutableStateOf(false) }

    val hydrationBlue = Color(0xFF4FC3F7)
    val lightBlue = Color(0xFF81D4FA)
    val accentBlue = Color(0xFF29B6F6)

    val contentColorOnWave = MaterialTheme.colorScheme.onBackground

    var isVisible by remember { mutableStateOf(false) }
    var splashIntensity by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()

    val currentHour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val currentCups = hydrationData.currentCups

    LaunchedEffect(Unit) {
        delay(100)
        isVisible = true
    }

    if (showSettingsDialog) {
        HydrationReminderSettingsDialog(
            currentPreferences = reminderPreferences,
            onDismiss = { showSettingsDialog = false },
            onSave = { newPrefs ->
                viewModel.updateReminderPreferences(newPrefs)
            }
        )
    }

    val animatedSplash by animateFloatAsState(
        targetValue = splashIntensity,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "splash"
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val maxContentWidth = if (maxWidth > 600.dp) 600.dp else maxWidth
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = maxContentWidth)
                    .align(Alignment.TopCenter)
                    .verticalScroll(rememberScrollState())
            ) {
            AnimatedVisibility(
                visible = isVisible,
                enter = fadeIn(animationSpec = tween(500)) + slideInVertically(
                    initialOffsetY = { -100 },
                    animationSpec = tween(500, easing = EaseOutCubic)
                )
            ) {
                InteractiveLiquidWaveBackground(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp),
                    primaryColor = hydrationBlue,
                    secondaryColor = lightBlue,
                    percentage = hydrationData.percentage,
                    splashIntensity = animatedSplash
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onBackClick) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = contentColorOnWave
                                )
                            }
                            Text(
                                text = "Hydration Tracker",
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                color = contentColorOnWave,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp
                            )
                            IconButton(onClick = { showSettingsDialog = true }) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Settings",
                                    tint = contentColorOnWave
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        WaveContentCard(
                            percentage = hydrationData.percentage,
                            cupsLeft = hydrationData.cupsLeft,
                            isAnimating = isAnimating,
                            contentColor = contentColorOnWave,
                            accentColor = accentBlue,
                            onCupSelected = { cups ->
                                scope.launch {
                                    splashIntensity = cups * 40f
                                    viewModel.addWater(cups)
                                    delay(300)
                                    splashIntensity = 0f
                                }
                            }
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(animationSpec = tween(500, delayMillis = 100)) + slideInVertically(
                        initialOffsetY = { 50 },
                        animationSpec = tween(500, delayMillis = 100, easing = EaseOutCubic)
                    )
                ) {
                    TodayProgressCard(
                        currentCups = currentCups,
                        targetCups = hydrationData.targetCups,
                        nextReminderTime = nextReminderTime,
                        primaryColor = hydrationBlue,
                        onEditGoal = { showWaterGoalDialog = true }
                    )
                }

                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(animationSpec = tween(500, delayMillis = 200)) + slideInVertically(
                        initialOffsetY = { 50 },
                        animationSpec = tween(500, delayMillis = 200, easing = EaseOutCubic)
                    )
                ) {
                    HourlyBreakdownCard(
                        hourlyData = hourlyData,
                        currentHour = currentHour,
                        primaryColor = hydrationBlue
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
        }
    }

    if (showWaterGoalDialog) {
        WaterGoalDialog(
            currentValue = hydrationData.targetCups.toInt(),
            onConfirm = { newGoal ->
                viewModel.updateWaterGoal(newGoal)
                showWaterGoalDialog = false
            },
            onDismiss = { showWaterGoalDialog = false }
        )
    }
}

@Composable
fun InteractiveLiquidWaveBackground(
    modifier: Modifier = Modifier,
    primaryColor: Color,
    secondaryColor: Color,
    percentage: Int,
    splashIntensity: Float = 0f,
    content: @Composable BoxScope.() -> Unit
) {
    var touchPoint by remember { mutableStateOf<Offset?>(null) }
    var touchAmplitude by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()

    val animatedTouchAmplitude by animateFloatAsState(
        targetValue = touchAmplitude,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "touch_amplitude"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "wave_transition")

    val phaseShift1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ), label = "phase_shift_1"
    )

    val phaseShift2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ), label = "phase_shift_2"
    )

    val phaseShift3 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ), label = "phase_shift_3"
    )

    val animatedPercentage by animateFloatAsState(
        targetValue = percentage / 100f,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "animated_percentage"
    )

    Box(
        modifier = modifier.pointerInput(Unit) {
            detectTapGestures(
                onPress = { offset ->
                    touchPoint = offset
                    touchAmplitude = 35f
                    tryAwaitRelease()
                    scope.launch {
                        delay(100)
                        touchAmplitude = 0f
                        delay(500)
                        touchPoint = null
                    }
                }
            )
        }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val width = size.width
            val height = size.height
            val waveYPosition = height * (1f - animatedPercentage)
            val baseAmplitude = 15f + splashIntensity
            val frequency = 0.015f

            val path1 = Path().apply {
                moveTo(0f, waveYPosition)
                for (x in 0..width.toInt()) {
                    var localAmplitude = baseAmplitude
                    touchPoint?.let { tp ->
                        val distance = kotlin.math.abs(x - tp.x)
                        val influence = exp(-distance / 80f) * animatedTouchAmplitude
                        localAmplitude += influence
                    }
                    val y = waveYPosition + localAmplitude * sin(x * frequency + phaseShift1)
                    lineTo(x.toFloat(), y)
                }
                lineTo(width, height)
                lineTo(0f, height)
                close()
            }
            drawPath(
                path = path1,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        secondaryColor.copy(alpha = 0.4f),
                        primaryColor.copy(alpha = 0.5f)
                    ),
                    startY = waveYPosition,
                    endY = height
                )
            )

            val path2 = Path().apply {
                moveTo(0f, waveYPosition)
                for (x in 0..width.toInt()) {
                    var localAmplitude = baseAmplitude * 1.3f
                    touchPoint?.let { tp ->
                        val distance = kotlin.math.abs(x - tp.x)
                        val influence = exp(-distance / 100f) * animatedTouchAmplitude * 1.2f
                        localAmplitude += influence
                    }
                    val y = waveYPosition + localAmplitude * sin(x * (frequency * 0.7f) + phaseShift2)
                    lineTo(x.toFloat(), y)
                }
                lineTo(width, height)
                lineTo(0f, height)
                close()
            }
            drawPath(
                path = path2,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.6f),
                        secondaryColor.copy(alpha = 0.7f)
                    ),
                    startY = waveYPosition,
                    endY = height
                )
            )

            val path3 = Path().apply {
                moveTo(0f, waveYPosition)
                for (x in 0..width.toInt()) {
                    var localAmplitude = baseAmplitude * 0.8f
                    touchPoint?.let { tp ->
                        val distance = kotlin.math.abs(x - tp.x)
                        val influence = exp(-distance / 60f) * animatedTouchAmplitude * 0.8f
                        localAmplitude += influence
                    }
                    val y = waveYPosition + localAmplitude * sin(x * (frequency * 1.2f) + phaseShift3)
                    lineTo(x.toFloat(), y)
                }
                lineTo(width, height)
                lineTo(0f, height)
                close()
            }
            drawPath(
                path = path3,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.8f),
                        primaryColor
                    ),
                    startY = waveYPosition,
                    endY = height
                )
            )
        }
        content()
    }
}

@SuppressLint("DefaultLocale")
@Composable
private fun WaveContentCard(
    percentage: Int,
    cupsLeft: Float,
    isAnimating: Boolean,
    contentColor: Color,
    accentColor: Color,
    onCupSelected: (Float) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Color.Transparent)
            .padding(vertical = 24.dp, horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Today's Progress",
                fontSize = 15.sp,
                color = contentColor.copy(alpha = 0.8f),
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(8.dp))

            AnimatedPercentage(
                percentage = percentage,
                isAnimating = isAnimating,
                textColor = contentColor
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.WaterDrop,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${String.format("%.1f", cupsLeft)} cups to go",
                    fontSize = 14.sp,
                    color = contentColor.copy(alpha = 0.7f),
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            CupSelector(
                onCupSelected = onCupSelected,
                accentColor = accentColor,
                textColor = contentColor
            )
        }
    }
}

@Composable
private fun AnimatedPercentage(
    percentage: Int,
    isAnimating: Boolean,
    textColor: Color
) {
    val animatedPercentage by animateIntAsState(
        targetValue = percentage,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "percentage"
    )
    val scale by animateFloatAsState(
        targetValue = if (isAnimating) 1.15f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "scale"
    )

    Text(
        text = "$animatedPercentage%",
        fontSize = 64.sp,
        fontWeight = FontWeight.Bold,
        color = textColor,
        modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    )
}

@Composable
private fun CupSelector(
    onCupSelected: (Float) -> Unit,
    accentColor: Color,
    textColor: Color
) {
    val cupSizes = listOf(
        Pair(0.5f, "½"),
        Pair(1f, "1"),
        Pair(1.5f, "1½")
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        cupSizes.forEach { (size, label) ->
            CupButton(
                cups = size,
                label = label,
                onClick = { onCupSelected(size) },
                accentColor = accentColor,
                textColor = textColor
            )
        }
    }
}

@Composable
private fun CupButton(
    cups: Float,
    label: String,
    onClick: () -> Unit,
    accentColor: Color,
    textColor: Color
) {
    var isPressed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.85f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.scale(scale)
    ) {
        FloatingActionButton(
            onClick = {
                scope.launch {
                    isPressed = true
                    onClick()
                    delay(200)
                    isPressed = false
                }
            },
            containerColor = Color.White,
            contentColor = accentColor,
            modifier = Modifier
                .size(64.dp)
                .shadow(10.dp, CircleShape)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add $cups cup",
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Cup",
            fontSize = 12.sp,
            color = textColor.copy(alpha = 0.8f),
            fontWeight = FontWeight.Medium
        )
    }
}

@SuppressLint("DefaultLocale")
@Composable
private fun TodayProgressCard(
    currentCups: Float,
    targetCups: Float,
    nextReminderTime: String,
    primaryColor: Color,
    onEditGoal: () -> Unit
) {
    val progress = (currentCups / targetCups).coerceIn(0f, 1f)

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "progress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            primaryColor.copy(alpha = 0.15f)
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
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
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(primaryColor.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalDrink,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Today's Intake",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Keep it up! 💧",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(onClick = onEditGoal) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Goal",
                                tint = primaryColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF9575CD).copy(alpha = 0.15f))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = Color(0xFF9575CD),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = nextReminderTime,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF9575CD)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = String.format("%.1f", currentCups),
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor
                        )
                        Text(
                            text = "cups consumed",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = String.format("%.0f", targetCups),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        )
                        Text(
                            text = "daily goal",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(primaryColor.copy(alpha = 0.15f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedProgress)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        primaryColor.copy(alpha = pulseAlpha + 0.4f),
                                        primaryColor
                                    )
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "${(animatedProgress * 100).toInt()}% of daily goal",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = primaryColor,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@SuppressLint("DefaultLocale")
@Composable
private fun HourlyBreakdownCard(
    hourlyData: List<HourlyIntake>,
    currentHour: Int,
    primaryColor: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            primaryColor.copy(alpha = 0.15f)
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(primaryColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timeline,
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Hourly Breakdown",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Your intake throughout the day",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                if (hourlyData.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WaterDrop,
                                contentDescription = null,
                                tint = primaryColor.copy(alpha = 0.3f),
                                modifier = Modifier.size(56.dp)
                            )
                            Text(
                                text = "No intake recorded yet",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                            Text(
                                text = "Add water to see your progress",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                            )
                        }
                    }
                } else {
                    val maxCups = (hourlyData.maxOfOrNull { it.cups } ?: 0f).coerceAtLeast(1f)

                    var animationTriggered by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) {
                        delay(400)
                        animationTriggered = true
                    }

                    val animationProgress by animateFloatAsState(
                        targetValue = if (animationTriggered) 1f else 0f,
                        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
                        label = "bar_animation"
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        hourlyData.forEach { intake ->
                            val isCurrentHour = intake.hour == currentHour
                            val barProgress = (intake.cups / maxCups) * animationProgress

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.width(55.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (isCurrentHour) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(primaryColor)
                                            )
                                        }
                                        Text(
                                            text = String.format("%02d:00", intake.hour),
                                            fontSize = 13.sp,
                                            fontWeight = if (isCurrentHour) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isCurrentHour)
                                                primaryColor
                                            else
                                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isCurrentHour)
                                                primaryColor.copy(alpha = 0.12f)
                                            else
                                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                                        )
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(barProgress)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    colors = if (isCurrentHour)
                                                        listOf(primaryColor, primaryColor.copy(alpha = 0.85f))
                                                    else
                                                        listOf(primaryColor.copy(alpha = 0.6f), primaryColor.copy(alpha = 0.45f))
                                                )
                                            )
                                    )

                                    if (intake.cups > 0) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.CenterEnd
                                        ) {
                                            Text(
                                                text = String.format("%.1f", intake.cups),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (barProgress > 0.4f)
                                                    Color.White
                                                else
                                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(primaryColor.copy(alpha = 0.1f))
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Summarize,
                                    contentDescription = null,
                                    tint = primaryColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Total today",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                )
                            }
                            Text(
                                text = String.format("%.1f cups", hourlyData.sumOf { it.cups.toDouble() }),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WaterGoalDialog(
    currentValue: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var inputValue by remember { mutableStateOf(currentValue.toString()) }
    val waterBlue = Color(0xFF4FC3F7)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily Water Goal", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = inputValue,
                    onValueChange = { newValue ->
                        if (newValue.isEmpty() || newValue.toIntOrNull() != null) {
                            inputValue = newValue
                        }
                    },
                    label = { Text("Cups (250ml each)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = waterBlue.copy(alpha = 0.1f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Recommended Daily Intake",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = waterBlue
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { inputValue = "15" }
                                    .padding(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Male,
                                    contentDescription = null,
                                    tint = Color(0xFF5C6BC0),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Men: 15 cups",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { inputValue = "11" }
                                    .padding(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Female,
                                    contentDescription = null,
                                    tint = Color(0xFFE91E63),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Women: 11 cups",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    inputValue.toIntOrNull()?.let { onConfirm(it) }
                },
                enabled = inputValue.toIntOrNull() != null && inputValue.toInt() > 0,
                colors = ButtonDefaults.buttonColors(containerColor = waterBlue)
            ) {
                Text("Save", color = Color.White)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}