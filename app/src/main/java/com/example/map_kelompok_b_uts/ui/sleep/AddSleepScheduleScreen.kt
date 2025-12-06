package com.example.map_kelompok_b_uts.ui.sleep

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.map_kelompok_b_uts.data.model.DayOfWeek
import com.example.map_kelompok_b_uts.data.model.SleepSchedule
import org.threeten.bp.LocalDate
import org.threeten.bp.LocalTime
import org.threeten.bp.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSleepScheduleScreen(
    onBackClick: () -> Unit,
    onScheduleCreated: (SleepSchedule) -> Unit,
    existingSchedule: SleepSchedule? = null,
    viewModel: SleepViewModel = viewModel()
) {
    var isRecurring by remember { mutableStateOf(existingSchedule?.isRecurring ?: true) }
    var selectedDate by remember { mutableStateOf(existingSchedule?.specificDate ?: LocalDate.now()) }
    var sleepFromHour by remember { mutableIntStateOf(existingSchedule?.sleepFrom?.hour ?: 22) }
    var sleepFromMinute by remember { mutableIntStateOf(existingSchedule?.sleepFrom?.minute ?: 0) }
    var sleepToHour by remember { mutableIntStateOf(existingSchedule?.sleepTo?.hour ?: 6) }
    var sleepToMinute by remember { mutableIntStateOf(existingSchedule?.sleepTo?.minute ?: 0) }
    var selectedDays by remember { mutableStateOf(existingSchedule?.recurringDays ?: emptySet()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showSleepFromPicker by remember { mutableStateOf(false) }
    var showSleepToPicker by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val existingSchedules by viewModel.sleepSchedules.collectAsState()

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (existingSchedule != null) "Edit Sleep Schedule" else "Add Sleep Schedule",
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                ScheduleTypeToggle(
                    isRecurring = isRecurring,
                    onTypeChange = { isRecurring = it }
                )

                Spacer(modifier = Modifier.height(24.dp))

                AnimatedVisibility(
                    visible = !isRecurring,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column {
                        DateSelector(
                            selectedDate = selectedDate,
                            onClick = { showDatePicker = true }
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }

                Text(
                    text = "Sleep Time",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TimeField(
                        label = "Sleep From",
                        hour = sleepFromHour,
                        minute = sleepFromMinute,
                        onClick = { showSleepFromPicker = true },
                        modifier = Modifier.weight(1f)
                    )

                    TimeField(
                        label = "Sleep To",
                        hour = sleepToHour,
                        minute = sleepToMinute,
                        onClick = { showSleepToPicker = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                AnimatedVisibility(
                    visible = isRecurring,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column {
                        Text(
                            text = "Auto Repeat",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        DaySelector(
                            selectedDays = selectedDays,
                            onDayToggle = { day ->
                                selectedDays = if (selectedDays.contains(day)) {
                                    selectedDays - day
                                } else {
                                    selectedDays + day
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                Button(
                    onClick = {
                        val newSchedule = SleepSchedule(
                            id = existingSchedule?.id ?: java.util.UUID.randomUUID().toString(),
                            sleepFrom = LocalTime.of(sleepFromHour, sleepFromMinute),
                            sleepTo = LocalTime.of(sleepToHour, sleepToMinute),
                            isEnabled = existingSchedule?.isEnabled ?: true,
                            isRecurring = isRecurring,
                            recurringDays = if (isRecurring) selectedDays else emptySet(),
                            specificDate = if (!isRecurring) selectedDate else null
                        )

                        // Check for overlapping schedules
                        val hasOverlap = if (existingSchedule == null) {
                            // Only check for overlaps when creating new schedule, not editing
                            existingSchedules.any { existing ->
                                // Skip if it's the same schedule (editing case)
                                if (existing.id == newSchedule.id) return@any false
                                
                                // Check if they share any days
                                val daysOverlap = if (isRecurring && existing.isRecurring) {
                                    selectedDays.any { existing.recurringDays.contains(it) }
                                } else if (!isRecurring && !existing.isRecurring) {
                                    existing.specificDate == selectedDate
                                } else if (isRecurring && !existing.isRecurring) {
                                    existing.specificDate?.let { date ->
                                        selectedDays.contains(date.dayOfWeek.value)
                                    } ?: false
                                } else {
                                    // !isRecurring && existing.isRecurring
                                    existing.recurringDays.contains(selectedDate.dayOfWeek.value)
                                }

                                // If days overlap, check if time ranges overlap
                                if (daysOverlap) {
                                    val newFrom = LocalTime.of(sleepFromHour, sleepFromMinute)
                                    val newTo = LocalTime.of(sleepToHour, sleepToMinute)
                                    
                                    // Check time overlap
                                    timesOverlap(newFrom, newTo, existing.sleepFrom, existing.sleepTo)
                                } else {
                                    false
                                }
                            }
                        } else {
                            false
                        }

                        if (hasOverlap) {
                            viewModel.setError("Cannot create schedule: time overlaps with an existing schedule on the same day(s)")
                        } else {
                            if (existingSchedule != null) {
                                viewModel.updateSchedule(newSchedule)
                            } else {
                                viewModel.addSchedule(newSchedule)
                            }
                            onScheduleCreated(newSchedule)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    enabled = !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = if (existingSchedule != null) "Update Sleep Schedule" else "Create Sleep Schedule",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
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

    if (showDatePicker) {
        DatePickerDialog(
            selectedDate = selectedDate,
            onDateSelected = { selectedDate = it },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showSleepFromPicker) {
        TimePickerDialog(
            title = "Sleep From",
            initialHour = sleepFromHour,
            initialMinute = sleepFromMinute,
            onTimeSelected = { hour, minute ->
                sleepFromHour = hour
                sleepFromMinute = minute
            },
            onDismiss = { showSleepFromPicker = false }
        )
    }

    if (showSleepToPicker) {
        TimePickerDialog(
            title = "Sleep To",
            initialHour = sleepToHour,
            initialMinute = sleepToMinute,
            onTimeSelected = { hour, minute ->
                sleepToHour = hour
                sleepToMinute = minute
            },
            onDismiss = { showSleepToPicker = false }
        )
    }
}

@Composable
private fun ScheduleTypeToggle(
    isRecurring: Boolean,
    onTypeChange: (Boolean) -> Unit
) {
    Column {
        Text(
            text = "Schedule Type",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ToggleButton(
                text = "Recurring",
                icon = Icons.Default.Repeat,
                isSelected = isRecurring,
                onClick = { onTypeChange(true) },
                modifier = Modifier.weight(1f)
            )

            ToggleButton(
                text = "One-time",
                icon = Icons.Default.CalendarToday,
                isSelected = !isRecurring,
                onClick = { onTypeChange(false) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ToggleButton(
    text: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = text,
                fontSize = 14.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
private fun DateSelector(
    selectedDate: LocalDate,
    onClick: () -> Unit
) {
    Column {
        Text(
            text = "Sleep Date",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = formatDate(selectedDate),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                )
            }
        }
    }
}

@Composable
private fun TimeField(
    label: String,
    hour: Int,
    minute: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = formatTimeDisplay(hour, minute),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = if (hour >= 12) "PM" else "AM",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun DaySelector(
    selectedDays: Set<Int>,
    onDayToggle: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DayButton(
                day = DayOfWeek.MONDAY,
                isSelected = selectedDays.contains(1),
                onToggle = { onDayToggle(1) },
                modifier = Modifier.weight(1f)
            )
            DayButton(
                day = DayOfWeek.TUESDAY,
                isSelected = selectedDays.contains(2),
                onToggle = { onDayToggle(2) },
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DayButton(
                day = DayOfWeek.WEDNESDAY,
                isSelected = selectedDays.contains(3),
                onToggle = { onDayToggle(3) },
                modifier = Modifier.weight(1f)
            )
            DayButton(
                day = DayOfWeek.THURSDAY,
                isSelected = selectedDays.contains(4),
                onToggle = { onDayToggle(4) },
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DayButton(
                day = DayOfWeek.FRIDAY,
                isSelected = selectedDays.contains(5),
                onToggle = { onDayToggle(5) },
                modifier = Modifier.weight(1f)
            )
            DayButton(
                day = DayOfWeek.SATURDAY,
                isSelected = selectedDays.contains(6),
                onToggle = { onDayToggle(6) },
                modifier = Modifier.weight(1f)
            )
        }

        DayButton(
            day = DayOfWeek.SUNDAY,
            isSelected = selectedDays.contains(7),
            onToggle = { onDayToggle(7) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun DayButton(
    day: DayOfWeek,
    isSelected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(56.dp)
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        border = if (!isSelected) {
            BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outline
            )
        } else null,
        shadowElevation = if (isSelected) 4.dp else 0.dp
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = day.fullName,
                fontSize = 15.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerDialog(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = selectedDate.atStartOfDay(
            org.threeten.bp.ZoneId.systemDefault()
        ).toInstant().toEpochMilli()
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val instant = org.threeten.bp.Instant.ofEpochMilli(millis)
                        val date = org.threeten.bp.LocalDateTime.ofInstant(
                            instant,
                            org.threeten.bp.ZoneId.systemDefault()
                        ).toLocalDate()
                        onDateSelected(date)
                    }
                    onDismiss()
                }
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

@Composable
private fun TimePickerDialog(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    onTimeSelected: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedHour by remember { mutableIntStateOf(initialHour) }
    var selectedMinute by remember { mutableIntStateOf(initialMinute) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Set your time",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.padding(bottom = 24.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TimePickerWheel(
                        value = selectedHour,
                        range = 0..23,
                        onValueChange = { selectedHour = it },
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = ":",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    TimePickerWheel(
                        value = selectedMinute,
                        range = 0..59,
                        onValueChange = { selectedMinute = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = formatTimeDisplay(selectedHour, selectedMinute),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onTimeSelected(selectedHour, selectedMinute)
                    onDismiss()
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun TimePickerWheel(
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconButton(
            onClick = {
                val newValue = if (value - 1 < range.first) range.last else value - 1
                onValueChange(newValue)
            }
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowUp,
                contentDescription = "Increase",
                tint = MaterialTheme.colorScheme.primary
            )
        }

        Surface(
            modifier = Modifier
                .width(80.dp)
                .height(60.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
        ) {
            Box(
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = value.toString().padStart(2, '0'),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        IconButton(
            onClick = {
                val newValue = if (value + 1 > range.last) range.first else value + 1
                onValueChange(newValue)
            }
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "Decrease",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private fun formatDate(date: LocalDate): String {
    val formatter = DateTimeFormatter.ofPattern("MMMM dd, yyyy")
    return date.format(formatter)
}

@SuppressLint("DefaultLocale")
private fun formatTimeDisplay(hour: Int, minute: Int): String {
    val displayHour = if (hour == 0) 12 else if (hour > 12) hour - 12 else hour
    return String.format("%02d:%02d", displayHour, minute)
}

private fun timesOverlap(from1: LocalTime, to1: LocalTime, from2: LocalTime, to2: LocalTime): Boolean {
    // Handle cases where sleep time crosses midnight
    val crosses1 = to1 < from1
    val crosses2 = to2 < from2
    
    return when {
        crosses1 && crosses2 -> {
            // Both cross midnight - they always overlap
            true
        }
        crosses1 -> {
            // Only first crosses midnight
            // Overlaps if from2 >= from1 OR to2 <= to1 OR to2 >= from1 OR from2 <= to1
            from2 >= from1 || to2 <= to1 || to2 >= from1 || from2 <= to1
        }
        crosses2 -> {
            // Only second crosses midnight
            from1 >= from2 || to1 <= to2 || to1 >= from2 || from1 <= to2
        }
        else -> {
            // Neither crosses midnight - standard overlap check
            from1 < to2 && from2 < to1
        }
    }
}