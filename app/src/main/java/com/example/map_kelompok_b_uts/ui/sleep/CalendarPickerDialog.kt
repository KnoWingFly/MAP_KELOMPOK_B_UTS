package com.example.map_kelompok_b_uts.ui.sleep

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.map_kelompok_b_uts.data.model.SleepHistory
import com.example.map_kelompok_b_uts.data.model.SleepSchedule
import org.threeten.bp.LocalDate
import org.threeten.bp.YearMonth
import org.threeten.bp.format.DateTimeFormatter
import java.util.*

/*================================== Calendar Picker Dialog ==================================*/

/** Month/year calendar dialog for selecting sleep schedule dates */
private data class CalendarScheduleIndicators(
    val hasOneTime: Boolean,
    val hasRecurring: Boolean,
    val hasCompletedSession: Boolean,
    val hasFailedSession: Boolean
)

@Composable
fun CalendarPickerDialog(
    selectedDate: LocalDate,
    schedules: List<SleepSchedule>,
    sleepHistory: List<SleepHistory> = emptyList(),
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    var currentMonth by remember { mutableStateOf(YearMonth.from(selectedDate)) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "Previous Month",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Next Month",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    for (day in listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")) {
                        Text(
                            text = day,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                CalendarGrid(
                    currentMonth = currentMonth,
                    selectedDate = selectedDate,
                    schedules = schedules,
                    sleepHistory = sleepHistory,
                    onDateClick = { date ->
                        onDateSelected(date)
                        onDismiss()
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = {
                        onDateSelected(LocalDate.now())
                        onDismiss()
                    }) {
                        Text("Today")
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarGrid(
    currentMonth: YearMonth,
    selectedDate: LocalDate,
    schedules: List<SleepSchedule>,
    sleepHistory: List<SleepHistory>,
    onDateClick: (LocalDate) -> Unit
) {
    val firstDayOfMonth = currentMonth.atDay(1)
    val daysInMonth = currentMonth.lengthOfMonth()

    val firstDayOfWeek = firstDayOfMonth.dayOfWeek.value
    val leadingEmptyDays = firstDayOfWeek - 1
    val totalCells = leadingEmptyDays + daysInMonth
    val rows = (totalCells + 6) / 7

    Column {
        for (week in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                for (dayOfWeek in 1..7) {
                    val dayIndex = week * 7 + dayOfWeek - leadingEmptyDays

                    if (dayIndex in 1..daysInMonth) {
                        val date = currentMonth.atDay(dayIndex)
                        val isSelected = date == selectedDate
                        val isToday = date == LocalDate.now()
                        val indicators = getScheduleIndicatorsForDate(date, schedules, sleepHistory)

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isSelected -> Color(0xFF4DB6AC)
                                            isToday -> MaterialTheme.colorScheme.primaryContainer
                                            else -> Color.Transparent
                                        }
                                    )
                                    .clickable { onDateClick(date) },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = dayIndex.toString(),
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = when {
                                            isSelected -> Color.White
                                            isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )

                                    Spacer(modifier = Modifier.height(2.dp))
                                    CalendarIndicators(
                                        indicators = indicators,
                                        isSelected = isSelected,
                                        isToday = isToday
                                    )
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarIndicators(
    indicators: CalendarScheduleIndicators,
    isSelected: Boolean,
    isToday: Boolean
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(8.dp)
    ) {
        if (indicators.hasCompletedSession) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) Color.White else Color(0xFF4CAF50))
            )
        }
        if (indicators.hasFailedSession) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) Color.White.copy(alpha = 0.9f) else Color(0xFFEF5350))
            )
        }
        if (indicators.hasOneTime) {
            CalendarIndicatorDot(
                color = if (isSelected) Color.White else Color(0xFF4DB6AC)
            )
        }
        if (indicators.hasRecurring) {
            CalendarIndicatorDot(
                color = when {
                    isSelected -> Color.White.copy(alpha = 0.7f)
                    isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                }
            )
        }
    }
}

@Composable
private fun CalendarIndicatorDot(color: Color) {
    Box(
        modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(color)
    )
}

private fun getScheduleIndicatorsForDate(
    date: LocalDate,
    schedules: List<SleepSchedule>,
    sleepHistory: List<SleepHistory>
): CalendarScheduleIndicators {
    val hasOneTimeSchedule = schedules.any { schedule ->
        !schedule.isRecurring &&
                schedule.specificDate == date &&
                schedule.isEnabled
    }

    val dayOfWeekInt = date.dayOfWeek.value
    val hasRecurringSchedule = schedules.any { schedule ->
        schedule.isRecurring &&
                schedule.recurringDays.contains(dayOfWeekInt) &&
                schedule.isEnabled
    }

    val sessionsOnDate = sleepHistory.filter {
        it.startTime.toLocalDate() == date
    }

    val hasCompletedSession = sessionsOnDate.any { it.status == "COMPLETED" }
    val hasFailedSession = sessionsOnDate.any { it.status == "EXPIRED" || it.status == "CANCELED" }

    return CalendarScheduleIndicators(
        hasOneTime = hasOneTimeSchedule,
        hasRecurring = hasRecurringSchedule,
        hasCompletedSession = hasCompletedSession,
        hasFailedSession = hasFailedSession
    )
}