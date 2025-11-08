package com.example.map_kelompok_b_uts.ui.sleep

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.map_kelompok_b_uts.data.model.DayOfWeek
import com.example.map_kelompok_b_uts.data.model.SleepSchedule
import kotlinx.coroutines.delay
import org.threeten.bp.*
import org.threeten.bp.format.DateTimeFormatter
import org.threeten.bp.format.TextStyle
import java.util.*

private data class ScheduleIndicators(
    val hasOneTime: Boolean,
    val hasRecurring: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepScheduleScreen(
    onBackClick: () -> Unit,
    onAddScheduleClick: () -> Unit,
    onStartSleepClick: (String) -> Unit,
    viewModel: SleepViewModel = viewModel()
) {
    val schedules by viewModel.sleepSchedules.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val notificationPreferences by viewModel.notificationPreferences.collectAsState()

    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var showDeleteConfirmation by remember { mutableStateOf<String?>(null) }
    var showNotificationSettings by remember { mutableStateOf(false) }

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
                    IconButton(onClick = { showNotificationSettings = true }) {
                        Icon(
                            imageVector = if (notificationPreferences.isEnabled)
                                Icons.Default.Notifications
                            else
                                Icons.Default.NotificationsOff,
                            contentDescription = "Notification Settings",
                            tint = if (notificationPreferences.isEnabled)
                                MaterialTheme.colorScheme.primary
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
                containerColor = MaterialTheme.colorScheme.primary,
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
                    schedules = schedules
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
                        onStartSleep = onStartSleepClick,
                        onDelete = { scheduleId -> showDeleteConfirmation = scheduleId }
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
    schedules: List<SleepSchedule>
) {
    val pageCount = Int.MAX_VALUE
    val initialPage = pageCount / 2
    val pagerState = rememberPagerState(initialPage = initialPage) { pageCount }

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
                    val scheduleIndicators = getScheduleIndicators(date, schedules)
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
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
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
            if (isSelected) {
                Spacer(modifier = Modifier.height(10.dp))
            } else {
                IndicatorSection(scheduleIndicators = scheduleIndicators)
            }
        }
    }
}

@Composable
private fun IndicatorSection(scheduleIndicators: ScheduleIndicators) {
    Row(
        modifier = Modifier
            .height(10.dp)
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (scheduleIndicators.hasOneTime) {
            IndicatorDot(color = MaterialTheme.colorScheme.secondary)
        }
        if (scheduleIndicators.hasRecurring) {
            IndicatorDot(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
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
    onStartSleep: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        items(schedules, key = { it.id }) { schedule ->
            ScheduleCard(
                schedule = schedule,
                selectedDate = selectedDate,
                onStartSleep = { onStartSleep(schedule.id) },
                onDelete = { onDelete(schedule.id) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleCard(
    schedule: SleepSchedule,
    selectedDate: LocalDate,
    onStartSleep: () -> Unit,
    onDelete: () -> Unit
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
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Bedtime, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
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
                            isExpired -> "Expired"
                            else -> calculateTimeUntil(scheduledDateTime, currentTime)
                        }
                        val statusColor = when {
                            !schedule.isEnabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            isExpired -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.primary
                        }

                        Text(
                            text = statusText,
                            fontSize = 11.sp,
                            color = statusColor
                        )
                    }
                }

                if (schedule.isEnabled && !isExpired) {
                    Button(
                        onClick = onStartSleep,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Text("Start", fontSize = 14.sp)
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

private fun getScheduleIndicators(date: LocalDate, schedules: List<SleepSchedule>): ScheduleIndicators {
    val hasOneTimeSchedule = schedules.any {
        !it.isRecurring && it.specificDate == date && it.isEnabled
    }

    val dayOfWeekInt = date.dayOfWeek.value
    val hasRecurringSchedule = schedules.any {
        it.isRecurring && it.recurringDays.contains(dayOfWeekInt) && it.isEnabled
    }

    return ScheduleIndicators(
        hasOneTime = hasOneTimeSchedule,
        hasRecurring = hasRecurringSchedule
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