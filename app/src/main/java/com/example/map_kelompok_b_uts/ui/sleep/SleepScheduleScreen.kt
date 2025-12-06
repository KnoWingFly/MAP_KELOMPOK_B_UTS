package com.example.map_kelompok_b_uts.ui.sleep

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.map_kelompok_b_uts.data.model.DayOfWeek
import com.example.map_kelompok_b_uts.data.model.SleepHistory
import com.example.map_kelompok_b_uts.data.model.SleepSchedule
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.threeten.bp.*
import org.threeten.bp.format.DateTimeFormatter
import org.threeten.bp.format.TextStyle
import org.threeten.bp.temporal.ChronoUnit
import java.util.*

private data class ScheduleIndicators(
    val hasOneTime: Boolean,
    val hasRecurring: Boolean,
    val hasCompletedSession: Boolean,
    val hasFailedSession: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepScheduleScreen(
    onBackClick: () -> Unit,
    onAddScheduleClick: () -> Unit,
    onStartSleepClick: (String) -> Unit,
    onViewResults: (SleepHistory) -> Unit,
    viewModel: SleepViewModel = viewModel()
) {
    val schedules by viewModel.sleepSchedules.collectAsState()
    val sleepHistory by viewModel.sleepHistory.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val notificationPreferences by viewModel.notificationPreferences.collectAsState()

    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var showDeleteConfirmation by remember { mutableStateOf<String?>(null) }
    var showNotificationSettings by remember { mutableStateOf(false) }
    var showCalendarPicker by remember { mutableStateOf(false) }

    val filteredSchedules by remember(selectedDate, schedules) {
        derivedStateOf {
            schedules.filter { schedule ->
                if (schedule.isEnabled) {
                    if (schedule.isRecurring) {
                        val dayOfWeekInt = selectedDate.dayOfWeek.value
                        schedule.recurringDays.contains(dayOfWeekInt)
                    } else {
                        schedule.specificDate == selectedDate
                    }
                } else {
                    false
                }
            }.sortedBy { it.sleepFrom }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sleep Schedule", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showCalendarPicker = true }) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = "Calendar Picker",
                            tint = Color(0xFF4DB6AC)
                        )
                    }
                    IconButton(onClick = { showNotificationSettings = true }) {
                        Icon(
                            imageVector = if (notificationPreferences.isEnabled)
                                Icons.Default.Notifications
                            else
                                Icons.Default.NotificationsOff,
                            contentDescription = "Notification Settings",
                            tint = if (notificationPreferences.isEnabled)
                                Color(0xFF4DB6AC)
                            else
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddScheduleClick,
                containerColor = Color(0xFF4DB6AC),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Schedule", tint = Color.White)
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                DateSelectorSection(
                    selectedDate = selectedDate,
                    onDateChange = { selectedDate = it },
                    schedules = schedules,
                    sleepHistory = sleepHistory
                )

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Schedule for ${formatDateShort(selectedDate)}",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                if (isLoading && schedules.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (filteredSchedules.isEmpty()) {
                    EmptyScheduleState(hasSchedulesOverall = schedules.isNotEmpty())
                } else {
                    ScheduleList(
                        schedules = filteredSchedules,
                        selectedDate = selectedDate,
                        sleepHistory = sleepHistory,
                        onStartSleep = onStartSleepClick,
                        onViewResults = onViewResults,
                        onDelete = { scheduleId -> showDeleteConfirmation = scheduleId },
                        viewModel = viewModel
                    )
                }
            }

            errorMessage?.let { message ->
                Snackbar(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    action = {
                        TextButton(onClick = { viewModel.clearError() }) {
                            Text("Dismiss")
                        }
                    }
                ) {
                    Text(message)
                }
            }
        }
    }

    if (showNotificationSettings) {
        NotificationSettingsDialog(
            currentPreferences = notificationPreferences,
            onDismiss = { showNotificationSettings = false },
            onSave = { preferences ->
                viewModel.updateNotificationPreferences(preferences)
            }
        )
    }

    if (showCalendarPicker) {
        CalendarPickerDialog(
            selectedDate = selectedDate,
            schedules = schedules,
            sleepHistory = sleepHistory,
            onDateSelected = { date ->
                selectedDate = date
            },
            onDismiss = { showCalendarPicker = false }
        )
    }

    showDeleteConfirmation?.let { scheduleId ->
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = null },
            title = { Text("Delete Schedule") },
            text = { Text("Are you sure you want to delete this sleep schedule?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteSchedule(scheduleId)
                        showDeleteConfirmation = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DateSelectorSection(
    selectedDate: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    schedules: List<SleepSchedule>,
    sleepHistory: List<SleepHistory> = emptyList()
) {
    val pageCount = Int.MAX_VALUE
    val initialPage = pageCount / 2
    val pagerState = rememberPagerState(initialPage = initialPage) { pageCount }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(selectedDate) {
        val currentWeekStart = LocalDate.now()
            .with(org.threeten.bp.DayOfWeek.MONDAY)
        val selectedWeekStart = selectedDate
            .with(org.threeten.bp.DayOfWeek.MONDAY)

        val weeksDiff = ChronoUnit.WEEKS.between(currentWeekStart, selectedWeekStart)
        val targetPage = initialPage + weeksDiff.toInt()

        if (targetPage != pagerState.currentPage) {
            coroutineScope.launch {
                pagerState.animateScrollToPage(targetPage)
            }
        }
    }

    Column {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val weekOffset = (page - initialPage).toLong()
            val weekStartDate = LocalDate.now()
                .with(org.threeten.bp.DayOfWeek.MONDAY)
                .plusWeeks(weekOffset)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (i in 0 until 7) {
                    val date = weekStartDate.plusDays(i.toLong())
                    val scheduleIndicators = getScheduleIndicators(date, schedules, sleepHistory)
                    Box(modifier = Modifier.weight(1f)) {
                        DateChip(
                            date = date,
                            isSelected = date == selectedDate,
                            onClick = { onDateChange(date) },
                            scheduleIndicators = scheduleIndicators
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DateChip(
    date: LocalDate,
    isSelected: Boolean,
    onClick: () -> Unit,
    scheduleIndicators: ScheduleIndicators
) {
    val dayOfWeek = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
    val dayOfMonth = date.dayOfMonth

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) Color(0xFF4DB6AC) else MaterialTheme.colorScheme.surface,
        shadowElevation = if (isSelected) 4.dp else 2.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = dayOfWeek,
                fontSize = 12.sp,
                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = dayOfMonth.toString(),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            IndicatorSection(
                scheduleIndicators = scheduleIndicators,
                isSelected = isSelected
            )
        }
    }
}

@Composable
private fun IndicatorSection(
    scheduleIndicators: ScheduleIndicators,
    isSelected: Boolean
) {
    Row(
        modifier = Modifier.height(10.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (scheduleIndicators.hasCompletedSession) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) Color.White else Color(0xFF4CAF50))
            )
        }
        if (scheduleIndicators.hasFailedSession) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) Color.White.copy(alpha = 0.9f) else Color(0xFFEF5350))
            )
        }
        if (scheduleIndicators.hasOneTime) {
            IndicatorDot(color = if (isSelected) Color.White else Color(0xFF4DB6AC))
        }
        if (scheduleIndicators.hasRecurring) {
            IndicatorDot(color = if (isSelected) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
        }
    }
}

@Composable
private fun IndicatorDot(color: Color) {
    Box(
        modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun ScheduleList(
    schedules: List<SleepSchedule>,
    selectedDate: LocalDate,
    sleepHistory: List<SleepHistory>,
    onStartSleep: (String) -> Unit,
    onViewResults: (SleepHistory) -> Unit,
    onDelete: (String) -> Unit,
    viewModel: SleepViewModel
) {
    val sessionsOnDate = sleepHistory.filter { it.startTime.toLocalDate() == selectedDate }
    val scheduleIds = schedules.map { it.id }.toSet()
    val orphanedSessions = sessionsOnDate.filter { it.scheduleId == null || !scheduleIds.contains(it.scheduleId) }
    
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        items(schedules, key = { it.id }) { schedule ->
            val scheduleHistory = sleepHistory.filter { it.scheduleId == schedule.id }
            ScheduleCard(
                schedule = schedule,
                selectedDate = selectedDate,
                completedSessions = scheduleHistory,
                onStartSleep = { onStartSleep(schedule.id) },
                onViewResults = onViewResults,
                onDelete = { onDelete(schedule.id) },
                canStartSession = viewModel.canStartSession(selectedDate)
            )
        }
        
        items(orphanedSessions, key = { it.id }) { session ->
            OrphanedHistoryCard(
                session = session,
                onClick = { onViewResults(session) }
            )
        }
    }
}

@Composable
private fun OrphanedHistoryCard(
    session: SleepHistory,
    onClick: () -> Unit
) {
    val statusColor = when (session.status) {
        "COMPLETED" -> Color(0xFFFFA726)
        "EXPIRED" -> Color(0xFFEF5350)
        "CANCELED" -> Color(0xFFEF5350)
        else -> Color(0xFFFFA726)
    }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = statusColor.copy(alpha = 0.25f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (session.status == "COMPLETED") Icons.Default.CheckCircle else Icons.Default.Cancel,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(28.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    val hours = session.durationMinutes / 60
                    val minutes = session.durationMinutes % 60
                    Text(
                        text = "${hours}h ${minutes}m sleep",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Score: ${session.score} | ${session.category}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "(Schedule deleted)",
                        fontSize = 11.sp,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }

            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = statusColor
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Result",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleCard(
    schedule: SleepSchedule,
    selectedDate: LocalDate,
    completedSessions: List<SleepHistory>,
    onStartSleep: () -> Unit,
    onViewResults: (SleepHistory) -> Unit,
    onDelete: () -> Unit,
    canStartSession: Boolean
) {
    var currentTime by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = LocalDateTime.now()
            delay(60000)
        }
    }

    val scheduledDateTime = LocalDateTime.of(selectedDate, schedule.sleepFrom)
    val isExpired = currentTime.isAfter(scheduledDateTime)

    val sessionsForThisDate = completedSessions.filter {
        it.startTime.toLocalDate() == selectedDate
    }
    val latestSession = sessionsForThisDate.maxByOrNull { it.startTime }

    val dismissState = rememberSwipeToDismissBoxState()
    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
            onDelete()
            dismissState.snapTo(SwipeToDismissBoxValue.Settled)
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.error, RoundedCornerShape(16.dp))
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(Icons.Default.Delete, "Delete", tint = Color.White, modifier = Modifier.size(24.dp))
            }
        },
        enableDismissFromStartToEnd = false
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF4DB6AC).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Bedtime, null, tint = Color(0xFF4DB6AC), modifier = Modifier.size(24.dp))
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(formatTime(schedule.sleepFrom), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Text(" - ", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                            Text(formatTime(schedule.sleepTo), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        val recurrenceText = if (schedule.isRecurring) {
                            formatRecurringDays(schedule.recurringDays)
                        } else {
                            schedule.specificDate?.let { formatDateShort(it) } ?: "One-time"
                        }
                        Text(recurrenceText, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))

                        Spacer(modifier = Modifier.height(2.dp))

                        val statusText = when {
                            !schedule.isEnabled -> "Disabled"
                            latestSession != null -> {
                                val hours = latestSession.durationMinutes / 60
                                val minutes = latestSession.durationMinutes % 60
                                "${latestSession.score} | ${latestSession.category} | ${hours}h ${minutes}m"
                            }
                            isExpired -> "Expired"
                            else -> calculateTimeUntil(scheduledDateTime, currentTime)
                        }
                        val statusColor = when {
                            !schedule.isEnabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            latestSession != null -> Color(0xFF4CAF50)
                            isExpired -> MaterialTheme.colorScheme.error
                            else -> Color(0xFF4DB6AC)
                        }

                        Text(
                            text = statusText,
                            fontSize = 11.sp,
                            color = statusColor,
                            fontWeight = if (latestSession != null) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }

                when {
                    latestSession != null && schedule.isEnabled -> {
                        Button(
                            onClick = { onViewResults(latestSession) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF4DB6AC)
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            Text("Result", fontSize = 14.sp, color = Color.White)
                        }
                    }
                    schedule.isEnabled && canStartSession && !isExpired && sessionsForThisDate.isEmpty() -> {
                        Button(
                            onClick = onStartSleep,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF4DB6AC)
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            Text("Start", fontSize = 14.sp, color = Color.White)
                        }
                    }
                    schedule.isEnabled && !canStartSession && !isExpired && sessionsForThisDate.isEmpty() -> {
                        OutlinedButton(
                            onClick = {},
                            enabled = false,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            Text("Future", fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}



@Composable
private fun EmptyScheduleState(hasSchedulesOverall: Boolean) {
    val title = if (hasSchedulesOverall) "No Schedule For This Day" else "No Sleep Schedules"
    val subtitle = if (hasSchedulesOverall) "Select another date to view its schedule." else "Tap + to add your first sleep schedule"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.Bedtime,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(8.dp))
            Text(subtitle, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
        }
    }
}

private fun getScheduleIndicators(
    date: LocalDate,
    schedules: List<SleepSchedule>,
    sleepHistory: List<SleepHistory>
): ScheduleIndicators {
    val hasOneTimeSchedule = schedules.any {
        !it.isRecurring && it.specificDate == date && it.isEnabled
    }

    val dayOfWeekInt = date.dayOfWeek.value
    val hasRecurringSchedule = schedules.any {
        it.isRecurring && it.recurringDays.contains(dayOfWeekInt) && it.isEnabled
    }

    val sessionsOnDate = sleepHistory.filter {
        it.startTime.toLocalDate() == date
    }

    val hasCompletedSession = sessionsOnDate.any { it.status == "COMPLETED" }
    val hasFailedSession = sessionsOnDate.any { it.status == "EXPIRED" || it.status == "CANCELED" }

    return ScheduleIndicators(
        hasOneTime = hasOneTimeSchedule,
        hasRecurring = hasRecurringSchedule,
        hasCompletedSession = hasCompletedSession,
        hasFailedSession = hasFailedSession
    )
}

private fun formatTime(time: LocalTime): String {
    return time.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.US))
}

private fun formatDateShort(date: LocalDate): String {
    return date.format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))
}

private fun formatRecurringDays(days: Set<Int>): String {
    if (days.size == 7) return "Everyday"
    if (days == setOf(1, 2, 3, 4, 5)) return "Weekdays"
    if (days == setOf(6, 7)) return "Weekends"
    return days.sorted().joinToString(", ") { DayOfWeek.fromDayNumber(it).shortName }
}

private fun calculateTimeUntil(
    scheduledDateTime: LocalDateTime,
    now: LocalDateTime
): String {
    val duration = Duration.between(now, scheduledDateTime)
    val hours = duration.toHours()
    val minutes = duration.toMinutes() % 60

    return when {
        hours > 0 -> "In ${hours}h ${minutes}m"
        minutes > 0 -> "In ${minutes}m"
        else -> "Starting now"
    }
}