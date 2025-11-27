package com.example.map_kelompok_b_uts.ui.hydration

import android.annotation.SuppressLint
import android.graphics.PointF
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.map_kelompok_b_uts.data.model.HourlyIntake
import com.example.map_kelompok_b_uts.data.model.WeeklyChallenge
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.sin

@SuppressLint("DefaultLocale")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HydrationDetailScreen(
    onBackClick: () -> Unit = {},
    viewModel: HydrationViewModel = viewModel()
) {
    val hydrationData by viewModel.hydrationData.collectAsState()
    val weeklyChallenges by viewModel.weeklyChallenges.collectAsState()
    val weeklyProgress by viewModel.weeklyProgress.collectAsState()
    val hourlyData by viewModel.hourlyData.collectAsState()
    val isAnimating by viewModel.isAnimating.collectAsState()

    val turquoiseColor = Color(0xFF6DD5B0)
    val lightTurquoise = Color(0xFF90E5C9)

    val contentColorOnWave = if (isSystemInDarkTheme()) Color.White else Color(0xFF002019)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            LiquidWaveBackground(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(450.dp),
                primaryColor = turquoiseColor,
                secondaryColor = lightTurquoise,
                percentage = hydrationData.percentage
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
                            text = "Hydration Level Check",
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            color = contentColorOnWave,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 20.sp
                        )
                        Spacer(modifier = Modifier.width(48.dp))
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.White.copy(alpha = 0.2f))
                            .padding(vertical = 24.dp, horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Today",
                                fontSize = 16.sp,
                                color = contentColorOnWave.copy(alpha = 0.9f),
                                fontWeight = FontWeight.Medium
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            AnimatedPercentage(
                                percentage = hydrationData.percentage,
                                isAnimating = isAnimating,
                                textColor = contentColorOnWave
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "${String.format("%.1f", hydrationData.cupsLeft)} Cups left",
                                fontSize = 14.sp,
                                color = contentColorOnWave.copy(alpha = 0.8f)
                            )

                            Spacer(modifier = Modifier.height(32.dp))

                            CupSelector(
                                onCupSelected = { cups ->
                                    viewModel.addWater(cups)
                                },
                                turquoiseColor = turquoiseColor,
                                textColor = contentColorOnWave
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                WeeklyChallengeCard(
                    challenges = weeklyChallenges,
                    weeklyProgress = weeklyProgress,
                    primaryColor = turquoiseColor
                )

                Spacer(modifier = Modifier.height(24.dp))

                HydrationChart(
                    hourlyData = hourlyData,
                    turquoiseColor = turquoiseColor
                )

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun LiquidWaveBackground(
    modifier: Modifier = Modifier,
    primaryColor: Color,
    secondaryColor: Color,
    percentage: Int,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "wave_transition")

    val phaseShift1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ), label = "phase_shift_1"
    )
    val phaseShift2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ), label = "phase_shift_2"
    )
    val animatedPercentage by animateFloatAsState(
        targetValue = percentage / 100f,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "animated_percentage"
    )

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val width = size.width
            val height = size.height
            val waveYPosition = height * (1f - animatedPercentage)
            val amplitude = 20f
            val frequency = 0.012f

            val path1 = Path().apply {
                moveTo(0f, waveYPosition)
                for (x in 0..width.toInt()) {
                    val y = waveYPosition + amplitude * sin(x * frequency + phaseShift1)
                    lineTo(x.toFloat(), y)
                }
                lineTo(width, height)
                lineTo(0f, height)
                close()
            }
            drawPath(
                path = path1,
                brush = Brush.verticalGradient(
                    colors = listOf(secondaryColor.copy(alpha = 0.5f), primaryColor.copy(alpha = 0.6f)),
                    endY = waveYPosition
                )
            )
            val path2 = Path().apply {
                moveTo(0f, waveYPosition)
                for (x in 0..width.toInt()) {
                    val y = waveYPosition + (amplitude * 1.2f) * sin(x * (frequency * 0.8f) + phaseShift2)
                    lineTo(x.toFloat(), y)
                }
                lineTo(width, height)
                lineTo(0f, height)
                close()
            }
            drawPath(
                path = path2,
                brush = Brush.verticalGradient(
                    colors = listOf(primaryColor.copy(alpha = 0.7f), secondaryColor.copy(alpha = 0.8f)),
                    endY = waveYPosition
                )
            )
        }
        content()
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
        targetValue = if (isAnimating) 1.1f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "scale"
    )

    Text(
        text = "$animatedPercentage%",
        fontSize = 72.sp,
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
    turquoiseColor: Color,
    textColor: Color
) {
    val cupSizes = listOf(0.5f, 1f, 1.5f)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        cupSizes.forEach { size ->
            CupButton(
                cups = size,
                onClick = { onCupSelected(size) },
                turquoiseColor = turquoiseColor,
                textColor = textColor
            )
        }
    }
}

@Composable
private fun CupButton(
    cups: Float,
    onClick: () -> Unit,
    turquoiseColor: Color,
    textColor: Color
) {
    var isPressed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.9f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "scale"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        FloatingActionButton(
            onClick = {
                scope.launch {
                    isPressed = true
                    onClick()
                    delay(150)
                    isPressed = false
                }
            },
            containerColor = Color.White,
            contentColor = turquoiseColor,
            modifier = Modifier
                .size(64.dp)
                .shadow(8.dp, CircleShape)
        ) {
            Text(
                text = "+",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "${cups} Cup",
            fontSize = 12.sp,
            color = textColor.copy(alpha = 0.9f),
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun WeeklyChallengeCard(
    challenges: List<WeeklyChallenge>,
    weeklyProgress: Int,
    primaryColor: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(20.dp)
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Weekly Challenge",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(16.dp))

                val currentStepIndex = challenges.indexOfFirst { !it.completed }.let {
                    if (it == -1) challenges.size else it
                }
                challenges.forEachIndexed { index, challenge ->
                    ChallengeStep(
                        challenge = challenge,
                        isCurrent = index == currentStepIndex,
                        isCompleted = challenge.completed,
                        isLastStep = index == challenges.lastIndex
                    )
                }
            }
            WeeklyOverview(
                progress = weeklyProgress,
                primaryColor = primaryColor
            )
        }
    }
}

@Composable
private fun WeeklyOverview(progress: Int, primaryColor: Color) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress / 100f,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "weekly_progress_animation"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(start = 16.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(90.dp)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val strokeWidth = 12.dp.toPx()
                drawArc(
                    color = primaryColor.copy(alpha = 0.1f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawArc(
                    color = primaryColor,
                    startAngle = -90f,
                    sweepAngle = 360 * animatedProgress,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$progress%",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor
                )
                Text(
                    text = "UP",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryColor.copy(alpha = 0.8f)
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "From last week",
            textAlign = TextAlign.Center,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
    }
}

@Composable
private fun ChallengeStep(
    challenge: WeeklyChallenge,
    isCurrent: Boolean,
    isCompleted: Boolean,
    isLastStep: Boolean
) {
    val activeColor = Color(0xFF6DD5B0)
    val inactiveColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val icon = when {
                isCompleted -> Icons.Filled.CheckCircle
                isCurrent -> Icons.Filled.Adjust
                else -> Icons.Outlined.Circle
            }
            Icon(
                imageVector = icon,
                contentDescription = challenge.level,
                modifier = Modifier.size(24.dp),
                tint = if (isCompleted || isCurrent) activeColor else inactiveColor
            )
            if (!isLastStep) {
                Box(
                    modifier = Modifier
                        .height(24.dp)
                        .width(2.dp)
                        .background(color = if (isCompleted) activeColor else inactiveColor)
                )
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = challenge.level,
            fontSize = 14.sp,
            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
            color = if (isCompleted || isCurrent) MaterialTheme.colorScheme.onSurface
            else inactiveColor
        )
    }
}

@Composable
private fun HydrationChart(
    hourlyData: List<HourlyIntake>,
    turquoiseColor: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(20.dp)
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "Hourly Breakdown",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(24.dp))

            if (hourlyData.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No data yet today",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            } else {
                val maxCups = (hourlyData.maxOfOrNull { it.cups } ?: 0f).coerceAtLeast(1f)
                val animationProgress by animateFloatAsState(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
                    label = "chart_draw_animation"
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    if (hourlyData.size < 2) return@Canvas

                    val pointSpacing = size.width / (hourlyData.size - 1)
                    val points = hourlyData.mapIndexed { index, intake ->
                        val x = index * pointSpacing
                        val y = size.height - ((intake.cups / maxCups) * size.height * animationProgress)
                        PointF(x, y)
                    }

                    val linePath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 0 until points.size - 1) {
                            val current = points[i]
                            val next = points[i + 1]
                            val controlX1 = (current.x + next.x) / 2f
                            cubicTo(controlX1, current.y, controlX1, next.y, next.x, next.y)
                        }
                    }
                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                turquoiseColor.copy(alpha = 0.4f),
                                turquoiseColor.copy(alpha = 0.0f)
                            ),
                            endY = size.height
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = turquoiseColor,
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )
                    points.forEach { point ->
                        drawCircle(
                            color = turquoiseColor,
                            radius = 8f * animationProgress,
                            center = Offset(point.x, point.y)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 4f * animationProgress,
                            center = Offset(point.x, point.y)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val labelWeight = 1f / hourlyData.size.coerceAtLeast(1)
                    hourlyData.forEach { intake ->
                        Text(
                            text = "${intake.hour}h",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.weight(labelWeight),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}