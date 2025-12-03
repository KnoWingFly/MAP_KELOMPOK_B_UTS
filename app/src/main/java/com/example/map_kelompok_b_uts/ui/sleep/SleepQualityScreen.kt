package com.example.map_kelompok_b_uts.ui.sleep

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.map_kelompok_b_uts.data.model.SleepStatus

/*================================== Main Screen ================================== */
/**
 * Main sleep quality screen displaying sleep score, status, and overview.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepQualityScreen(
    onBackClick: () -> Unit,
    onScheduleClick: () -> Unit,
    viewModel: SleepViewModel = viewModel()
) {
    // Observe sleep quality data from the ViewModel
    val sleepQuality by viewModel.sleepQuality.collectAsState()
    val sleepStatus = viewModel.getSleepStatus()

    // State for animating the score with a count-up effect
    val animatedScore = remember { Animatable(0f) }

    // Animate score to its target value when the data changes
    LaunchedEffect(sleepQuality.score) {
        animatedScore.animateTo(
            targetValue = sleepQuality.score.toFloat(),
            animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing)
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Sleep Quality",
                        fontWeight = FontWeight.SemiBold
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
                // Make TopAppBar transparent to blend with background
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { paddingValues ->
        // Use verticalScroll to make screen scrollable on small devices
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            // Main score card with animated wave
            SleepScoreCard(
                score = animatedScore.value,
                status = sleepStatus,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Section for average duration and status
            SleepOverviewSection(
                averageDuration = sleepQuality.averageDuration,
                sleepStatus = sleepQuality.sleepStatus,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Button to navigate to schedule screen
            SleepScheduleButton(
                onClick = onScheduleClick,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/*================================== UI Components ================================== */
/**
 * Card displaying the main sleep score with a fluid, wave-like background.
 */
@Composable
private fun SleepScoreCard(
    score: Float,
    status: SleepStatus,
    modifier: Modifier = Modifier
) {
    // Gradient colors change based on the sleep status
    val gradientColors = when (status) {
        SleepStatus.EXCELLENT -> listOf(Color(0xFF4CAF93), Color(0xFF45B889))
        SleepStatus.GOOD -> listOf(Color(0xFF4CAF93), Color(0xFF5BC9A4))
        SleepStatus.FAIR -> listOf(Color(0xFFFFB74D), Color(0xFFFFA726))
        SleepStatus.POOR -> listOf(Color(0xFFEF5350), Color(0xFFE53935))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(280.dp)
            .clip(RoundedCornerShape(24.dp)) // Clip the entire content, including the canvas
            .background(MaterialTheme.colorScheme.surfaceVariant), // BG for unfilled area
        contentAlignment = Alignment.Center
    ) {
        // --- Fluid Wave Animation Setup ---
        val infiniteTransition = rememberInfiniteTransition(label = "wave-transition")
        val waveOffset by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave-offset"
        )

        // Custom drawing for the animated wave background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasWidth = size.width
            val canvasHeight = size.height
            val waveAmplitude = 20f // How high the waves are
            val waveFrequency = 0.02f // How many waves are on screen

            // Calculate fill height based on score (0-100)
            val fillPercentage = score / 100f
            val waterLevel = canvasHeight * (1 - fillPercentage)

            // Create the path for the wave shape
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, waterLevel) // Start at the water level on the left

                // Use a sine function to create a smooth wave across the width
                for (x in 0..canvasWidth.toInt()) {
                    val y = waterLevel + waveAmplitude * kotlin.math.sin(
                        (x * waveFrequency) + (waveOffset * 2 * Math.PI)
                    ).toFloat()
                    lineTo(x.toFloat(), y)
                }

                // Close the path to make it a fillable shape
                lineTo(canvasWidth, canvasHeight) // Bottom-right corner
                lineTo(0f, canvasHeight) // Bottom-left corner
                close()
            }

            // Draw the created path with a vertical gradient
            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    colors = gradientColors,
                    endY = canvasHeight
                )
            )
        }


        // --- UI Content (Emoji, Score, Status) Overlaid on the Canvas ---
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (score.toInt() == 0) {
                // Show "No Data" when score is 0
                Text(
                    text = "📊",
                    fontSize = 48.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Text(
                    text = "No Data",
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Start tracking your sleep",
                    fontSize = 16.sp,
                    color = Color.White.copy(alpha = 0.9f),
                    fontWeight = FontWeight.Medium
                )
            } else {
                // Emoji changes based on sleep status
                val emoji = when (status) {
                    SleepStatus.EXCELLENT -> "😊"
                    SleepStatus.GOOD -> "🙂"
                    SleepStatus.FAIR -> "😐"
                    SleepStatus.POOR -> "😞"
                }
                Text(
                    text = emoji,
                    fontSize = 48.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                // Display the integer part of the animated score
                Text(
                    text = score.toInt().toString(),
                    fontSize = 72.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                // Display the status message
                Text(
                    text = "You are in a ${status.label} Sleep",
                    fontSize = 16.sp,
                    color = Color.White.copy(alpha = 0.9f),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Section displaying sleep overview statistics in two cards.
 */
@Composable
private fun SleepOverviewSection(
    averageDuration: String,
    sleepStatus: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = "Sleep Overview",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Average Duration Card
            OverviewCard(
                title = averageDuration,
                subtitle = "Average Duration",
                icon = Icons.Default.Bedtime,
                modifier = Modifier.weight(1f)
            )

            // Sleep Status Card
            OverviewCard(
                title = sleepStatus,
                subtitle = "Sleep Status",
                icon = Icons.Default.CheckCircle,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * A reusable card for displaying a single sleep metric.
 */
@Composable
private fun OverviewCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(32.dp)
                    .padding(bottom = 12.dp)
            )

            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}

/**
 * A card that acts as a button, navigating to the sleep schedule screen.
 */
@Composable
private fun SleepScheduleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )

                Spacer(modifier = Modifier.width(16.dp))

                Text(
                    text = "Sleep Schedule",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Navigate",
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
            )
        }
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. @OptIn: Acknowledges use of an experimental API, in this case for Material3 components.
 *
 * 2. viewModel(): A Compose utility to get a ViewModel instance scoped to the current navigation destination.
 *
 * 3. collectAsState(): Collects values from a StateFlow and represents them as Compose State.
 *
 * 4. Animatable: A value holder for animations in Compose that provides powerful APIs like animateTo.
 *
 * 5. LaunchedEffect: Runs a coroutine when the composable enters the composition, and cancels it when it leaves.
 *
 * 6. Scaffold: A basic Material Design layout structure, providing slots for top bars, bottom bars, etc.
 *
 * 7. Canvas: A composable that allows for custom 2D drawing using a low-level graphics API.
 */