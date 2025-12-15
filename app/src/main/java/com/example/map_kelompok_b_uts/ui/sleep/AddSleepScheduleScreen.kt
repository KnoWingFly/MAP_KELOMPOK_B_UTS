package com.example.map_kelompok_b_uts.ui.sleep

import android.annotation.SuppressLint
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.map_kelompok_b_uts.data.model.DayOfWeek
import com.example.map_kelompok_b_uts.data.model.SleepSchedule
import kotlinx.coroutines.launch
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
    var showOverlapDialog by remember { mutableStateOf(false) }
    var showNoDaysDialog by remember { mutableStateOf(false) }
    var isVisible by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val existingSchedules by viewModel.sleepSchedules.collectAsState()

    val sleepGreen = Color(0xFF4CAF93)

    LaunchedEffect(Unit) {
        isVisible = true
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = isVisible,
                enter = fadeIn(animationSpec = tween(500)) + slideInVertically(
                    initialOffsetY = { -50 },
                    animationSpec = tween(500, easing = EaseOutCubic)
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    sleepGreen.copy(alpha = 0.15f),
                                    Color.Transparent
                                )
                            )
                        )
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onBackClick) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back"
                                )
                            }
                            Text(
                                text = if (existingSchedule != null) "Edit Schedule" else "New Schedule",
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp
                            )
                            Spacer(modifier = Modifier.width(48.dp))
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp)
            ) {
                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(animationSpec = tween(500, delayMillis = 100)) + slideInVertically(
                        initialOffsetY = { 30 },
                        animationSpec = tween(500, delayMillis = 100, easing = EaseOutCubic)
                    )
                ) {
                    ScheduleTypeCard(
                        isRecurring = isRecurring,
                        onTypeChange = { isRecurring = it },
                        primaryColor = sleepGreen
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                AnimatedVisibility(
                    visible = !isRecurring && isVisible,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column {
                        DateSelectorCard(
                            selectedDate = selectedDate,
                            onClick = { showDatePicker = true },
                            primaryColor = sleepGreen
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }

                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(animationSpec = tween(500, delayMillis = 150)) + slideInVertically(
                        initialOffsetY = { 30 },
                        animationSpec = tween(500, delayMillis = 150, easing = EaseOutCubic)
                    )
                ) {
                    TimeSelectionCard(
                        sleepFromHour = sleepFromHour,
                        sleepFromMinute = sleepFromMinute,
                        sleepToHour = sleepToHour,
                        sleepToMinute = sleepToMinute,
                        onSleepFromClick = { showSleepFromPicker = true },
                        onSleepToClick = { showSleepToPicker = true },
                        primaryColor = sleepGreen
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                AnimatedVisibility(
                    visible = isRecurring && isVisible,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    DaySelectorCard(
                        selectedDays = selectedDays,
                        onDayToggle = { day ->
                            selectedDays = if (selectedDays.contains(day)) {
                                selectedDays - day
                            } else {
                                selectedDays + day
                            }
                        },
                        onPresetSelect = { preset ->
                            selectedDays = preset
                        },
                        primaryColor = sleepGreen
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))

                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(animationSpec = tween(500, delayMillis = 250)) + slideInVertically(
                        initialOffsetY = { 30 },
                        animationSpec = tween(500, delayMillis = 250, easing = EaseOutCubic)
                    )
                ) {
                    Button(
                        onClick = {
                            if (isRecurring && selectedDays.isEmpty()) {
                                showNoDaysDialog = true
                                return@Button
                            }

                            val newSchedule = SleepSchedule(
                                id = existingSchedule?.id ?: java.util.UUID.randomUUID().toString(),
                                sleepFrom = LocalTime.of(sleepFromHour, sleepFromMinute),
                                sleepTo = LocalTime.of(sleepToHour, sleepToMinute),
                                isEnabled = existingSchedule?.isEnabled ?: true,
                                isRecurring = isRecurring,
                                recurringDays = if (isRecurring) selectedDays else emptySet(),
                                specificDate = if (!isRecurring) selectedDate else null
                            )

                            val hasOverlap = if (existingSchedule == null) {
                                existingSchedules.any { existing ->
                                    if (existing.id == newSchedule.id) return@any false
                                    val daysOverlap = if (isRecurring && existing.isRecurring) {
                                        selectedDays.any { existing.recurringDays.contains(it) }
                                    } else if (!isRecurring && !existing.isRecurring) {
                                        existing.specificDate == selectedDate
                                    } else if (isRecurring && !existing.isRecurring) {
                                        existing.specificDate?.let { date ->
                                            selectedDays.contains(date.dayOfWeek.value)
                                        } ?: false
                                    } else {
                                        existing.recurringDays.contains(selectedDate.dayOfWeek.value)
                                    }

                                    if (daysOverlap) {
                                        val newFrom = LocalTime.of(sleepFromHour, sleepFromMinute)
                                        val newTo = LocalTime.of(sleepToHour, sleepToMinute)
                                        timesOverlap(newFrom, newTo, existing.sleepFrom, existing.sleepTo)
                                    } else {
                                        false
                                    }
                                }
                            } else {
                                false
                            }

                            if (hasOverlap) {
                                showOverlapDialog = true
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
                            .height(58.dp)
                            .shadow(12.dp, RoundedCornerShape(18.dp)),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = sleepGreen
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
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (existingSchedule != null) "Update Schedule" else "Create Schedule",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            errorMessage?.let { message ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Snackbar(
                        modifier = Modifier.padding(16.dp),
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        action = {
                            TextButton(onClick = { viewModel.clearError() }) {
                                Text("OK")
                            }
                        }
                    ) {
                        Text(message, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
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
        ScrollableTimePickerDialog(
            title = "Sleep From",
            initialHour = sleepFromHour,
            initialMinute = sleepFromMinute,
            primaryColor = sleepGreen,
            onTimeSelected = { hour, minute ->
                sleepFromHour = hour
                sleepFromMinute = minute
            },
            onDismiss = { showSleepFromPicker = false }
        )
    }

    if (showSleepToPicker) {
        ScrollableTimePickerDialog(
            title = "Wake Up",
            initialHour = sleepToHour,
            initialMinute = sleepToMinute,
            primaryColor = sleepGreen,
            onTimeSelected = { hour, minute ->
                sleepToHour = hour
                sleepToMinute = minute
            },
            onDismiss = { showSleepToPicker = false }
        )
    }

    if (showOverlapDialog) {
        AlertDialog(
            onDismissRequest = { showOverlapDialog = false },
            icon = {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF5350).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color(0xFFEF5350),
                        modifier = Modifier.size(28.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "Schedule Conflict",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "This schedule overlaps with an existing schedule on the same day(s). Please choose different times or days.",
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = { showOverlapDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = sleepGreen)
                ) {
                    Text("OK")
                }
            }
        )
    }

    if (showNoDaysDialog) {
        AlertDialog(
            onDismissRequest = { showNoDaysDialog = false },
            icon = {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFFB74D).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = Color(0xFFFFB74D),
                        modifier = Modifier.size(28.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "Select Days",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Please select at least one day for your recurring sleep schedule.",
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = { showNoDaysDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = sleepGreen)
                ) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
private fun ScheduleTypeCard(
    isRecurring: Boolean,
    onTypeChange: (Boolean) -> Unit,
    primaryColor: Color
) {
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Schedule Type",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier.padding(bottom = 12.dp, start = 4.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TypeToggleButton(
                    text = "Recurring",
                    icon = Icons.Default.Repeat,
                    isSelected = isRecurring,
                    onClick = { onTypeChange(true) },
                    primaryColor = primaryColor,
                    modifier = Modifier.weight(1f)
                )

                TypeToggleButton(
                    text = "One-time",
                    icon = Icons.Default.CalendarToday,
                    isSelected = !isRecurring,
                    onClick = { onTypeChange(false) },
                    primaryColor = primaryColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TypeToggleButton(
    text: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    primaryColor: Color,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.95f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "scale"
    )

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .scale(scale)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) primaryColor else Color.Transparent
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                fontSize = 14.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        }
    }
}

@Composable
private fun DateSelectorCard(
    selectedDate: LocalDate,
    onClick: () -> Unit,
    primaryColor: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            primaryColor.copy(alpha = 0.15f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(primaryColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "Sleep Date",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        text = formatDate(selectedDate),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
            )
        }
    }
}

@Composable
private fun TimeSelectionCard(
    sleepFromHour: Int,
    sleepFromMinute: Int,
    sleepToHour: Int,
    sleepToMinute: Int,
    onSleepFromClick: () -> Unit,
    onSleepToClick: () -> Unit,
    primaryColor: Color
) {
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Sleep Time",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier.padding(bottom = 16.dp, start = 4.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TimeDisplayBox(
                    label = "Bedtime",
                    hour = sleepFromHour,
                    minute = sleepFromMinute,
                    icon = Icons.Default.Bedtime,
                    onClick = onSleepFromClick,
                    primaryColor = primaryColor,
                    modifier = Modifier.weight(1f)
                )

                TimeDisplayBox(
                    label = "Wake Up",
                    hour = sleepToHour,
                    minute = sleepToMinute,
                    icon = Icons.Default.WbSunny,
                    onClick = onSleepToClick,
                    primaryColor = Color(0xFFFFA726),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TimeDisplayBox(
    label: String,
    hour: Int,
    minute: Int,
    icon: ImageVector,
    onClick: () -> Unit,
    primaryColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(90.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = primaryColor.copy(alpha = 0.1f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = label,
                    fontSize = 12.sp,
                    color = primaryColor,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = formatTimeDisplay(hour, minute),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (hour >= 12) "PM" else "AM",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
private fun DaySelectorCard(
    selectedDays: Set<Int>,
    onDayToggle: (Int) -> Unit,
    onPresetSelect: (Set<Int>) -> Unit,
    primaryColor: Color
) {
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Repeat On",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier.padding(bottom = 12.dp, start = 4.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    1 to "Mo", 2 to "Tu", 3 to "We", 4 to "Th", 5 to "Fr", 6 to "Sa", 7 to "Su"
                ).forEach { (day, label) ->
                    DayCircle(
                        label = label,
                        isSelected = selectedDays.contains(day),
                        onClick = { onDayToggle(day) },
                        primaryColor = primaryColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PresetChip(
                    text = "Everyday",
                    isSelected = selectedDays == setOf(1, 2, 3, 4, 5, 6, 7),
                    onClick = { onPresetSelect(setOf(1, 2, 3, 4, 5, 6, 7)) },
                    primaryColor = primaryColor,
                    modifier = Modifier.weight(1f)
                )
                PresetChip(
                    text = "Weekdays",
                    isSelected = selectedDays == setOf(1, 2, 3, 4, 5),
                    onClick = { onPresetSelect(setOf(1, 2, 3, 4, 5)) },
                    primaryColor = primaryColor,
                    modifier = Modifier.weight(1f)
                )
                PresetChip(
                    text = "Weekends",
                    isSelected = selectedDays == setOf(6, 7),
                    onClick = { onPresetSelect(setOf(6, 7)) },
                    primaryColor = primaryColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DayCircle(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    primaryColor: Color,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.1f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "scale"
    )

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .scale(scale)
            .clip(CircleShape)
            .background(
                if (isSelected) primaryColor
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
            .then(
                if (!isSelected) Modifier.border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                    shape = CircleShape
                ) else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun PresetChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    primaryColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(36.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) primaryColor.copy(alpha = 0.15f) else Color.Transparent,
        border = if (!isSelected) androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        ) else null
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isSelected) primaryColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
private fun ScrollableTimePickerDialog(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    primaryColor: Color,
    onTimeSelected: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedHour by remember { mutableIntStateOf(initialHour) }
    var selectedMinute by remember { mutableIntStateOf(initialMinute) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(primaryColor, primaryColor.copy(alpha = 0.8f))
                            )
                        )
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (title == "Wake Up") Icons.Default.WbSunny else Icons.Default.Bedtime,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = title,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ScrollableNumberPicker(
                        value = selectedHour,
                        range = 0..23,
                        onValueChange = { selectedHour = it },
                        primaryColor = primaryColor
                    )

                    Text(
                        text = ":",
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    ScrollableNumberPicker(
                        value = selectedMinute,
                        range = 0..59,
                        onValueChange = { selectedMinute = it },
                        primaryColor = primaryColor
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "${formatTimeDisplay(selectedHour, selectedMinute)} ${if (selectedHour >= 12) "PM" else "AM"}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = primaryColor
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Cancel", fontSize = 15.sp)
                    }

                    Button(
                        onClick = {
                            onTimeSelected(selectedHour, selectedMinute)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .shadow(6.dp, RoundedCornerShape(14.dp)),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Set", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScrollableNumberPicker(
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    primaryColor: Color
) {
    val items = range.toList()
    val itemHeight = 50.dp
    val itemHeightPx = with(androidx.compose.ui.platform.LocalDensity.current) { itemHeight.toPx() }
    val coroutineScope = rememberCoroutineScope()

    val initialIndex = items.indexOf(value).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)

    var selectedValue by remember { mutableIntStateOf(value) }

    LaunchedEffect(value) {
        if (value != selectedValue) {
            val index = items.indexOf(value).coerceAtLeast(0)
            listState.scrollToItem(index)
            selectedValue = value
        }
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (!listState.isScrollInProgress) {
            val firstVisibleIndex = listState.firstVisibleItemIndex
            val offset = listState.firstVisibleItemScrollOffset

            val centerIndex = if (offset > itemHeightPx / 2) {
                firstVisibleIndex + 1
            } else {
                firstVisibleIndex
            }

            val finalIndex = centerIndex.coerceIn(0, items.lastIndex)
            val newValue = items[finalIndex]

            if (newValue != selectedValue) {
                selectedValue = newValue
                onValueChange(newValue)
            }

            if (listState.firstVisibleItemIndex != finalIndex || listState.firstVisibleItemScrollOffset != 0) {
                listState.animateScrollToItem(finalIndex)
            }
        }
    }

    Box(
        modifier = Modifier
            .width(80.dp)
            .height(itemHeight * 3)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            flingBehavior = rememberSnapFlingBehavior(lazyListState = listState),
            contentPadding = PaddingValues(vertical = itemHeight)
        ) {
            items(items.size) { index ->
                val item = items[index]
                val isCentered = listState.firstVisibleItemIndex == index &&
                        listState.firstVisibleItemScrollOffset < itemHeightPx / 2

                val alpha by animateFloatAsState(
                    targetValue = if (isCentered) 1f else 0.35f,
                    label = "alpha"
                )
                val scale by animateFloatAsState(
                    targetValue = if (isCentered) 1.15f else 0.85f,
                    label = "scale"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight)
                        .graphicsLayer {
                            this.alpha = alpha
                            scaleX = scale
                            scaleY = scale
                        }
                        .clickable {
                            coroutineScope.launch {
                                listState.animateScrollToItem(index)
                            }
                            selectedValue = item
                            onValueChange(item)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.toString().padStart(2, '0'),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isCentered) primaryColor else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(itemHeight)
                .border(
                    width = 2.dp,
                    color = primaryColor.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(12.dp)
                )
        )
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
    val crosses1 = to1 < from1
    val crosses2 = to2 < from2

    return when {
        crosses1 && crosses2 -> true
        crosses1 -> from2 >= from1 || to2 <= to1 || to2 >= from1 || from2 <= to1
        crosses2 -> from1 >= from2 || to1 <= to2 || to1 >= from2 || from1 <= to2
        else -> from1 < to2 && from2 < to1
    }
}