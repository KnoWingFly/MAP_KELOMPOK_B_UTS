package com.example.map_kelompok_b_uts.ui.energy

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map_kelompok_b_uts.R

/*================================== Energy Level Screen ================================== */

/**
 * A motivational splash screen that serves as the entry point to the energy tracking feature.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnergyLevelScreen(
    onBackClick: () -> Unit,
    onNavigateToTracking: () -> Unit
) {
    /*
     * Creates a continuous, subtle pulsing animation (scaling and fading)
     */
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Background image
        Image(
            painter = painterResource(id = R.drawable.energylevel),
            contentDescription = "Energy Level Background",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop // Ensures the image covers the whole screen
        )

        // Gradient overlay to make text more readable
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.3f),
                            Color.Black.copy(alpha = 0.7f)
                        )
                    )
                )
        )

        // Top-left back button
        IconButton(
            onClick = onBackClick,
            modifier = Modifier
                .padding(16.dp)
                .align(Alignment.TopStart)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }

        // Main text content aligned to the bottom-start
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(24.dp)
        ) {
            Text(
                text = "Stronger",
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                lineHeight = 46.sp
            )
            Text(
                text = "Every",
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                lineHeight = 46.sp
            )
            Text(
                text = "Day",
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                lineHeight = 46.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Healthier",
                fontSize = 38.sp,
                fontWeight = FontWeight.Light,
                color = Color.White.copy(alpha = 0.9f),
                lineHeight = 42.sp
            )
            Text(
                text = "Every",
                fontSize = 38.sp,
                fontWeight = FontWeight.Light,
                color = Color.White.copy(alpha = 0.9f),
                lineHeight = 42.sp
            )
            Text(
                text = "Step",
                fontSize = 38.sp,
                fontWeight = FontWeight.Light,
                color = Color.White.copy(alpha = 0.9f),
                lineHeight = 42.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Animated navigation prompt
            Row(
                modifier = Modifier
                    .scale(scale)
                    .alpha(alpha)
                    .clickable { onNavigateToTracking() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tap to view",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
                Text(
                    text = " >",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. @Composable: Marks a function as a Jetpack Compose UI component.

 *
 * 2. rememberInfiniteTransition: Creates a transition that runs indefinitely, for continuous animations.
 *
 * 3. animateFloat: Animates a float value as part of a transition.
 *
 * 4. infiniteRepeatable: An animation spec that makes an animation repeat forever.
 *
 * 5. ContentScale.Crop: Scales the image to fill the container, cropping any excess.
 *
 * 6. Brush.verticalGradient: Creates a gradient fill that transitions colors from top to bottom.
 */