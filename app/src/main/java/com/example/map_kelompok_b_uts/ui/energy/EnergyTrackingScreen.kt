package com.example.map_kelompok_b_uts.ui.energy

import android.annotation.SuppressLint
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.map_kelompok_b_uts.data.model.EnergyHistory
import com.example.map_kelompok_b_uts.data.model.EnergyMetrics

/*================================== Energy Tracking Screen ================================== */

/**
 * Main screen for displaying and managing energy/activity metrics.
 * It can toggle between the live tracking view and the history view.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnergyTrackingScreen(
    onBackClick: () -> Unit,
    viewModel: EnergyViewModel = viewModel()
) {
    // Collect states from the ViewModel, UI will recompose on changes
    val metrics by viewModel.currentMetrics.collectAsState()
    val history by viewModel.energyHistory.collectAsState()

    // State to toggle between main view and history view
    var showHistory by remember { mutableStateOf(false) }

    // State for the initial screen fade-in animation
    var isVisible by remember { mutableStateOf(false) }

    // Trigger the animation once when the composable enters the composition
    LaunchedEffect(Unit) {
        isVisible = true
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(animationSpec = tween(600))
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "Energy Level",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    },
                    actions = {
                        // Button to toggle the history view
                        IconButton(onClick = { showHistory = !showHistory }) {
                            Icon(
                                imageVector = if (showHistory) Icons.Default.Close else Icons.Default.History,
                                contentDescription = "History"
                            )
                        }
                        // Button to reset today's metrics
                        IconButton(onClick = { viewModel.resetMetrics() }) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reset"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        ) { paddingValues ->
            // Conditionally display the correct view based on state
            if (showHistory) {
                HistoryView(
                    history = history,
                    modifier = Modifier.padding(paddingValues)
                )
            } else {
                MainTrackingView(
                    metrics = metrics,
                    modifier = Modifier.padding(paddingValues)
                )
            }
        }
    }
}

/*================================== Main View Components ================================== */

/**
 * Displays the main dashboard with cards for each of today's metrics.
 */
@Composable
private fun MainTrackingView(
    metrics: EnergyMetrics,
    modifier: Modifier = Modifier
) {
    // LazyColumn is used for efficient scrolling, especially with many items
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Today's Goal",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        item {
            StepsCard(
                stepsCount = metrics.stepsCount,
                stepsGoal = metrics.stepsGoal
            )
        }

        item {
            DurationCard(
                minutes = metrics.durationMinutes,
                seconds = metrics.durationSeconds
            )
        }

        item {
            DistanceCard(distance = metrics.distanceKm)
        }

        item {
            CaloriesCard(calories = metrics.caloriesKcal)
        }
    }
}

/**
 * A card displaying the user's step count and progress towards their goal.
 */
@Composable
private fun StepsCard(stepsCount: Int, stepsGoal: Int) {
    val progress = (stepsCount.toFloat() / stepsGoal.toFloat()).coerceIn(0f, 1f)

    // Animate the progress value for a smooth visual effect
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(1200, easing = FastOutSlowInEasing),
        label = "steps_progress"
    )

    MetricCard(
        icon = Icons.AutoMirrored.Filled.DirectionsRun,
        iconColor = Color(0xFF4CAF50),
        backgroundColor = Color(0xFF4CAF50).copy(alpha = 0.1f)
    ) {
        Column {
            Text(
                text = "Steps Count :",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$stepsCount",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4CAF50)
                    )
                    Text(
                        text = "/ $stepsGoal",
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
                CircularProgressIndicatorCustom(
                    progress = animatedProgress,
                    size = 70.dp,
                    strokeWidth = 8.dp,
                    color = Color(0xFF4CAF50),
                    trackColor = Color(0xFF4CAF50).copy(alpha = 0.2f)
                )
            }
        }
    }
}

/**
 * A card displaying the duration of the activity.
 */
@Composable
private fun DurationCard(minutes: Int, seconds: Int) {
    val totalSeconds = minutes * 60 + seconds
    val maxSeconds = 120 * 60 // Assumed max for progress calculation
    val progress = (totalSeconds.toFloat() / maxSeconds).coerceIn(0f, 1f)

    // A small delay is added to stagger the animations of the cards
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(1200, delayMillis = 150, easing = FastOutSlowInEasing),
        label = "duration_progress"
    )

    MetricCard(
        icon = Icons.Default.Timer,
        iconColor = Color(0xFF2196F3),
        backgroundColor = Color(0xFF2196F3).copy(alpha = 0.1f)
    ) {
        Column {
            Text(
                text = "Duration :",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${minutes}m ${seconds}s",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2196F3)
                    )
                }
                CircularProgressIndicatorCustom(
                    progress = animatedProgress,
                    size = 70.dp,
                    strokeWidth = 8.dp,
                    color = Color(0xFF2196F3),
                    trackColor = Color(0xFF2196F3).copy(alpha = 0.2f)
                )
            }
        }
    }
}

/**
 * A card displaying the distance covered.
 */
@SuppressLint("DefaultLocale")
@Composable
private fun DistanceCard(distance: Float) {
    val maxDistance = 10f // Assumed max for progress calculation
    val progress = (distance / maxDistance).coerceIn(0f, 1f)

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(1200, delayMillis = 300, easing = FastOutSlowInEasing),
        label = "distance_progress"
    )

    MetricCard(
        icon = Icons.Default.SocialDistance,
        iconColor = Color(0xFFFF9800),
        backgroundColor = Color(0xFFFF9800).copy(alpha = 0.1f)
    ) {
        Column {
            Text(
                text = "Distance :",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = String.format("%.2f km", distance),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFF9800)
                    )
                }
                CircularProgressIndicatorCustom(
                    progress = animatedProgress,
                    size = 70.dp,
                    strokeWidth = 8.dp,
                    color = Color(0xFFFF9800),
                    trackColor = Color(0xFFFF9800).copy(alpha = 0.2f)
                )
            }
        }
    }
}

/**
 * A card displaying the calories burned.
 */
@Composable
private fun CaloriesCard(calories: Int) {
    val maxCalories = 500 // Assumed max for progress calculation
    val progress = (calories.toFloat() / maxCalories).coerceIn(0f, 1f)

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(1200, delayMillis = 450, easing = FastOutSlowInEasing),
        label = "calories_progress"
    )

    MetricCard(
        icon = Icons.Default.LocalFireDepartment,
        iconColor = Color(0xFFE91E63),
        backgroundColor = Color(0xFFE91E63).copy(alpha = 0.1f)
    ) {
        Column {
            Text(
                text = "Calories :",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${calories}KCal",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE91E63)
                    )
                }
                CircularProgressIndicatorCustom(
                    progress = animatedProgress,
                    size = 70.dp,
                    strokeWidth = 8.dp,
                    color = Color(0xFFE91E63),
                    trackColor = Color(0xFFE91E63).copy(alpha = 0.2f)
                )
            }
        }
    }
}

/*================================== Shared & History Components ================================== */

/**
 * A reusable card template for displaying a single metric.
 */
@Composable
private fun MetricCard(
    icon: ImageVector,
    iconColor: Color,
    backgroundColor: Color,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(24.dp),
                spotColor = iconColor.copy(alpha = 0.1f)
            ),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(backgroundColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Box(modifier = Modifier.weight(1f)) {
                content()
            }
        }
    }
}

/**
 * A custom circular progress bar with a percentage text label in the center.
 */
@Composable
private fun CircularProgressIndicatorCustom(
    progress: Float,
    size: Dp,
    strokeWidth: Dp,
    color: Color,
    trackColor: Color
) {
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val canvasSize = this.size.minDimension
            val radius = (canvasSize - strokeWidth.toPx()) / 2

            // Draw the background track
            drawCircle(
                color = trackColor,
                radius = radius,
                style = Stroke(width = strokeWidth.toPx())
            )

            // Draw the progress arc
            drawArc(
                color = color,
                startAngle = -90f, // Start from the top
                sweepAngle = 360f * progress,
                useCenter = false,
                style = Stroke(
                    width = strokeWidth.toPx(),
                    cap = StrokeCap.Round // Rounded ends for the progress line
                )
            )
        }

        // Percentage text in the center
        Text(
            text = "${(progress * 100).toInt()}%",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

/**
 * Displays a list of historical energy/activity data.
 */
@Composable
private fun HistoryView(
    history: List<EnergyHistory>,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Activity History",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        // Efficiently creates a card for each item in the history list
        items(history) { item ->
            HistoryCard(historyItem = item)
        }
    }
}

/**
 * A card representing a single day's activity from the history.
 */
@SuppressLint("DefaultLocale")
@Composable
private fun HistoryCard(
    historyItem: EnergyHistory
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = historyItem.date,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                HistoryMetricItem(
                    icon = Icons.AutoMirrored.Filled.DirectionsRun,
                    value = "${historyItem.metrics.stepsCount}",
                    label = "steps",
                    color = Color(0xFF4CAF50)
                )
                HistoryMetricItem(
                    icon = Icons.Default.Timer,
                    value = "${historyItem.metrics.durationMinutes}m",
                    label = "time",
                    color = Color(0xFF2196F3)
                )
                HistoryMetricItem(
                    icon = Icons.Default.SocialDistance,
                    value = String.format("%.1f", historyItem.metrics.distanceKm),
                    label = "km",
                    color = Color(0xFFFF9800)
                )
                HistoryMetricItem(
                    icon = Icons.Default.LocalFireDepartment,
                    value = "${historyItem.metrics.caloriesKcal}",
                    label = "kcal",
                    color = Color(0xFFE91E63)
                )
            }
        }
    }
}

/**
 * A small, compact component to display a single metric in the history card.
 */
@Composable
private fun HistoryMetricItem(
    icon: ImageVector,
    value: String,
    label: String,
    color: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = color,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. @Composable: Marks a function as a Jetpack Compose UI component.
 *
 * 2. collectAsState: Collects values from a Flow (like StateFlow) and represents them as State, which Compose can observe.
 *
 * 3. LaunchedEffect: Runs a coroutine when its key(s) change, tied to the composable's lifecycle. Used here for one-time animations.
 *
 * 4. Scaffold: A basic Material Design layout structure, providing slots for top bars, bottom bars, etc.
 *
 * 5. LazyColumn: A vertically scrolling list that only composes and lays out the currently visible items.
 *
 * 6. animateFloatAsState: Animates a float value towards a target. The UI recomposes as the value changes.
 *
 * 7. Canvas: A composable that allows for custom 2D drawing using a low-level graphics API.
 */