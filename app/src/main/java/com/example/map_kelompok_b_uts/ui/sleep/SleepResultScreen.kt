package com.example.map_kelompok_b_uts.ui.sleep

import android.annotation.SuppressLint
import androidx.compose.animation.core.*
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

/*================================== Data Model ================================== */
/**
 * Data class to hold sleep session results
 */
data class SleepResult(
    val totalHours: Float,
    val remHours: Float,
    val category: String,
    val mood: String,
    val score: Int
)

/*================================== UI Screen ================================== */
/**
 * Screen that displays the results after a sleep session ends.
 * Shows sleep duration, REM sleep, category, mood, and score.
 */
@SuppressLint("DefaultLocale")
@Composable
fun SleepResultsScreen(
    sleepDurationMinutes: Long,
    onDismiss: () -> Unit
) {
    // Recalculate results only when sleep duration changes
    val sleepResult = remember(sleepDurationMinutes) {
        calculateSleepResult(sleepDurationMinutes)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top section with icon and total sleep time
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 32.dp)
            ) {
                AnimatedSunIcon()

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "You slept for",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Format total sleep hours and minutes for display
                val hours = sleepResult.totalHours.toInt()
                val minutes = ((sleepResult.totalHours - hours) * 60).toInt()
                Text(
                    text = "${hours}h ${minutes}m",
                    fontSize = 64.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Use LazyColumn to ensure content is scrollable on smaller screens
            LazyColumn(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    Spacer(modifier = Modifier.height(24.dp))

                    /*
                     * Main stats layout:
                     * Two columns of cards flanking a central animated bar.
                     */
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left column of stat cards
                        Column(
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        ) {
                            StatCard(
                                icon = Icons.Default.Favorite,
                                iconColor = Color(0xFF3498DB),
                                iconBgColor = Color(0xFF3498DB).copy(alpha = 0.15f),
                                label = "REM",
                                value = String.format("%.1fh", sleepResult.remHours),
                                modifier = Modifier.fillMaxWidth()
                            )

                            StatCard(
                                icon = Icons.Default.Mood,
                                iconColor = Color(0xFF27AE60),
                                iconBgColor = Color(0xFF27AE60).copy(alpha = 0.15f),
                                label = "Mood",
                                value = sleepResult.mood,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Central animated sleep bar
                        Box(
                            modifier = Modifier
                                .width(60.dp)
                                .height(240.dp)
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            AnimatedSleepBar(sleepResult.totalHours)
                        }

                        // Right column of stat cards
                        Column(
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f).padding(start = 8.dp)
                        ) {
                            StatCard(
                                icon = Icons.Default.Category,
                                iconColor = Color(0xFF9B59B6),
                                iconBgColor = Color(0xFF9B59B6).copy(alpha = 0.15f),
                                label = "Category",
                                value = sleepResult.category,
                                modifier = Modifier.fillMaxWidth()
                            )

                            StatCard(
                                icon = Icons.Default.EmojiEvents,
                                iconColor = Color(0xFFF39C12),
                                iconBgColor = Color(0xFFF39C12).copy(alpha = 0.15f),
                                label = "Score",
                                value = sleepResult.score.toString(),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Bottom "Got it" button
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
        }
    }
}

/*================================== UI Components ================================== */
/**
 * Animated sun icon that pulses
 */
@Composable
private fun AnimatedSunIcon() {
    // Creates a transition that runs indefinitely
    val infiniteTransition = rememberInfiniteTransition(label = "sun_pulse")

    // Animates the scale value between 1f and 1.15f repeatedly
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
            .background(MaterialTheme.colorScheme.primaryContainer), // CHANGED
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.WbSunny,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary, // CHANGED
            modifier = Modifier.size(48.dp)
        )
    }
}

/**
 * Animated bar chart showing sleep duration
 */
@Composable
private fun AnimatedSleepBar(totalHours: Float) {
    // State to trigger the animation only once
    var animationPlayed by remember { mutableStateOf(false) }

    // Animate the bar's height from 0% to the target percentage
    val heightPercent by animateFloatAsState(
        targetValue = if (animationPlayed) (totalHours / 10f).coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 1000, easing = EaseOutCubic),
        label = "bar_height"
    )

    // Triggers the animation when the composable first appears
    LaunchedEffect(Unit) {
        animationPlayed = true
    }

    Box(
        modifier = Modifier
            .width(80.dp)
            .fillMaxHeight(), // CHANGED from height(200.dp)
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .width(80.dp)
                .fillMaxHeight(heightPercent)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF5DADE2),
                            Color(0xFF85C1E9)
                        )
                    )
                )
        )
    }
}

/**
 * Card displaying a single stat with icon, label, and value
 */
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
            // Icon with rounded background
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

            // Label text
            Text(
                text = label,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Value text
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

/*================================== Logic ================================== */
/**
 * Calculates sleep result metrics based on duration
 */
private fun calculateSleepResult(durationMinutes: Long): SleepResult {
    val totalHours = durationMinutes / 60f

    // REM sleep is typically 20-25% of total sleep. Add some randomness.
    val remPercentage = 0.20f + Random.nextFloat() * 0.08f
    val remHours = totalHours * remPercentage

    // Score is based on duration, with 7-9 hours being optimal
    val baseScore = when {
        totalHours < 4 -> 30
        totalHours < 6 -> 50
        totalHours in 6.0..9.0 -> 85
        totalHours > 9 -> 70
        else -> 60
    }
    // Add a bit of variance to the final score
    val score = (baseScore + Random.nextInt(-5, 10)).coerceIn(0, 100)

    // Determine category from the final score
    val category = when {
        score >= 85 -> "Excellent"
        score >= 70 -> "Good"
        score >= 50 -> "Fair"
        else -> "Poor"
    }

    // Pick a random positive mood
    val moods = listOf("Happy", "Refreshed", "Energized", "Calm", "Great", "Peaceful")
    val mood = moods.random()

    return SleepResult(
        totalHours = totalHours,
        remHours = remHours,
        category = category,
        mood = mood,
        score = score
    )
}

/*================================== More Explanation ================================== */
/*
 * 1. @Composable: Marks a function as a Jetpack Compose UI component.
 *
 * 2. remember: Caches a value across recompositions. If a key is provided, it re-calculates when the key changes.
 *
 * 3. mutableStateOf: Creates an observable state object that triggers UI updates when its value changes.
 *
 * 4. LaunchedEffect: Runs a coroutine scope when the composable first appears. Key `Unit` makes it run only once.
 *
 * 5. rememberInfiniteTransition: Creates a state object for managing animations that repeat indefinitely.
 *
 * 6. animateFloatAsState: Animates a float value smoothly when its target value changes.
 *
 * 7. LazyColumn: A vertically scrolling list that only renders the items currently visible on screen.
 *
 * 8. coerceIn: A Kotlin function that ensures a value stays within a specified minimum and maximum range.
 *
 * 9. ImageVector: A data structure used in Compose to represent scalable vector graphics, typically for icons.
 */