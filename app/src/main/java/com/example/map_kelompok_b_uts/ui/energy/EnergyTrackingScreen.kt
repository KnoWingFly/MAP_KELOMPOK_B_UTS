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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.map_kelompok_b_uts.data.model.EnergyHistory
import com.example.map_kelompok_b_uts.data.model.EnergyMetrics
import com.example.map_kelompok_b_uts.services.StepCounterService

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnergyTrackingScreen(
    onBackClick: () -> Unit,
    viewModel: EnergyViewModel = viewModel()
) {
    val context = LocalContext.current
    val metrics by viewModel.currentMetrics.collectAsState()
    val history by viewModel.energyHistory.collectAsState()
    val notificationEnabled by viewModel.notificationEnabled.collectAsState()

    var showHistory by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var isVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isVisible = true
        if (!StepCounterService.isServiceRunning()) {
            StepCounterService.startService(context)
        }
    }

    if (showSettings) {
        SettingsDialog(
            notificationEnabled = notificationEnabled,
            onNotificationToggle = { viewModel.toggleNotification(it) },
            onDismiss = { showSettings = false }
        )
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
                        IconButton(onClick = { showHistory = !showHistory }) {
                            Icon(
                                imageVector = if (showHistory) Icons.Default.Close else Icons.Default.History,
                                contentDescription = "History"
                            )
                        }
                        IconButton(onClick = { showSettings = true }) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        ) { paddingValues ->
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

@Composable
private fun SettingsDialog(
    notificationEnabled: Boolean,
    onNotificationToggle: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Activity Tracking Settings") },
        text = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show Notification")
                    Switch(
                        checked = notificationEnabled,
                        onCheckedChange = onNotificationToggle
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun MainTrackingView(
    metrics: EnergyMetrics,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Today's Activity",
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
            DistanceCard(distance = metrics.distanceKm)
        }

        item {
            CaloriesCard(calories = metrics.caloriesKcal)
        }

        item {
            DurationCard(
                minutes = metrics.durationMinutes,
                seconds = metrics.durationSeconds
            )
        }
    }
}

@Composable
private fun StepsCard(stepsCount: Int, stepsGoal: Int) {
    val progress = (stepsCount.toFloat() / stepsGoal.toFloat()).coerceIn(0f, 1f)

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

@Composable
private fun DurationCard(minutes: Int, seconds: Int) {
    MetricCard(
        icon = Icons.Default.Timer,
        iconColor = Color(0xFF2196F3),
        backgroundColor = Color(0xFF2196F3).copy(alpha = 0.1f)
    ) {
        Column {
            Text(
                text = "Active Duration :",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${minutes}m ${seconds}s",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2196F3)
            )
        }
    }
}

@SuppressLint("DefaultLocale")
@Composable
private fun DistanceCard(distance: Float) {
    val maxDistance = 10f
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

@Composable
private fun CaloriesCard(calories: Int) {
    val maxCalories = 500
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

            drawCircle(
                color = trackColor,
                radius = radius,
                style = Stroke(width = strokeWidth.toPx())
            )

            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                style = Stroke(
                    width = strokeWidth.toPx(),
                    cap = StrokeCap.Round
                )
            )
        }

        Text(
            text = "${(progress * 100).toInt()}%",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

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

        items(history) { item ->
            HistoryCard(historyItem = item)
        }
    }
}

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