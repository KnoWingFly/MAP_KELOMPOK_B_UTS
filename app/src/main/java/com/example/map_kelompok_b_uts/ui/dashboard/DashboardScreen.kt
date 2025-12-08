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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.map_kelompok_b_uts.data.repo.DetectionRepository
import com.example.map_kelompok_b_uts.detection.models.DetectionHistoryItem
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.threeten.bp.LocalDate
import org.threeten.bp.YearMonth
import org.threeten.bp.format.TextStyle
import org.threeten.bp.DayOfWeek
import org.threeten.bp.temporal.TemporalAdjusters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

data class MoodEntry(
    val date: LocalDate,
    val mood: Int,
    val note: String = ""
)

data class ActivityMetric(
    val icon: ImageVector,
    val title: String,
    val currentValue: String,
    val targetValue: String,
    val progress: Float,
    val color: Color,
    val navigationRoute: String? = null
)

@Composable
fun DashboardScreen(
    username: String,
    sleepScore: Int,
    hydrationPercentage: Int,
    onNavigateToCamera: () -> Unit = {},
    onNavigateToWellness: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val repository = remember { DetectionRepository(context) }
    val latestDetection by repository.historyFlow.map { it.firstOrNull() }.collectAsState(initial = null)

    val mainViewModel: com.example.map_kelompok_b_uts.ui.main.MainViewModel =
        androidx.lifecycle.viewmodel.compose.viewModel()
    val sleepHours by mainViewModel.sleepHours.collectAsState()
    val sleepTarget by mainViewModel.sleepTarget.collectAsState()
    val currentCups by mainViewModel.currentCups.collectAsState()
    val targetCups by mainViewModel.targetCups.collectAsState()
    val currentSteps by mainViewModel.currentSteps.collectAsState()
    val stepsGoal by mainViewModel.stepsGoal.collectAsState()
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

    val totalMl = (currentCups * 130).toInt()
    val targetMl = (targetCups * 130).toInt()
    val hydrationProgress = if (targetMl > 0) (totalMl.toFloat() / targetMl) else 0f
    val hydrationPercentDisplay = if (targetMl > 0) ((totalMl.toFloat() / targetMl) * 100).toInt() else 0

    val sleepProgress = if (sleepTarget > 0) (sleepHours / sleepTarget) else 0f

    val stepsProgress = if (stepsGoal > 0) (currentSteps.toFloat() / stepsGoal) else 0f
    val activities = listOf(
        ActivityMetric(
            icon = Icons.Default.LocalDrink,
            title = "Hydration",
            currentValue = "$hydrationPercentDisplay%",
            targetValue = "100%",
            progress = hydrationProgress.coerceIn(0f, 1f),
            color = Color(0xFF4FC3F7),
            navigationRoute = "wellness/hydration"
        ),
        ActivityMetric(
            icon = Icons.Default.Bedtime,
            title = "Sleep Quality",
            currentValue = "$sleepScore",
            targetValue = "100",
            progress = (sleepScore / 100f).coerceIn(0f, 1f),
            color = Color(0xFF9575CD),
            navigationRoute = "wellness/sleep"
        ),
        ActivityMetric(
            icon = Icons.AutoMirrored.Filled.DirectionsWalk,
            title = "Steps",
            currentValue = String.format("%,d steps", currentSteps),
            targetValue = String.format("%,d steps", stepsGoal),
            progress = stepsProgress.coerceIn(0f, 1f),
            color = Color(0xFF4CAF93),
            navigationRoute = "wellness/energy"
        )
    )
    DashboardScreenContent(
        username = username,
        sleepScore = sleepScore,
        hydrationPercentage = hydrationPercentage,
        moodEntries = moodEntries,
        activities = activities,
        latestDetection = latestDetection,
        onNavigateToCamera = onNavigateToCamera,
        onNavigateToWellness = onNavigateToWellness
    )
}

@Composable
private fun DashboardScreenContent(
    username: String,
    sleepScore: Int,
    hydrationPercentage: Int,
    moodEntries: List<MoodEntry>,
    activities: List<ActivityMetric>,
    latestDetection: DetectionHistoryItem?,
    onNavigateToCamera: () -> Unit,
    onNavigateToWellness: (String) -> Unit
) {
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var currentWeekStart by remember { mutableStateOf(LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))) }

    val selectedMood = selectedDate?.let { date ->
        moodEntries.find { it.date == date }
    }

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
            DashboardHeader(username = username)
            MentalHealthScoreCard(
                greeting = greeting,
                sleepScore = sleepScore,
                hydrationPercentage = hydrationPercentage
            )
            CalendarSection(
                currentMonth = currentMonth,
                currentWeekStart = currentWeekStart,
                moodEntries = moodEntries,
                onDateSelected = { selectedDate = it },
                onMonthChanged = { newMonth ->
                    currentMonth = newMonth
                    val firstDayOfMonth = newMonth.atDay(1)
                    currentWeekStart = firstDayOfMonth.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                },
                onWeekChanged = { newWeekStart ->
                    currentWeekStart = newWeekStart
                    val middleOfWeek = newWeekStart.plusDays(3)
                    currentMonth = YearMonth.of(middleOfWeek.year, middleOfWeek.month)
                }
            )
            DepressionCheckCard(
                latestDetection = latestDetection,
                onNavigateToCamera = onNavigateToCamera
            )

            Text(
                text = "Activities",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            activities.forEach { activity ->
                ActivityCard(
                    activity = activity,
                    onClick = {
                        activity.navigationRoute?.let { route ->
                            onNavigateToWellness(route)
                        }
                    }
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (selectedDate != null) {
        MoodDialog(
            date = selectedDate!!,
            moodEntry = selectedMood,
            onDismiss = { selectedDate = null }
        )
    }
}

@Composable
private fun DashboardHeader(username: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val displayInitials = if (username.isNotEmpty()) {
                username.take(2).uppercase()
            } else {
                "UN"
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = displayInitials,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = username.ifEmpty { "User" },
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
private fun MentalHealthScoreCard(
    greeting: String,
    sleepScore: Int,
    hydrationPercentage: Int
) {
    val sleepProgress = (sleepScore / 100f).coerceIn(0f, 1f)
    val hydrationProgress = (hydrationPercentage / 100f).coerceIn(0f, 1f)

    val animatedProgress1 = remember { Animatable(0f) }
    val animatedProgress2 = remember { Animatable(0f) }

    LaunchedEffect(sleepScore, hydrationPercentage) {
        launch {
            animatedProgress1.animateTo(
                targetValue = sleepProgress,
                animationSpec = tween(1000, easing = EaseOutCubic)
            )
        }
        launch {
            animatedProgress2.animateTo(
                targetValue = hydrationProgress,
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
                    icon = Icons.Default.Bedtime,
                    progress = animatedProgress1.value,
                    label = "$sleepScore",
                    color = Color(0xFF9575CD)
                )
                CircularProgressIndicator(
                    icon = Icons.Default.WaterDrop,
                    progress = animatedProgress2.value,
                    label = "$hydrationPercentage%",
                    color = Color(0xFF4FC3F7)
                )
            }
        }
    }
}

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
        Box(modifier = Modifier.clipToBounds()) {
            AnimatedContent(
                targetState = currentWeekStart,
                label = "Calendar Week Animation",
                transitionSpec = {
                    val slideDirection = if (targetState.isAfter(initialState))
                        AnimatedContentTransitionScope.SlideDirection.Left
                    else
                        AnimatedContentTransitionScope.SlideDirection.Right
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
        Text(
            text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(1),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (isToday)
                MaterialTheme.colorScheme.onPrimary
            else
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
        Text(
            text = moodEntry?.let { getMoodEmoji(it.mood) } ?: "·",
            fontSize = if (moodEntry != null) 20.sp else 16.sp,
            color = if (moodEntry == null)
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
            else
                Color.Unspecified
        )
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
    val threshold = 100f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(currentWeekStart) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (abs(dragOffset) > threshold) {
                            if (dragOffset > 0) {
                                onWeekChanged(currentWeekStart.minusWeeks(1))
                            } else {
                                onWeekChanged(currentWeekStart.plusWeeks(1))
                            }
                        }
                        dragOffset = 0f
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

@Composable
private fun DepressionCheckCard(
    latestDetection: DetectionHistoryItem?,
    onNavigateToCamera: () -> Unit
) {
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
            Text(
                "Brief Depression Checkup",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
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
            Button(
                onClick = onNavigateToCamera,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Start Checkup", fontSize = 16.sp)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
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

                if (latestDetection != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = latestDetection.imageUri,
                                contentDescription = "Latest detection",
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = latestDetection.result,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "Confidence",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        )
                                        Text(
                                            text = "${(latestDetection.confidence * 100).toInt()}%",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "Date",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        )
                                        Text(
                                            text = formatTimestamp(latestDetection.timestamp),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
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
}

@Composable
private fun ActivityCard(
    activity: ActivityMetric,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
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

private fun formatTimestamp(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}