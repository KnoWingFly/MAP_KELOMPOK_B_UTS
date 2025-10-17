package com.example.map_kelompok_b_uts.ui.healthreminder

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

/*================================== Health Reminder Screen ================================== */

/**
 * Main screen for displaying health reminders.
 */
@Composable
fun HealthReminderScreen(
    onBackClick: () -> Unit,
    viewModel: HealthReminderViewModel = viewModel()
) {
    // Collect reminder list from ViewModel as state
    val reminders by viewModel.reminders.collectAsState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            ScreenHeader(onBackClick)
            Spacer(modifier = Modifier.height(16.dp))
            ReminderList(reminders)
        }
    }
}

/**
 * Displays top header with back button and title.
 */
@Composable
private fun ScreenHeader(onBackClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBackClick) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "Start your\nday with",
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            lineHeight = 40.sp
        )
    }
}

/**
 * Renders a scrollable list of health reminders.
 */
@Composable
private fun ReminderList(reminders: List<HealthReminderItem>) {
    // LazyColumn efficiently renders only visible items
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(20.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        items(
            items = reminders,
            key = { it.id } // Use ID as a stable key for better performance
        ) { reminder ->
            HealthReminderCard(reminder = reminder)
        }
    }
}

/**
 * A single card representing a health reminder item.
 */
@Composable
private fun HealthReminderCard(reminder: HealthReminderItem) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = reminder.imageResId),
                contentDescription = reminder.title,
                contentScale = ContentScale.Crop, // Crop image to fill the box
                modifier = Modifier.fillMaxSize()
            )

            /*
             * Add a gradient overlay for better text readability
             * over the background image.
             */
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.6f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.2f)
                            ),
                            startY = 0f,
                            endY = 400f
                        )
                    )
            )

            // Layout for text content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.Top
            ) {
                Text(
                    text = reminder.title,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 26.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = reminder.subtitle,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. @Composable: Marks a function as a Jetpack Compose UI component.
 *
 * 2. viewModel(): A delegate to get a ViewModel instance scoped to a lifecycle.
 *
 * 3. collectAsState: Collects values from a Flow and represents them as Compose State.
 *
 * 4. LazyColumn: A vertically scrolling list that only composes and lays out visible items.
 *
 * 5. Brush.verticalGradient: Creates a brush that paints a vertical gradient.
 *
 * 6. ContentScale.Crop: Scales the image to fill the container, cropping if necessary.
 */