package com.example.map_kelompok_b_uts.ui.sleep

import android.annotation.SuppressLint
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map_kelompok_b_uts.data.model.SleepHistory
import com.example.map_kelompok_b_uts.sensors.SensorSnapshot
import kotlin.math.roundToInt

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Spacer(modifier = Modifier.height(32.dp))

                AnimatedSunIcon()

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "You slept for",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val hours = sleepResult.totalHours.toInt()
                val minutes = ((sleepResult.totalHours - hours) * 60).toInt()
                Text(
                    text = "${hours}h ${minutes}m",
                    fontSize = 64.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(8.dp))

                ScoreCard(
                    score = sleepResult.score,
                    category = sleepResult.category
                )

                Spacer(modifier = Modifier.height(32.dp))

                Text(
                    text = "Sleep Stages Timeline",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                )

                SleepStagesGraph(
                    totalMinutes = sleepHistory.durationMinutes,
                    remMinutes = sleepHistory.remMinutes,
                    deepSleepMinutes = sleepHistory.deepSleepMinutes,
                    lightSleepMinutes = sleepHistory.lightSleepMinutes,
                    awakeMinutes = sleepHistory.awakeMinutes
                )

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Movement & Sound Activity",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                )

                ActivityGraphCard(
                    disturbances = sleepResult.disturbances,
                    totalMinutes = sleepHistory.durationMinutes,
                    snapshots = sleepHistory.sensorSnapshots
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        icon = Icons.Default.Bedtime,
                        iconColor = Color(0xFF9C27B0),
                        iconBgColor = Color(0xFF9C27B0).copy(alpha = 0.15f),
                        label = "REM Sleep",
                        value = String.format("%.1fh", sleepResult.remHours),
                        modifier = Modifier.weight(1f)
                    )

                    StatCard(
                        icon = Icons.Default.DarkMode,
                        iconColor = Color(0xFF3F51B5),
                        iconBgColor = Color(0xFF3F51B5).copy(alpha = 0.15f),
                        label = "Deep Sleep",
                        value = String.format("%.1fh", sleepResult.deepSleepHours),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        icon = Icons.Default.LightMode,
                        iconColor = Color(0xFF2196F3),
                        iconBgColor = Color(0xFF2196F3).copy(alpha = 0.15f),
                        label = "Light Sleep",
                        value = String.format("%.1fh", sleepResult.lightSleepHours),
                        modifier = Modifier.weight(1f)
                    )

                    StatCard(
                        icon = Icons.Default.AccessTime,
                        iconColor = Color(0xFFFF9800),
                        iconBgColor = Color(0xFFFF9800).copy(alpha = 0.15f),
                        label = "Awake",
                        value = "${sleepResult.awakeMinutes}m",
                        modifier = Modifier.weight(1f)
                    )
                }



                Spacer(modifier = Modifier.height(32.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        text = "Got it, Thanks!",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SleepStagesGraph(
    totalMinutes: Long,
    remMinutes: Int,
    deepSleepMinutes: Int,
    lightSleepMinutes: Int,
    awakeMinutes: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            ) {
                val width = size.width
                val height = size.height
                val padding = 40f

                val graphWidth = width - padding * 2
                val graphHeight = height - padding

                val deepColor = Color(0xFF3F51B5)
                val remColor = Color(0xFF9C27B0)
                val lightColor = Color(0xFF2196F3)
                val awakeColor = Color(0xFFFF9800)

                val stages = listOf(
                    Triple("Deep", deepSleepMinutes, deepColor),
                    Triple("REM", remMinutes, remColor),
                    Triple("Light", lightSleepMinutes, lightColor),
                    Triple("Awake", awakeMinutes, awakeColor)
                )

                val totalStageMinutes = stages.sumOf { it.second }
                var currentX = padding

                stages.forEach { (stage, minutes, color) ->
                    if (minutes > 0) {
                        val segmentWidth = (minutes.toFloat() / totalStageMinutes) * graphWidth

                        val yPosition = when(stage) {
                            "Awake" -> padding + 20f
                            "Light" -> padding + 60f
                            "REM" -> padding + 100f
                            "Deep" -> padding + 140f
                            else -> padding + 60f
                        }

                        drawRoundRect(
                            color = color,
                            topLeft = Offset(currentX, yPosition - 15f),
                            size = androidx.compose.ui.geometry.Size(segmentWidth, 30f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f)
                        )

                        currentX += segmentWidth
                    }
                }

                drawLine(
                    color = Color.Gray.copy(alpha = 0.3f),
                    start = Offset(padding, padding),
                    end = Offset(padding, height - padding / 2),
                    strokeWidth = 2f
                )

                drawLine(
                    color = Color.Gray.copy(alpha = 0.3f),
                    start = Offset(padding, height - padding / 2),
                    end = Offset(width - padding, height - padding / 2),
                    strokeWidth = 2f
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StageLegend("Awake", Color(0xFFFF9800))
                StageLegend("Light", Color(0xFF2196F3))
                StageLegend("REM", Color(0xFF9C27B0))
                StageLegend("Deep", Color(0xFF3F51B5))
            }
        }
    }
}

@Composable
private fun ActivityGraphCard(
    disturbances: Int,
    totalMinutes: Long,
    snapshots: List<SensorSnapshot> = emptyList()
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                Column {
                    Text(
                        text = "Disturbances Detected",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$disturbances events",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = null,
                    tint = Color(0xFFF44336),
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val width = size.width
                val height = size.height
                val padding = 20f

                val graphWidth = width - padding * 2
                val graphHeight = height - padding * 2

                drawLine(
                    color = Color.Gray.copy(alpha = 0.3f),
                    start = Offset(padding, padding),
                    end = Offset(padding, height - padding),
                    strokeWidth = 2f
                )

                drawLine(
                    color = Color.Gray.copy(alpha = 0.3f),
                    start = Offset(padding, height - padding),
                    end = Offset(width - padding, height - padding),
                    strokeWidth = 2f
                )

                val points = mutableListOf<Offset>()
                val disturbancePoints = mutableListOf<Offset>()

                if (snapshots.isNotEmpty()) {
                    // Use real sensor data
                    snapshots.forEachIndexed { index, snapshot ->
                        val x = padding + (index.toFloat() / snapshots.size.coerceAtLeast(1)) * graphWidth

                        // Combine movement and sound for activity level
                        val activityLevel = (snapshot.movementIntensity / 10f + snapshot.soundLevel / 50f) / 2f
                        val activity = activityLevel * graphHeight * 0.8f

                        val y = height - padding - activity
                        points.add(Offset(x, y))

                        // Mark as disturbance if activity is high
                        if (activityLevel > 0.5f) {
                            disturbancePoints.add(Offset(x, y))
                        }
                    }
                } else {
                    // Fallback to simulated data if no snapshots
                    val segments = 20
                    for (i in 0..segments) {
                        val x = padding + (i.toFloat() / segments) * graphWidth
                        val baselineY = height - padding - graphHeight / 2
                        val activity = graphHeight * 0.1f * kotlin.math.sin(i.toFloat() * 0.5f)
                        val y = baselineY - activity
                        points.add(Offset(x, y))
                    }
                }

                val path = Path().apply {
                    if (points.isNotEmpty()) {
                        moveTo(points[0].x, points[0].y)
                        for (i in 1 until points.size) {
                            lineTo(points[i].x, points[i].y)
                        }
                    }
                }

                drawPath(
                    path = path,
                    color = Color(0xFF2196F3),
                    style = Stroke(width = 3f)
                )

                disturbancePoints.forEach { point ->
                    drawCircle(
                        color = Color(0xFFF44336),
                        radius = 6f,
                        center = point
                    )

                    drawLine(
                        color = Color(0xFFF44336).copy(alpha = 0.3f),
                        start = point,
                        end = Offset(point.x, height - padding),
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Start",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${(totalMinutes / 60f).roundToInt()}h",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StageLegend(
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
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AnimatedSunIcon() {
    val infiniteTransition = rememberInfiniteTransition(label = "sun_pulse")

    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sun_scale"
    )

    Box(
        modifier = Modifier
            .size(80.dp * scale)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.WbSunny,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp)
        )
    }
}

@Composable
private fun ScoreCard(
    score: Int,
    category: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = when (category) {
            "Excellent" -> Color(0xFF4CAF50).copy(alpha = 0.15f)
            "Good" -> Color(0xFF2196F3).copy(alpha = 0.15f)
            "Fair" -> Color(0xFFFF9800).copy(alpha = 0.15f)
            else -> Color(0xFFF44336).copy(alpha = 0.15f)
        },
        modifier = Modifier.padding(horizontal = 32.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = when (category) {
                    "Excellent" -> Color(0xFF4CAF50)
                    "Good" -> Color(0xFF2196F3)
                    "Fair" -> Color(0xFFFF9800)
                    else -> Color(0xFFF44336)
                },
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "$score",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = when (category) {
                    "Excellent" -> Color(0xFF4CAF50)
                    "Good" -> Color(0xFF2196F3)
                    "Fair" -> Color(0xFFFF9800)
                    else -> Color(0xFFF44336)
                }
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = category,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun EfficiencyCard(efficiency: Float) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF00BCD4).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.TrendingUp,
                        contentDescription = null,
                        tint = Color(0xFF00BCD4),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = "Sleep Efficiency",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = String.format("%.1f%%", efficiency),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { (efficiency / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = Color(0xFF00BCD4),
                trackColor = Color(0xFF00BCD4).copy(alpha = 0.2f)
            )
        }
    }
}

@Composable
private fun StatCard(
    icon: ImageVector,
    iconColor: Color,
    iconBgColor: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = label,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}