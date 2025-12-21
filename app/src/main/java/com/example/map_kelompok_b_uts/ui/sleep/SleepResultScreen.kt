package com.example.map_kelompok_b_uts.ui.sleep

import android.annotation.SuppressLint
import androidx.compose.animation.*
import androidx.compose.animation.core.*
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map_kelompok_b_uts.data.model.SleepHistory
import com.example.map_kelompok_b_uts.sensors.SensorSnapshot
import kotlin.math.roundToInt

/*================================== Sleep Result Screen ==================================*/

/** Data class representing analyzed sleep metrics */
data class SleepResult(
    val totalHours: Float,
    val remHours: Float,
    val deepSleepHours: Float,
    val lightSleepHours: Float,
    val awakeMinutes: Int,
    val efficiency: Float,
    val disturbances: Int,
    val sleepCycles: Int,
    val category: String,
    val score: Int
)

/** Screen displaying detailed sleep analysis results after a session */
@SuppressLint("DefaultLocale")
@Composable
fun SleepResultsScreen(
    sleepHistory: SleepHistory,
    onDismiss: () -> Unit
) {
    val sleepResult = remember(sleepHistory) {
        SleepResult(
            totalHours = sleepHistory.durationMinutes / 60f,
            remHours = sleepHistory.remMinutes / 60f,
            deepSleepHours = sleepHistory.deepSleepMinutes / 60f,
            lightSleepHours = sleepHistory.lightSleepMinutes / 60f,
            awakeMinutes = sleepHistory.awakeMinutes,
            efficiency = sleepHistory.efficiency,
            disturbances = sleepHistory.disturbances,
            sleepCycles = sleepHistory.sleepCycles,
            category = sleepHistory.category,
            score = sleepHistory.score
        )
    }

    val sleepGreen = Color(0xFF4CAF93)
    val scrollState = rememberScrollState()
    var isVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isVisible = true
    }

    val categoryColor = when (sleepResult.category) {
        "Excellent" -> Color(0xFF4CAF50)
        "Good" -> sleepGreen
        "Fair" -> Color(0xFFFF9800)
        else -> Color(0xFFF44336)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                categoryColor.copy(alpha = 0.2f),
                                Color.Transparent
                            )
                        )
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedVisibility(
                        visible = isVisible,
                        enter = fadeIn(tween(500)) + scaleIn(
                            initialScale = 0.5f,
                            animationSpec = tween(500, easing = EaseOutBack)
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(categoryColor.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.WbSunny,
                                contentDescription = null,
                                tint = categoryColor,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    AnimatedVisibility(
                        visible = isVisible,
                        enter = fadeIn(tween(500, delayMillis = 100))
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Good Morning!",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "You slept for",
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val hours = sleepResult.totalHours.toInt()
                    val minutes = ((sleepResult.totalHours - hours) * 60).toInt()

                    AnimatedVisibility(
                        visible = isVisible,
                        enter = fadeIn(tween(500, delayMillis = 200)) + scaleIn(
                            initialScale = 0.8f,
                            animationSpec = tween(500, delayMillis = 200, easing = EaseOutCubic)
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = hours.toString(),
                                fontSize = 72.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "h",
                                fontSize = 28.sp,
                                color = categoryColor,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(bottom = 14.dp, start = 4.dp, end = 12.dp)
                            )
                            Text(
                                text = minutes.toString(),
                                fontSize = 72.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "m",
                                fontSize = 28.sp,
                                color = categoryColor,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(bottom = 14.dp, start = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    AnimatedVisibility(
                        visible = isVisible,
                        enter = fadeIn(tween(500, delayMillis = 300)) + scaleIn(
                            initialScale = 0.8f,
                            animationSpec = tween(500, delayMillis = 300, easing = EaseOutCubic)
                        )
                    ) {
                        ScoreBadge(
                            score = sleepResult.score,
                            category = sleepResult.category,
                            categoryColor = categoryColor
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(tween(500, delayMillis = 400)) + slideInVertically(
                        initialOffsetY = { 30 },
                        animationSpec = tween(500, delayMillis = 400, easing = EaseOutCubic)
                    )
                ) {
                    Column {
                        Text(
                            text = "Sleep Breakdown",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        SleepStagesCard(
                            remMinutes = sleepHistory.remMinutes,
                            deepSleepMinutes = sleepHistory.deepSleepMinutes,
                            lightSleepMinutes = sleepHistory.lightSleepMinutes,
                            awakeMinutes = sleepHistory.awakeMinutes
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(tween(500, delayMillis = 500)) + slideInVertically(
                        initialOffsetY = { 30 },
                        animationSpec = tween(500, delayMillis = 500, easing = EaseOutCubic)
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCard(
                            icon = Icons.Default.Bedtime,
                            iconColor = Color(0xFF9C27B0),
                            label = "REM Sleep",
                            value = String.format("%.1fh", sleepResult.remHours),
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            icon = Icons.Default.DarkMode,
                            iconColor = Color(0xFF3F51B5),
                            label = "Deep Sleep",
                            value = String.format("%.1fh", sleepResult.deepSleepHours),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(tween(500, delayMillis = 600)) + slideInVertically(
                        initialOffsetY = { 30 },
                        animationSpec = tween(500, delayMillis = 600, easing = EaseOutCubic)
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCard(
                            icon = Icons.Default.LightMode,
                            iconColor = Color(0xFF2196F3),
                            label = "Light Sleep",
                            value = String.format("%.1fh", sleepResult.lightSleepHours),
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            icon = Icons.Default.AccessTime,
                            iconColor = Color(0xFFFF9800),
                            label = "Awake Time",
                            value = "${sleepResult.awakeMinutes}m",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (sleepHistory.sensorSnapshots.isNotEmpty()) {
                    AnimatedVisibility(
                        visible = isVisible,
                        enter = fadeIn(tween(500, delayMillis = 700)) + slideInVertically(
                            initialOffsetY = { 30 },
                            animationSpec = tween(500, delayMillis = 700, easing = EaseOutCubic)
                        )
                    ) {
                        Column {
                            Text(
                                text = "Sleep Activity",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )

                            ActivityCard(
                                disturbances = sleepResult.disturbances,
                                snapshots = sleepHistory.sensorSnapshots
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                }

                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(tween(500, delayMillis = 800)) + scaleIn(
                        initialScale = 0.9f,
                        animationSpec = tween(500, delayMillis = 800, easing = EaseOutCubic)
                    )
                ) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .shadow(8.dp, RoundedCornerShape(18.dp)),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = sleepGreen)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Got it!",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun ScoreBadge(
    score: Int,
    category: String,
    categoryColor: Color
) {
    Card(
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
        ),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(categoryColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = categoryColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = "$score",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = categoryColor
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(categoryColor.copy(alpha = 0.15f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = category,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = categoryColor
                )
            }
        }
    }
}

@Composable
private fun SleepStagesCard(
    remMinutes: Int,
    deepSleepMinutes: Int,
    lightSleepMinutes: Int,
    awakeMinutes: Int
) {
    val deepColor = Color(0xFF3F51B5)
    val remColor = Color(0xFF9C27B0)
    val lightColor = Color(0xFF2196F3)
    val awakeColor = Color(0xFFFF9800)

    val total = remMinutes + deepSleepMinutes + lightSleepMinutes + awakeMinutes

    var animationPlayed by remember { mutableStateOf(false) }
    val animatedProgress by animateFloatAsState(
        targetValue = if (animationPlayed) 1f else 0f,
        animationSpec = tween(800, easing = EaseOutCubic),
        label = "barProgress"
    )

    LaunchedEffect(Unit) {
        animationPlayed = true
    }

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
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                if (deepSleepMinutes > 0) {
                    Box(
                        modifier = Modifier
                            .weight(deepSleepMinutes.toFloat() / total * animatedProgress.coerceAtLeast(0.01f))
                            .fillMaxHeight()
                            .background(deepColor)
                    )
                }
                if (remMinutes > 0) {
                    Box(
                        modifier = Modifier
                            .weight(remMinutes.toFloat() / total * animatedProgress.coerceAtLeast(0.01f))
                            .fillMaxHeight()
                            .background(remColor)
                    )
                }
                if (lightSleepMinutes > 0) {
                    Box(
                        modifier = Modifier
                            .weight(lightSleepMinutes.toFloat() / total * animatedProgress.coerceAtLeast(0.01f))
                            .fillMaxHeight()
                            .background(lightColor)
                    )
                }
                if (awakeMinutes > 0) {
                    Box(
                        modifier = Modifier
                            .weight(awakeMinutes.toFloat() / total * animatedProgress.coerceAtLeast(0.01f))
                            .fillMaxHeight()
                            .background(awakeColor)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StageLegend("Deep", deepColor, "${(deepSleepMinutes / 60f * 10).roundToInt() / 10f}h")
                StageLegend("REM", remColor, "${(remMinutes / 60f * 10).roundToInt() / 10f}h")
                StageLegend("Light", lightColor, "${(lightSleepMinutes / 60f * 10).roundToInt() / 10f}h")
                StageLegend("Awake", awakeColor, "${awakeMinutes}m")
            }
        }
    }
}

@Composable
private fun StageLegend(label: String, color: Color, value: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun StatCard(
    icon: ImageVector,
    iconColor: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun ActivityCard(
    disturbances: Int,
    snapshots: List<SensorSnapshot>
) {
    val wakeUpTimes = remember(snapshots) {
        val times = mutableListOf<org.threeten.bp.LocalDateTime>()
        var isInWakePeriod = false

        for (i in 2 until snapshots.size) {
            val recentMovement = (snapshots[i - 2].movementIntensity + snapshots[i - 1].movementIntensity) / 2
            val recentSound = (snapshots[i - 2].soundLevel + snapshots[i - 1].soundLevel) / 2
            val curr = snapshots[i]

            val movementSpike = curr.movementIntensity > recentMovement + 2.5f
            val soundSpike = curr.soundLevel > recentSound + 12f
            val isHighActivity = movementSpike || soundSpike

            if (isHighActivity && !isInWakePeriod) {
                times.add(curr.timestamp)
                isInWakePeriod = true
            } else if (!isHighActivity && isInWakePeriod) {
                isInWakePeriod = false
            }
        }
        times
    }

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
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Wake-up Events",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$disturbances detected",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF44336).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = null,
                        tint = Color(0xFFF44336),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            if (wakeUpTimes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                wakeUpTimes.take(4).forEach { timestamp ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF44336))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = timestamp.format(org.threeten.bp.format.DateTimeFormatter.ofPattern("HH:mm")),
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (wakeUpTimes.size > 4) {
                    Text(
                        text = "+ ${wakeUpTimes.size - 4} more",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}