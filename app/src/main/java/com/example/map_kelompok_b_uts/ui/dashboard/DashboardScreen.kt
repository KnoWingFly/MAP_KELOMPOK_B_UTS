package com.example.map_kelompok_b_uts.ui.dashboard

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch
import org.threeten.bp.LocalDate
import org.threeten.bp.YearMonth
import org.threeten.bp.format.TextStyle
import org.threeten.bp.DayOfWeek
import org.threeten.bp.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs

/*================================== Data Models ================================== */

/**
 * Represents a user's mood entry for a specific day.
 */
data class MoodEntry(
    val date: LocalDate,
    val mood: Int, // 1 (worst) to 5 (best)
    val note: String = ""
)

/**
 * Represents a trackable daily activity metric.
 */
data class ActivityMetric(
    val icon: ImageVector,
    val title: String,
    val currentValue: String,
    val targetValue: String,
    val progress: Float, // 0.0f to 1.0f
    val color: Color,
    val navigationRoute: String? = null // Route for navigation
)

/*================================== Dashboard Screen ================================== */

/**
 * Main entry point for the dashboard, holding state and mock data.
 */
@Composable
fun DashboardScreen(
    email: String?,
    onNavigateToCamera: () -> Unit = {},
    onNavigateToWellness: (String) -> Unit = {} // Navigation callback for wellness features
) {
    // Get first 3 chars of email before '@' for initials. Fallback if null.
    val userInitials = remember(email) {
        email?.substringBefore("@")?.take(3)?.uppercase() ?: "U.N"
    }

    // Mock data for mood history
    val moodEntries = remember {
        listOf(
            MoodEntry(LocalDate.now().minusDays(6), 4, "Great therapy session!"),
            MoodEntry(LocalDate.now().minusDays(5), 3, "Feeling okay"),
            MoodEntry(LocalDate.now().minusDays(3), 5, "Amazing day!"),
            MoodEntry(LocalDate.now().minusDays(2), 2, "Tough day at work"),
            MoodEntry(LocalDate.now().minusDays(1), 4, "Exercised and felt better"),
            MoodEntry(LocalDate.now(), 4, "Productive morning")
        )
    }

    // Mock data for user activities with navigation routes
    val activities = remember {
        listOf(
            ActivityMetric(
                icon = Icons.Default.LocalDrink,
                title = "Hydration",
                currentValue = "400 ml",
                targetValue = "2000 ml",
                progress = 0.2f,
                color = Color(0xFF4FC3F7),
                navigationRoute = "wellness/hydration" // Direct route to hydration screen
            ),
            ActivityMetric(
                icon = Icons.Default.Bedtime,
                title = "Sleep Quality",
                currentValue = "6.8 hour",
                targetValue = "8 hour",
                progress = 0.85f,
                color = Color(0xFF9575CD),
                navigationRoute = "wellness/sleep" // Direct route to sleep screen
            ),
            ActivityMetric(
                icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                title = "Steps",
                currentValue = "2,354 steps",
                targetValue = "10,000 steps",
                progress = 0.24f,
                color = Color(0xFF4CAF93),
                navigationRoute = "wellness/energy" // Direct route to energy/steps screen
            )
        )
    }

    // Pass data to the content layout
    DashboardScreenContent(
        userInitials = userInitials,
        moodEntries = moodEntries,
        activities = activities,
        onNavigateToCamera = onNavigateToCamera,
        onNavigateToWellness = onNavigateToWellness
    )
}

/**
 * Lays out all the UI components for the dashboard screen.
 */
@Composable
private fun DashboardScreenContent(
    userInitials: String,
    moodEntries: List<MoodEntry>,
    activities: List<ActivityMetric>,
    onNavigateToCamera: () -> Unit,
    onNavigateToWellness: (String) -> Unit
) {
    // State for the calendar and mood dialog
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var currentWeekStart by remember { mutableStateOf(LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))) }

    // Find mood entry for the selected date
    val selectedMood = selectedDate?.let { date ->
        moodEntries.find { it.date == date }
    }

    // Greeting changes based on the time of day, optimized with derivedStateOf
    val greeting by remember {
        derivedStateOf {
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            when {
                hour < 12 -> "Good Morning ☀️"
                hour < 15 -> "Good Afternoon 🌤️"
                hour < 18 -> "Good Evening 🌅"
                else -> "Good Night 🌙"
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            DashboardHeader(userInitials = userInitials)
            MentalHealthScoreCard(greeting = greeting)
            CalendarSection(
                currentMonth = currentMonth,
                currentWeekStart = currentWeekStart,
                moodEntries = moodEntries,
                onDateSelected = { selectedDate = it },
                onMonthChanged = { newMonth ->
                    currentMonth = newMonth
                    val firstDayOfMonth = newMonth.atDay(1)
                    // Reset week view to start of the new month's first week
                    currentWeekStart = firstDayOfMonth.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                },
                onWeekChanged = { newWeekStart ->
                    currentWeekStart = newWeekStart
                    // Sync month display with the currently viewed week
                    val middleOfWeek = newWeekStart.plusDays(3)
                    currentMonth = YearMonth.of(middleOfWeek.year, middleOfWeek.month)
                }
            )
            DepressionCheckCard(onNavigateToCamera = onNavigateToCamera)

            // Activities Section Header
            Text(
                text = "Activities",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            // Render each activity card with navigation
            activities.forEach { activity ->
                ActivityCard(
                    activity = activity,
                    onClick = {
                        // Navigate to wellness feature if route is provided
                        activity.navigationRoute?.let { route ->
                            onNavigateToWellness(route)
                        }
                    }
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Show dialog when a date is selected
    if (selectedDate != null) {
        MoodDialog(
            date = selectedDate!!,
            moodEntry = selectedMood,
            onDismiss = { selectedDate = null }
        )
    }
}

/*================================== UI Components ================================== */

/**
 * Displays the top bar with user initials and notification icon.
 */
@Composable
private fun DashboardHeader(userInitials: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Circular profile icon
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = userInitials,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = userInitials,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        // Notification bell with a dot indicator
        Box {
            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = "Notifications",
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(28.dp)
            )
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .background(Color(0xFFFF5252), CircleShape)
            )
        }
    }
}

/**
 * Shows a greeting and animated mental health metrics.
 */
@Composable
private fun MentalHealthScoreCard(greeting: String) {
    val animatedProgress1 = remember { Animatable(0f) }
    val animatedProgress2 = remember { Animatable(0f) }

    // Animate progress bars when the card first appears
    LaunchedEffect(Unit) {
        launch {
            animatedProgress1.animateTo(
                targetValue = 0.666f,
                animationSpec = tween(1000, easing = EaseOutCubic)
            )
        }
        launch {
            animatedProgress2.animateTo(
                targetValue = 0.666f,
                animationSpec = tween(1000, easing = EaseOutCubic)
            )
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = greeting,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "How are you feeling today?",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                CircularProgressIndicator(
                    icon = Icons.Default.EmojiEmotions,
                    progress = animatedProgress1.value,
                    label = "666%",
                    color = Color(0xFF4CAF93)
                )
                CircularProgressIndicator(
                    icon = Icons.Default.WaterDrop,
                    progress = animatedProgress2.value,
                    label = "666%",
                    color = Color(0xFF4FC3F7)
                )
            }
        }
    }
}

/**
 * A custom circular progress bar with an icon inside.
 */
@Composable
private fun CircularProgressIndicator(
    icon: ImageVector,
    progress: Float,
    label: String,
    color: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(50.dp)) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxSize(),
                color = color,
                strokeWidth = 4.dp,
                trackColor = color.copy(alpha = 0.2f),
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

/**
 * Manages the calendar view, including month/week navigation and display.
 */
@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun CalendarSection(
    currentMonth: YearMonth,
    currentWeekStart: LocalDate,
    moodEntries: List<MoodEntry>,
    onDateSelected: (LocalDate) -> Unit,
    onMonthChanged: (YearMonth) -> Unit,
    onWeekChanged: (LocalDate) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Header with month name and navigation arrows
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val monthText = "${currentMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${currentMonth.year}"
            Text(
                text = monthText,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = { onMonthChanged(currentMonth.minusMonths(1)) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous Month"
                    )
                }
                IconButton(
                    onClick = { onMonthChanged(currentMonth.plusMonths(1)) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next Month"
                    )
                }
            }
        }
        // Day of week headers (Mon, Tue, etc.)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { day ->
                Text(
                    text = day,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
            }
        }
        // Animates the week transition with a horizontal slide
        Box(modifier = Modifier.clipToBounds()) {
            AnimatedContent(
                targetState = currentWeekStart,
                label = "Calendar Week Animation",
                transitionSpec = {
                    // Check if we're moving forward or backward in time
                    val slideDirection = if (targetState.isAfter(initialState))
                        AnimatedContentTransitionScope.SlideDirection.Left // New week slides in from right
                    else
                        AnimatedContentTransitionScope.SlideDirection.Right // Old week slides in from left
                    slideIntoContainer(slideDirection) togetherWith slideOutOfContainer(slideDirection)
                }
            ) { targetWeek ->
                CalendarWeekView(
                    currentWeekStart = targetWeek,
                    moodEntries = moodEntries,
                    onDateSelected = onDateSelected,
                    onWeekChanged = onWeekChanged
                )
            }
        }
    }
}

/**
 * Displays a single day in the calendar week view.
 */
@Composable
private fun CalendarDateItem(
    date: LocalDate,
    isToday: Boolean,
    moodEntry: MoodEntry?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(90.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceAround
    ) {
        // Day of Week (e.g., M)
        Text(
            text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(1),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (isToday)
                MaterialTheme.colorScheme.onPrimary
            else
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
        // Mood emoji or a placeholder dot
        Text(
            text = moodEntry?.let { getMoodEmoji(it.mood) } ?: "·",
            fontSize = if (moodEntry != null) 20.sp else 16.sp,
            color = if (moodEntry == null)
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
            else
                Color.Unspecified
        )
        // Day of Month (e.g., 15)
        Text(
            text = date.dayOfMonth.toString(),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = if (isToday)
                MaterialTheme.colorScheme.onPrimary
            else
                MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Renders a row of 7 days and handles swipe gestures to change weeks.
 */
@Composable
private fun CalendarWeekView(
    currentWeekStart: LocalDate,
    moodEntries: List<MoodEntry>,
    onDateSelected: (LocalDate) -> Unit,
    onWeekChanged: (LocalDate) -> Unit
) {
    val today = LocalDate.now()
    val weekDates = (0..6).map { currentWeekStart.plusDays(it.toLong()) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val threshold = 100f // Swipe distance needed to trigger navigation

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(currentWeekStart) { // Restart gesture detection if the week changes
                detectHorizontalDragGestures(
                    onDragEnd = {
                        // Check if swipe exceeded the minimum distance
                        if (abs(dragOffset) > threshold) {
                            if (dragOffset > 0) {
                                // Swiped right -> go to previous week
                                onWeekChanged(currentWeekStart.minusWeeks(1))
                            } else {
                                // Swiped left -> go to next week
                                onWeekChanged(currentWeekStart.plusWeeks(1))
                            }
                        }
                        dragOffset = 0f // Reset offset
                    },
                    onDragCancel = { dragOffset = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragOffset += dragAmount
                    }
                )
            },
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        weekDates.forEach { date ->
            val moodForDate = moodEntries.find { it.date == date }
            CalendarDateItem(
                date = date,
                isToday = date == today,
                moodEntry = moodForDate,
                onClick = { onDateSelected(date) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * A card prompting the user to start an AI depression checkup.
 */
@Composable
private fun DepressionCheckCard(onNavigateToCamera: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Card Title
            Text(
                "Brief Depression Checkup",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            // Info section with icon
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Get an AI-based mood analysis.",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Use your camera to check your facial expression.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        lineHeight = 16.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Camera",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            // Action Button
            Button(
                onClick = onNavigateToCamera,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Start Checkup", fontSize = 16.sp)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
            // Result placeholder area
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Assessment,
                        contentDescription = "Result",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Analysis Result", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "Your mood analysis will appear here. The AI will analyze your facial expressions to provide insights about your emotional state.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp),
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

/**
 * Displays a single user activity metric with a progress bar.
 */
@Composable
private fun ActivityCard(
    activity: ActivityMetric,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick), // Made clickable
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = activity.color.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = activity.icon,
                    contentDescription = activity.title,
                    tint = activity.color,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = activity.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Details",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = activity.currentValue,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = activity.color
                    )
                    Text(
                        text = activity.targetValue,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                // Progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(activity.color.copy(alpha = 0.2f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(activity.progress)
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        activity.color.copy(alpha = 0.8f),
                                        activity.color
                                    )
                                ),
                                shape = RoundedCornerShape(4.dp)
                            )
                    )
                }
            }
        }
    }
}

/**
 * A popup dialog showing details for a selected mood entry.
 */
@Composable
private fun MoodDialog(
    date: LocalDate,
    moodEntry: MoodEntry?,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "${date.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${date.dayOfMonth}, ${date.year}",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                if (moodEntry != null) {
                    // Display recorded mood
                    Text(text = getMoodEmoji(moodEntry.mood), fontSize = 64.sp)
                    Text(
                        text = getMoodText(moodEntry.mood),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = getMoodColor(moodEntry.mood)
                    )
                    if (moodEntry.note.isNotEmpty()) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                        )
                        Text(
                            text = moodEntry.note,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    // Display placeholder for no entry
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.EventNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = "No mood recorded",
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "Track your daily mood to see patterns over time",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        textAlign = TextAlign.Center
                    )
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Close")
                }
            }
        }
    }
}

/*================================== Helper Functions ================================== */

/**
 * Returns an emoji string based on mood score (1-5).
 */
private fun getMoodEmoji(mood: Int): String {
    return when (mood) {
        1 -> "😢"
        2 -> "😔"
        3 -> "😐"
        4 -> "😊"
        5 -> "😄"
        else -> "😐"
    }
}

/**
 * Returns a descriptive text for a mood score.
 */
private fun getMoodText(mood: Int): String {
    return when (mood) {
        1 -> "Very Sad"
        2 -> "Sad"
        3 -> "Neutral"
        4 -> "Happy"
        5 -> "Very Happy"
        else -> "Neutral"
    }
}

/**
 * Returns a color associated with a mood score.
 */
private fun getMoodColor(mood: Int): Color {
    return when (mood) {
        1 -> Color(0xFFE57373)
        2 -> Color(0xFFFFB74D)
        3 -> Color(0xFFFFD54F)
        4 -> Color(0xFF81C784)
        5 -> Color(0xFF4CAF93)
        else -> Color.Gray
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. @Composable: Marks a function as a reusable Compose UI component.
 *
 * 2. remember: Stores a value in memory during composition, survives recomposition.
 *
 * 3. derivedStateOf: Calculates a value from other states; only recalculates if inputs change.
 *
 * 4. LaunchedEffect(Unit): Runs a coroutine once when the composable first appears.
 *
 * 5. Animatable: A state holder for float/color values that can be animated.
 *
 * 6. AnimatedContent: Animates its content when a target state value changes.
 *
 * 7. pointerInput: A modifier to detect and handle low-level pointer gestures like drags.
 *
 * 8. org.threeten.bp: A backport of Java 8+ time APIs (LocalDate, etc.) for older Android versions.
 *
 * 9. TemporalAdjusters: Utility class for finding specific dates, e.g., "previous Monday".
 *
 * 10. ImageVector: Default format for icons in Compose (e.g., Icons.Default.Bedtime).
 */