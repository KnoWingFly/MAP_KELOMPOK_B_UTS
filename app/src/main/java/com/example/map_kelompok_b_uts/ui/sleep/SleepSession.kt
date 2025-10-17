package com.example.map_kelompok_b_uts.ui.sleep

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map_kelompok_b_uts.R
import kotlinx.coroutines.delay
import org.threeten.bp.LocalDateTime
import org.threeten.bp.format.DateTimeFormatter
import org.threeten.bp.temporal.ChronoUnit
import java.util.*

/*================================== Sleep Session Screen ================================== */
/**
 * Displays UI for an active sleep session, showing time and a wake-up button.
 *
 * @param sleepStartTime The exact time the session began.
 * @param onWakeUp Callback triggered when user taps "Wake Up", passing sleep duration in minutes.
 */
@Composable
fun SleepSessionScreen(
    scheduleId: String,
    sleepStartTime: LocalDateTime,
    onWakeUp: (Long) -> Unit
) {
    var currentTime by remember { mutableStateOf(LocalDateTime.now()) }

    // This effect runs once and loops forever to update the time every second.
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = LocalDateTime.now()
            delay(1000L) // Wait for 1 second
        }
    }

    // Calculate elapsed time since the session started.
    val elapsedMinutes = ChronoUnit.MINUTES.between(sleepStartTime, currentTime)
    val hours = elapsedMinutes / 60
    val minutes = elapsedMinutes % 60

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                // Simple gradient for a night sky effect.
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF5DADE2),
                        Color(0xFF85C1E9),
                        Color(0xFFAED6F1)
                    )
                )
            )
    ) {
        // Background stars that twinkle.
        AnimatedStars()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween // Pushes content to top and bottom
        ) {
            // Top section: Current time display
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 32.dp)
            ) {
                Text(
                    text = formatCurrentTime(currentTime),
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1C2833)
                )
                Text(
                    text = formatCurrentDate(currentTime),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF34495E)
                )
            }

            // Center image for visual appeal
            Image(
                painter = painterResource(id = R.drawable.sleepsession),
                contentDescription = "Sleep session illustration",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                contentScale = ContentScale.Crop
            )

            // Bottom section: Controls and info
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                // Greeting message
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = 24.dp)
                ) {
                    Text(
                        text = "Good night!",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1C2833)
                    )
                    Text(
                        text = "Sweet dreams await you",
                        fontSize = 18.sp,
                        color = Color(0xFF34495E),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                // Elapsed time display
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.padding(bottom = 32.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bedtime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "${hours}h ${minutes}m",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Main action button to end the session
                Button(
                    onClick = { onWakeUp(elapsedMinutes) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.WbSunny,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Tap to Wake Up",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/*================================== Background Animation ================================== */
/**
 * Creates a simple twinkling star effect in the background.
 */
@Composable
private fun AnimatedStars() {
    val starCount = 20
    val infiniteTransition = rememberInfiniteTransition(label = "stars_transition")

    // Create multiple stars, each with a slightly different animation.
    repeat(starCount) { index ->
        val alpha by infiniteTransition.animateFloat(
            initialValue = 0.3f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (1000 + index * 100), // Vary duration for each star
                    easing = EaseInOut
                ),
                repeatMode = RepeatMode.Reverse // Fade in and out
            ),
            label = "star_alpha_$index"
        )

        Box(
            modifier = Modifier
                // Use modulo to pseudo-randomly place stars on screen
                .offset(
                    x = (index * 37 % 350).dp,
                    y = (index * 23 % 200).dp
                )
                .size(4.dp)
                .alpha(alpha) // Apply the animated alpha
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}


/*================================== Helper Functions ================================== */

// Formats time to "hh:mm a" (e.g., 10:30 PM)
private fun formatCurrentTime(time: LocalDateTime): String {
    return time.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.US))
}

// Formats date to "EEEE, d MMMM" (e.g., Friday, 17 October)
private fun formatCurrentDate(time: LocalDateTime): String {
    return time.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.US))
}


/*================================== More Explanation ================================== */
/*
 * 1. LaunchedEffect: A composable to run a suspend function (side-effect) when its key changes. `Unit` as a key makes it run only once.
 *
 * 2. remember: A composable function that stores a value in memory during composition and recomposition.
 *
 * 3. ChronoUnit: An enum for standard date-time units. `.between()` calculates the duration between two temporal objects.
 *
 * 4. rememberInfiniteTransition: Creates a transition that runs indefinitely, used for continuous animations like twinkling.
 *
 * 5. painterResource: A composable function to load a drawable resource (like an image) from your app's `res` folder.
 *
 * 6. ContentScale.Crop: Scales an image to fill the required bounds, cropping any parts that extend beyond them.
 */