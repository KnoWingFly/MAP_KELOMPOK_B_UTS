package com.example.map_kelompok_b_uts.ui.dashboard

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.map_kelompok_b_uts.data.model.SleepHistory
import com.example.map_kelompok_b_uts.data.repo.DetectionRepository
import com.example.map_kelompok_b_uts.data.repo.SleepRepository
import com.example.map_kelompok_b_uts.detection.models.DetectionHistoryItem
import kotlinx.coroutines.delay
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

/*================================== Dashboard Data Models ==================================*/

/** Represents a sleep entry for calendar display */
data class SleepEntry(
    val date: LocalDate,
    val score: Int,
    val hours: Float,
    val category: String
)

/** Represents an activity metric for dashboard cards */
data class ActivityMetric(
    val icon: ImageVector,
    val title: String,
    val currentValue: String,
    val targetValue: String,
    val progress: Float,
    val color: Color,
    val navigationRoute: String? = null
)

/*================================== Dashboard Screen ==================================*/

/** Main dashboard showing wellness metrics, calendar, and activity cards */
@Composable
fun DashboardScreen(
    username: String,
    sleepScore: Int,
    hydrationPercentage: Int,
    onNavigateToCamera: () -> Unit = {},
    onNavigateToWellness: (String) -> Unit = {},
    onNavigateToProfile: () -> Unit = {}
) {
    val context = LocalContext.current
    val repository = remember { DetectionRepository(context) }
    val sleepRepository = remember { SleepRepository() }
    val latestDetection by repository.historyFlow.map { it.firstOrNull() }.collectAsState(initial = null)

    val sleepHistoryResult by sleepRepository.getSleepHistory().collectAsState(initial = Result.success(emptyList()))
    val sleepHistory = sleepHistoryResult.getOrNull() ?: emptyList()

    val sleepEntries = remember(sleepHistory) {
        sleepHistory.map { history ->
            SleepEntry(
                date = history.endTime.toLocalDate(),
                score = history.score,
                hours = history.durationMinutes / 60f,
                category = history.category
            )
        }
    }

    val mainViewModel: com.example.map_kelompok_b_uts.ui.main.MainViewModel =
        androidx.lifecycle.viewmodel.compose.viewModel()
    val sleepHours by mainViewModel.sleepHours.collectAsState()
    val sleepTarget by mainViewModel.sleepTarget.collectAsState()
    val currentCups by mainViewModel.currentCups.collectAsState()
    val targetCups by mainViewModel.targetCups.collectAsState()
    val currentSteps by mainViewModel.currentSteps.collectAsState()
    val stepsGoal by mainViewModel.stepsGoal.collectAsState()
    val actualSleepScore by mainViewModel.sleepScore.collectAsState()

    val totalMl = (currentCups * 130).toInt()
    val targetMl = (targetCups * 130).toInt()
    val hydrationProgress = if (targetMl > 0) (totalMl.toFloat() / targetMl) else 0f
    val hydrationPercentDisplay = if (targetMl > 0) ((totalMl.toFloat() / targetMl) * 100).toInt().coerceAtMost(100) else 0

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
            currentValue = "$actualSleepScore",
            targetValue = "100",
            progress = (actualSleepScore / 100f).coerceIn(0f, 1f),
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
        sleepScore = actualSleepScore,
        hydrationPercentage = hydrationPercentage,
        sleepEntries = sleepEntries,
        activities = activities,
        latestDetection = latestDetection,
        onNavigateToCamera = onNavigateToCamera,
        onNavigateToWellness = onNavigateToWellness,
        onNavigateToProfile = onNavigateToProfile
    )
}

@Composable
private fun DashboardScreenContent(
    username: String,
    sleepScore: Int,
    hydrationPercentage: Int,
    sleepEntries: List<SleepEntry>,
    activities: List<ActivityMetric>,
    latestDetection: DetectionHistoryItem?,
    onNavigateToCamera: () -> Unit,
    onNavigateToWellness: (String) -> Unit,
    onNavigateToProfile: () -> Unit
) {
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var currentWeekStart by remember { mutableStateOf(LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))) }

    val selectedSleep = selectedDate?.let { date ->
        sleepEntries.find { it.date == date }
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

    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(100)
        isVisible = true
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
            AnimatedVisibility(
                visible = isVisible,
                enter = fadeIn(animationSpec = tween(500)) + slideInVertically(
                    initialOffsetY = { -50 },
                    animationSpec = tween(500, easing = EaseOutCubic)
                )
            ) {
                DashboardHeader(
                    username = username,
                    onProfileClick = onNavigateToProfile
                )
            }

            AnimatedVisibility(
                visible = isVisible,
                enter = fadeIn(animationSpec = tween(500, delayMillis = 100)) + slideInVertically(
                    initialOffsetY = { 50 },
                    animationSpec = tween(500, delayMillis = 100, easing = EaseOutCubic)
                )
            ) {
                MentalHealthScoreCard(
                    greeting = greeting,
                    sleepScore = sleepScore,
                    hydrationPercentage = hydrationPercentage
                )
            }

            AnimatedVisibility(
                visible = isVisible,
                enter = fadeIn(animationSpec = tween(500, delayMillis = 200)) + slideInVertically(
                    initialOffsetY = { 50 },
                    animationSpec = tween(500, delayMillis = 200, easing = EaseOutCubic)
                )
            ) {
                CalendarSection(
                    currentMonth = currentMonth,
                    currentWeekStart = currentWeekStart,
                    sleepEntries = sleepEntries,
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
            }

            AnimatedVisibility(
                visible = isVisible,
                enter = fadeIn(animationSpec = tween(500, delayMillis = 300)) + slideInVertically(
                    initialOffsetY = { 50 },
                    animationSpec = tween(500, delayMillis = 300, easing = EaseOutCubic)
                )
            ) {
                DepressionCheckCard(
                    latestDetection = latestDetection,
                    onNavigateToCamera = onNavigateToCamera
                )
            }

            AnimatedVisibility(
                visible = isVisible,
                enter = fadeIn(animationSpec = tween(500, delayMillis = 400)) + slideInVertically(
                    initialOffsetY = { 50 },
                    animationSpec = tween(500, delayMillis = 400, easing = EaseOutCubic)
                )
            ) {
                Text(
                    text = "Activities",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            activities.forEachIndexed { index, activity ->
                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(animationSpec = tween(500, delayMillis = 500 + (index * 100))) + slideInHorizontally(
                        initialOffsetX = { 100 },
                        animationSpec = tween(500, delayMillis = 500 + (index * 100), easing = EaseOutCubic)
                    )
                ) {
                    ActivityCard(
                        activity = activity,
                        onClick = {
                            activity.navigationRoute?.let { route ->
                                onNavigateToWellness(route)
                            }
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (selectedDate != null) {
        SleepDialog(
            date = selectedDate!!,
            sleepEntry = selectedSleep,
            onDismiss = { selectedDate = null }
        )
    }
}

@Composable
private fun DashboardHeader(
    username: String,
    onProfileClick: () -> Unit = {}
) {
    val infiniteTransition = rememberInfiniteTransition(label = "header")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .clickable { onProfileClick() }
                .padding(8.dp),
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
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = glowAlpha),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Text(
                    text = displayInitials,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Column {
                Text(
                    text = username.ifEmpty { "User" },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Welcome back!",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
            }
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
                animationSpec = tween(1200, easing = EaseOutCubic)
            )
        }
        launch {
            animatedProgress2.animateTo(
                targetValue = hydrationProgress,
                animationSpec = tween(1200, delayMillis = 150, easing = EaseOutCubic)
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "glow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                        )
                    )
                )
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 20.dp)
            ) {
                val isCompact = maxWidth < 360.dp
                val indicatorSize = if (isCompact) 44.dp else 56.dp
                val indicatorSpacing = if (isCompact) 8.dp else 20.dp
                val textSize = if (isCompact) 16.sp else 20.sp
                val subtextSize = if (isCompact) 11.sp else 14.sp

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 8.dp)
                    ) {
                        Text(
                            text = greeting,
                            fontSize = textSize,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "How are you feeling today?",
                            fontSize = subtextSize,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(indicatorSpacing)) {
                        CircularProgressIndicator(
                            icon = Icons.Default.Bedtime,
                            progress = animatedProgress1.value,
                            label = "$sleepScore",
                            color = Color(0xFF9575CD),
                            glowAlpha = glowAlpha,
                            size = indicatorSize
                        )
                        CircularProgressIndicator(
                            icon = Icons.Default.WaterDrop,
                            progress = animatedProgress2.value,
                            label = "$hydrationPercentage%",
                            color = Color(0xFF4FC3F7),
                            glowAlpha = glowAlpha,
                            size = indicatorSize
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CircularProgressIndicator(
    icon: ImageVector,
    progress: Float,
    label: String,
    color: Color,
    glowAlpha: Float = 1f,
    size: androidx.compose.ui.unit.Dp = 56.dp
) {
    val iconSize = (size.value * 0.46f).dp
    val strokeWidth = (size.value * 0.09f).dp
    val labelSize = if (size < 52.dp) 11.sp else 13.sp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
            Box(
                modifier = Modifier
                    .size(size)
                    .graphicsLayer { alpha = glowAlpha }
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                color.copy(alpha = 0.2f),
                                Color.Transparent
                            )
                        ),
                        CircleShape
                    )
            )
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxSize(),
                color = color,
                strokeWidth = strokeWidth,
                trackColor = color.copy(alpha = 0.15f),
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(iconSize)
            )
        }
        Text(
            text = label,
            fontSize = labelSize,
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
    sleepEntries: List<SleepEntry>,
    onDateSelected: (LocalDate) -> Unit,
    onMonthChanged: (YearMonth) -> Unit,
    onWeekChanged: (LocalDate) -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "swipeHint")
    val swipeHintOffset by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "swipeOffset"
    )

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
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                color = Color(0xFF9575CD).copy(alpha = 0.15f),
                                shape = RoundedCornerShape(10.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.NightsStay,
                            contentDescription = null,
                            tint = Color(0xFF9575CD),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Sleep Tracker",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tap date for details",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        onClick = { onMonthChanged(currentMonth.minusMonths(1)) },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous Month",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    val monthText = "${currentMonth.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())} ${currentMonth.year}"
                    Text(
                        text = monthText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    Surface(
                        onClick = { onMonthChanged(currentMonth.plusMonths(1)) },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next Month",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { translationX = swipeHintOffset }
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Swipe to change week",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { translationX = -swipeHintOffset }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { day ->
                    Text(
                        text = day,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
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
                        sleepEntries = sleepEntries,
                        onDateSelected = onDateSelected,
                        onWeekChanged = onWeekChanged
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                SleepLegendItem(color = Color(0xFF4CAF93), label = "Excellent")
                SleepLegendItem(color = Color(0xFF81C784), label = "Good")
                SleepLegendItem(color = Color(0xFFF9A825), label = "Fair")
                SleepLegendItem(color = Color(0xFFE57373), label = "Poor")
            }
        }
    }
}

@Composable
private fun SleepLegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
    }
}


@Composable
private fun CalendarDateItem(
    date: LocalDate,
    isToday: Boolean,
    sleepEntry: SleepEntry?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "scale"
    )

    val moonColor = sleepEntry?.let { getSleepColor(it.score) } ?: Color.Gray.copy(alpha = 0.3f)

    Column(
        modifier = modifier
            .height(85.dp)
            .scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isToday) {
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surfaceVariant,
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
                        )
                    )
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceAround
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = if (isToday)
                MaterialTheme.colorScheme.onPrimary
            else
                MaterialTheme.colorScheme.onSurface
        )
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(
                    color = moonColor.copy(alpha = 0.2f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.NightsStay,
                contentDescription = null,
                tint = moonColor,
                modifier = Modifier.size(18.dp)
            )
        }
        if (sleepEntry != null) {
            Text(
                text = String.format("%.1fh", sleepEntry.hours),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = if (isToday)
                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                else
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        } else {
            Text(
                text = "—",
                fontSize = 10.sp,
                color = if (isToday)
                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.4f)
                else
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
            )
        }
    }
}

@Composable
private fun CalendarWeekView(
    currentWeekStart: LocalDate,
    sleepEntries: List<SleepEntry>,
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
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        weekDates.forEach { date ->
            val sleepForDate = sleepEntries.find { it.date == date }
            CalendarDateItem(
                date = date,
                isToday = date == today,
                sleepEntry = sleepForDate,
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
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "cardScale"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .scale(cardScale),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        "Mental Health Check",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "AI-powered mood analysis",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Analyze your facial expression to get insights about your emotional state.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            lineHeight = 18.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
                                    )
                                )
                            ),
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Start Analysis", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
                if (latestDetection != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Assessment,
                                contentDescription = "Result",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Latest Result", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (latestDetection.localUri != null) {
                                    AsyncImage(
                                        model = latestDetection.localUri,
                                        contentDescription = "Latest detection",
                                        modifier = Modifier
                                            .size(70.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(70.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ImageNotSupported,
                                                contentDescription = "No image",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                "No image",
                                                fontSize = 8.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                            )
                                        }
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = latestDetection.result,
                                        fontSize = 16.sp,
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
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                            )
                                            Text(
                                                text = "${(latestDetection.confidence * 100).toInt()}%",
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "Date",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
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
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "scale"
    )

    val animatedProgress = remember { Animatable(0f) }
    LaunchedEffect(activity.progress) {
        animatedProgress.animateTo(
            targetValue = activity.progress,
            animationSpec = tween(1200, easing = EaseOutCubic)
        )
    }

    val progressPercent = (activity.progress * 100).toInt().coerceIn(0, 100)
    val statusText = when {
        progressPercent >= 100 -> "Completed!"
        progressPercent >= 75 -> "Almost there"
        progressPercent >= 50 -> "Good progress"
        progressPercent >= 25 -> "Keep going"
        else -> "Just started"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            activity.color.copy(alpha = 0.2f)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.98f)
                        )
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(120.dp)
                    .graphicsLayer { 
                        translationX = 40f
                        translationY = -40f
                    }
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                activity.color.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        ),
                        CircleShape
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(64.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        progress = { animatedProgress.value },
                        modifier = Modifier.size(64.dp),
                        color = activity.color,
                        strokeWidth = 5.dp,
                        trackColor = activity.color.copy(alpha = 0.12f)
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        activity.color.copy(alpha = 0.15f),
                                        activity.color.copy(alpha = 0.05f)
                                    )
                                ),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = activity.icon,
                            contentDescription = activity.title,
                            tint = activity.color,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = activity.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = activity.color.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = statusText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = activity.color,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = activity.currentValue,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = activity.color
                        )
                        Text(
                            text = "/ ${activity.targetValue}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(activity.color.copy(alpha = 0.1f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedProgress.value)
                                .background(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            activity.color.copy(alpha = 0.6f),
                                            activity.color
                                        )
                                    ),
                                    shape = RoundedCornerShape(3.dp)
                                )
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "View Details",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}


@Composable
private fun SleepDialog(
    date: LocalDate,
    sleepEntry: SleepEntry?,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "${date.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${date.dayOfMonth}, ${date.year}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (sleepEntry != null) {
                    val sleepColor = getSleepColor(sleepEntry.score)
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        sleepColor.copy(alpha = 0.2f),
                                        Color.Transparent
                                    )
                                ),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .background(
                                    color = sleepColor.copy(alpha = 0.15f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${sleepEntry.score}",
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = sleepColor
                                )
                                Text(
                                    text = "Score",
                                    fontSize = 11.sp,
                                    color = sleepColor.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                    Text(
                        text = sleepEntry.category,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = sleepColor
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = Color(0xFF9575CD),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = String.format("%.1f hours", sleepEntry.hours),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Duration",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.NightsStay,
                                contentDescription = null,
                                tint = sleepColor,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${sleepEntry.score}/100",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Quality",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .background(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.NightsStay,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    Text(
                        text = "No sleep data recorded",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "Start a sleep session to track your rest",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        textAlign = TextAlign.Center
                    )
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Close", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun getSleepColor(score: Int): Color {
    return when {
        score >= 85 -> Color(0xFF4CAF93)
        score >= 70 -> Color(0xFF81C784)
        score >= 50 -> Color(0xFFF9A825) // Darker amber for better visibility in light mode
        score >= 30 -> Color(0xFFFF8F00) // Darker orange
        else -> Color(0xFFE57373)
    }
}

private fun formatTimestamp(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}