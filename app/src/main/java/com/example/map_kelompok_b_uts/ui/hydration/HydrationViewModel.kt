package com.example.map_kelompok_b_uts.ui.hydration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.map_kelompok_b_uts.data.model.*
import com.example.map_kelompok_b_uts.data.repository.HydrationRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class HydrationViewModel : ViewModel() {

    private val repository = HydrationRepository()

    private val _hydrationData = MutableStateFlow(createInitialData())
    val hydrationData: StateFlow<HydrationData> = _hydrationData.asStateFlow()

    private val _weeklyChallenges = MutableStateFlow<List<WeeklyChallenge>>(emptyList())
    val weeklyChallenges: StateFlow<List<WeeklyChallenge>> = _weeklyChallenges.asStateFlow()

    private val _weeklyProgress = MutableStateFlow(0)
    val weeklyProgress: StateFlow<Int> = _weeklyProgress.asStateFlow()

    private val _hourlyData = MutableStateFlow<List<HourlyIntake>>(emptyList())
    val hourlyData: StateFlow<List<HourlyIntake>> = _hourlyData.asStateFlow()

    private val _isAnimating = MutableStateFlow(false)
    val isAnimating: StateFlow<Boolean> = _isAnimating.asStateFlow()

    private var targetCups = 15.5f

    init {
        loadInitialData()
        observeTodaySessions()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            try {
                val settings = repository.getOrCreateHydrationSettings()
                targetCups = settings.targetCups

                _hydrationData.value = _hydrationData.value.copy(
                    targetCups = targetCups
                )

                calculateWeeklyStats()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun observeTodaySessions() {
        viewModelScope.launch {
            repository.observeTodaySessions()
                .catch { e ->
                    e.printStackTrace()
                }
                .collect { sessions ->
                    updateDataFromSessions(sessions)
                }
        }
    }

    private fun updateDataFromSessions(sessions: List<HydrationSession>) {
        val totalCups = sessions.sumOf { it.cupsAdded.toDouble() }.toFloat()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val currentDate = dateFormat.format(Date())

        _hydrationData.value = HydrationData(
            date = currentDate,
            currentCups = totalCups,
            targetCups = targetCups,
            sessions = sessions.sortedBy { it.timestamp }
        )

        updateHourlyDataFromSessions(sessions)
    }

    private fun updateHourlyDataFromSessions(sessions: List<HydrationSession>) {
        val hourlyMap = mutableMapOf<Int, Float>()

        sessions.forEach { session ->
            hourlyMap[session.hour] = (hourlyMap[session.hour] ?: 0f) + session.cupsAdded
        }

        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val hourlyList = (0..currentHour).map { hour ->
            HourlyIntake(hour, hourlyMap[hour] ?: 0f)
        }

        _hourlyData.value = hourlyList
    }

    fun addWater(cups: Float) {
        viewModelScope.launch {
            try {
                _isAnimating.value = true

                val calendar = Calendar.getInstance()
                val hour = calendar.get(Calendar.HOUR_OF_DAY)

                val newSession = HydrationSession(
                    timestamp = System.currentTimeMillis(),
                    cupsAdded = cups,
                    hour = hour
                )

                repository.addHydrationSession(newSession)

                delay(500)
                _isAnimating.value = false

                calculateWeeklyStats()
            } catch (e: Exception) {
                e.printStackTrace()
                _isAnimating.value = false
            }
        }
    }

    private suspend fun calculateWeeklyStats() {
        try {
            val calendar = Calendar.getInstance()

            val currentWeekEnd = calendar.time
            calendar.set(Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek)
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            val currentWeekStart = calendar.time

            calendar.add(Calendar.DAY_OF_YEAR, -7)
            val lastWeekStart = calendar.time
            calendar.add(Calendar.DAY_OF_YEAR, 6)
            val lastWeekEnd = calendar.time

            val currentWeekCups = repository.getTotalCupsForWeek(currentWeekStart, currentWeekEnd)
            val lastWeekCups = repository.getTotalCupsForWeek(lastWeekStart, lastWeekEnd)

            val progressPercentage = if (lastWeekCups > 0) {
                val increase = currentWeekCups - lastWeekCups
                ((increase / lastWeekCups) * 100).toInt()
            } else if (currentWeekCups > 0) {
                100
            } else {
                0
            }

            _weeklyProgress.value = progressPercentage

            val currentWeekDays = calculateDaysMetTarget(currentWeekStart, currentWeekEnd)
            _weeklyChallenges.value = createWeeklyChallenges(currentWeekDays)

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun calculateDaysMetTarget(startDate: Date, endDate: Date): Int {
        val sessionsMap = repository.getSessionsForDateRange(startDate, endDate)
        return sessionsMap.count { (_, sessions) ->
            val totalCups = sessions.sumOf { it.cupsAdded.toDouble() }.toFloat()
            totalCups >= targetCups
        }
    }

    private fun createWeeklyChallenges(daysCompletedThisWeek: Int): List<WeeklyChallenge> {
        val challengeLevels = listOf("Beginner", "Easy", "Medium", "Hard")
        val requirements = mapOf(
            "Beginner" to 2,
            "Easy" to 3,
            "Medium" to 5,
            "Hard" to 7
        )

        return challengeLevels.map { level ->
            WeeklyChallenge(
                level = level,
                completed = daysCompletedThisWeek >= (requirements[level] ?: Int.MAX_VALUE)
            )
        }
    }

    private fun createInitialData(): HydrationData {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val currentDate = dateFormat.format(Date())

        return HydrationData(
            date = currentDate,
            currentCups = 0f,
            targetCups = 15.5f,
            sessions = emptyList()
        )
    }
}