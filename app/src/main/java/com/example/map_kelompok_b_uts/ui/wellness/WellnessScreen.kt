package com.example.map_kelompok_b_uts.ui.wellness

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.map_kelompok_b_uts.data.model.WellnessGoal
import com.example.map_kelompok_b_uts.data.model.WellnessIconType
import androidx.compose.runtime.Composable

/*================================== Wellness Screen ================================== */

/**
 * Main screen that displays a list of wellness goal cards.
 */
@Composable
fun WellnessScreen(
    onGoalClick: (WellnessGoal) -> Unit = {},
    viewModel: WellnessViewModel = viewModel()
) {
    // Observe state from the ViewModel
    val wellnessGoals by viewModel.wellnessGoals.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            WellnessHeader()

            Spacer(modifier = Modifier.height(24.dp))

            // Show a loading spinner or the list of goals
            if (isLoading) {
                LoadingContent()
            } else {
                WellnessGoalsList(
                    goals = wellnessGoals,
                    onGoalClick = onGoalClick
                )
            }
        }
    }
}

/*================================== Screen Components ================================== */

/**
 * Header section with the page title and subtitle.
 */
@Composable
private fun WellnessHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
    ) {
        Text(
            text = "Personalized Wellness Goals",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            lineHeight = 34.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Track your daily wellness journey",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
        )
    }
}

/**
 * A simple loading indicator shown while data is being fetched.
 */
@Composable
private fun LoadingContent() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 3.dp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Loading your wellness goals...",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                fontSize = 14.sp
            )
        }
    }
}

/**
 * Renders the scrollable list of wellness goal cards.
 */
@Composable
private fun WellnessGoalsList(
    goals: List<WellnessGoal>,
    onGoalClick: (WellnessGoal) -> Unit
) {
    // Use LazyColumn for efficient scrolling of lists
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        items(
            items = goals,
            // Providing a unique key helps Compose optimize recompositions
            key = { it.id }
        ) { goal ->
            WellnessGoalCard(
                goal = goal,
                onClick = { onGoalClick(goal) }
            )
        }
    }
}

/**
 * A single card representing a wellness goal.
 */
@Composable
private fun WellnessGoalCard(
    goal: WellnessGoal,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(20.dp),
                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
            )
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WellnessIconContainer(iconType = goal.iconType)

            Spacer(modifier = Modifier.width(20.dp))

            // Main content of the card
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = goal.title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = goal.description,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    lineHeight = 18.sp
                )

                // Only show progress bar if there's progress
                if (goal.currentValue > 0) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LinearProgressIndicator(
                            // Ensure progress value is always between 0.0 and 1.0
                            progress = { (goal.currentValue / goal.targetValue).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Text(
                            text = "${goal.currentValue.toInt()}/${goal.targetValue.toInt()}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Navigation arrow
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Navigate to ${goal.title}",
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

/**
 * Displays an icon with a background color specific to the goal type.
 */
@Composable
private fun WellnessIconContainer(iconType: WellnessIconType) {
    // `when` expression to get the correct icon and color based on type
    val (icon, backgroundColor) = when (iconType) {
        WellnessIconType.SLEEP -> Pair(
            Icons.Default.Bedtime,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
        )
        WellnessIconType.HYDRATION -> Pair(
            Icons.Default.WaterDrop,
            Color(0xFF4FC3F7).copy(alpha = 0.15f)
        )
        WellnessIconType.ENERGY -> Pair(
            Icons.Default.Speed,
            Color(0xFFFFB74D).copy(alpha = 0.15f)
        )
        WellnessIconType.HEALTH_REMINDER -> Pair(
            Icons.Default.FavoriteBorder,
            Color(0xFFEF5350).copy(alpha = 0.15f)
        )
    }

    Box(
        modifier = Modifier
            .size(60.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = iconType.name,
            // Use different tints to match the background
            tint = when (iconType) {
                WellnessIconType.SLEEP -> MaterialTheme.colorScheme.primary
                WellnessIconType.HYDRATION -> Color(0xFF4FC3F7)
                WellnessIconType.ENERGY -> Color(0xFFFFB74D)
                WellnessIconType.HEALTH_REMINDER -> Color(0xFFEF5350)
            },
            modifier = Modifier.size(28.dp)
        )
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. @Composable: Marks a function as a Jetpack Compose UI component that can be used in a UI hierarchy.
 *
 * 2. collectAsState: Collects values from a Flow (like StateFlow) and represents the latest value as Compose State.
 *
 * 3. viewModel(): A composable function that retrieves a ViewModel instance scoped to a navigation graph or screen.
 *
 * 4. LazyColumn: A vertically scrolling list that only composes and lays out the items currently visible. The Compose equivalent of RecyclerView.
 *
 * 5. coerceIn(min, max): A standard Kotlin function that ensures a value falls within a specified range.
 */