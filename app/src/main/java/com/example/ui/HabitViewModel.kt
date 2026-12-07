package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.DefaultHabits
import com.example.data.HabitAchievementsSnapshot
import com.example.data.HabitItem
import com.example.data.TinyHabitRepository
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HabitWithStats(
    val habit: HabitItem,
    val completedCount: Int,
    val isCompletedToday: Boolean,
)

data class WeekDayStatus(
    val dayOfWeek: Int,
    val label: String,
    val isToday: Boolean,
    val isCompleted: Boolean,
)

data class DashboardUiState(
    val primaryHabits: List<HabitWithStats> = emptyList(),
    val quickHabits: List<HabitWithStats> = emptyList(),
    val allHabitsStats: List<HabitWithStats> = emptyList(),
    val completedPrimaryTodayCount: Int = 0,
    val totalPrimaryCount: Int = DefaultHabits.primaryHabits.size,
    val dailyProgressFraction: Float = 0f,
    val dailyProgressPercent: Int = 0,
    val todayCompletedSessions: Int = 0,
    val totalCompletedSessions: Int = 0,
    val totalFocusMinutes: Int = 0,
    val streakDays: Int = 0,
    val weekDays: List<WeekDayStatus> = emptyList(),
    val hasHiddenDefaults: Boolean = false,
)

data class TimerUiState(
    val activeHabit: HabitItem? = null,
    val totalSeconds: Int = HabitItem.DEFAULT_FOCUS_SECONDS,
    val remainingSeconds: Int = HabitItem.DEFAULT_FOCUS_SECONDS,
    val isRunning: Boolean = false,
) {
    val formattedTime: String
        get() {
            val minutes = remainingSeconds / 60
            val seconds = remainingSeconds % 60
            return String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }

    val progressFraction: Float
        get() {
            if (totalSeconds <= 0) return 0f
            return ((totalSeconds - remainingSeconds).toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
        }
}

sealed interface TimerNavigationEvent {
    data object CompletedAndClosed : TimerNavigationEvent
    data object EarlyEndedAndClosed : TimerNavigationEvent
}

class HabitViewModel(
    private val repository: TinyHabitRepository,
    private val tickDelayMs: Long = 1000L,
    private val calendarProvider: () -> Calendar = { Calendar.getInstance() },
) : ViewModel() {

    val dashboardUiState: StateFlow<DashboardUiState> =
        repository.achievementsFlow
            .map { snapshot -> buildDashboardState(snapshot) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = buildDashboardState(HabitAchievementsSnapshot()),
            )

    private val _timerUiState = MutableStateFlow(TimerUiState())
    val timerUiState: StateFlow<TimerUiState> = _timerUiState.asStateFlow()

    private val _navigationEvents = MutableSharedFlow<TimerNavigationEvent>(extraBufferCapacity = 4)
    val navigationEvents: SharedFlow<TimerNavigationEvent> = _navigationEvents.asSharedFlow()

    private var timerJob: Job? = null

    fun findHabitById(habitId: String): HabitItem? {
        val state = dashboardUiState.value
        return (state.primaryHabits + state.quickHabits)
            .map { it.habit }
            .firstOrNull { it.id == habitId }
            ?: (DefaultHabits.primaryHabits + DefaultHabits.quickHabits).firstOrNull { it.id == habitId }
    }

    fun startFocusTimer(habit: HabitItem) {
        timerJob?.cancel()
        val initialSeconds = habit.durationSeconds
        _timerUiState.value = TimerUiState(
            activeHabit = habit,
            totalSeconds = initialSeconds,
            remainingSeconds = initialSeconds,
            isRunning = true,
        )
        timerJob = viewModelScope.launch {
            var secondsLeft = initialSeconds
            while (secondsLeft > 0) {
                delay(tickDelayMs)
                secondsLeft -= 1
                _timerUiState.value = _timerUiState.value.copy(
                    remainingSeconds = secondsLeft,
                    isRunning = secondsLeft > 0,
                )
            }
            repository.recordHabitCompletion(habit.id)
            _navigationEvents.emit(TimerNavigationEvent.CompletedAndClosed)
        }
    }

    fun earlyEndTimer() {
        timerJob?.cancel()
        timerJob = null
        _timerUiState.value = TimerUiState(isRunning = false)
        viewModelScope.launch {
            _navigationEvents.emit(TimerNavigationEvent.EarlyEndedAndClosed)
        }
    }

    fun adjustHabitCount(habitId: String, delta: Int) {
        viewModelScope.launch {
            repository.adjustHabitCount(habitId, delta)
        }
    }

    fun updateHabitDuration(habitId: String, durationMinutes: Int) {
        viewModelScope.launch {
            repository.updateHabitDuration(habitId, durationMinutes)
        }
    }

    fun addCustomHabit(title: String, category: String, durationMinutes: Int = 10) {
        viewModelScope.launch {
            repository.addCustomHabit(title, category, durationMinutes)
        }
    }

    fun removeHabit(habitId: String) {
        viewModelScope.launch {
            repository.removeHabit(habitId)
        }
    }

    fun restoreDefaultHabits() {
        viewModelScope.launch {
            repository.restoreDefaultHabits()
        }
    }

    fun resetAllAchievements() {
        viewModelScope.launch {
            repository.resetAllAchievements()
        }
    }

    private fun buildDashboardState(snapshot: HabitAchievementsSnapshot): DashboardUiState {
        fun HabitItem.withPersistedDuration(): HabitItem {
            val savedSeconds = snapshot.habitDurationsSeconds[id]
            return if (savedSeconds != null && savedSeconds > 0) {
                copy(durationSeconds = savedSeconds)
            } else {
                this
            }
        }

        val primaryList = (DefaultHabits.primaryHabits + snapshot.customHabits)
            .filterNot { it.id in snapshot.hiddenHabitIds }
            .map { baseHabit ->
                val habit = baseHabit.withPersistedDuration()
                HabitWithStats(
                    habit = habit,
                    completedCount = snapshot.habitCounts[habit.id] ?: 0,
                    isCompletedToday = habit.id in snapshot.completedTodayIds,
                )
            }

        val quickList = DefaultHabits.quickHabits
            .filterNot { it.id in snapshot.hiddenHabitIds }
            .map { baseHabit ->
                val habit = baseHabit.withPersistedDuration()
                HabitWithStats(
                    habit = habit,
                    completedCount = snapshot.habitCounts[habit.id] ?: 0,
                    isCompletedToday = habit.id in snapshot.completedTodayIds,
                )
            }

        val allList = primaryList + quickList
        val completedPrimaryCount = primaryList.count { it.isCompletedToday }
        val totalPrimaryCount = primaryList.size.coerceAtLeast(1)
        val fraction = (completedPrimaryCount.toFloat() / totalPrimaryCount.toFloat()).coerceIn(0f, 1f)
        val percent = (fraction * 100f).toInt()
        val totalSessions = allList.sumOf { it.completedCount }
        val totalFocusMinutes = allList.sumOf { it.completedCount * it.habit.durationMinutes }

        val todayDayOfWeek = calendarProvider().get(Calendar.DAY_OF_WEEK)
        val weekOrderedDays = listOf(
            Calendar.SATURDAY to "السبت",
            Calendar.SUNDAY to "الأحد",
            Calendar.MONDAY to "الإثنين",
            Calendar.TUESDAY to "الثلاثاء",
            Calendar.WEDNESDAY to "الأربعاء",
            Calendar.THURSDAY to "الخميس",
            Calendar.FRIDAY to "الجمعة",
        ).map { (dayConst, label) ->
            WeekDayStatus(
                dayOfWeek = dayConst,
                label = label,
                isToday = dayConst == todayDayOfWeek,
                isCompleted = dayConst in snapshot.weekCompletedDays,
            )
        }

        return DashboardUiState(
            primaryHabits = primaryList,
            quickHabits = quickList,
            allHabitsStats = allList,
            completedPrimaryTodayCount = completedPrimaryCount,
            totalPrimaryCount = totalPrimaryCount,
            dailyProgressFraction = fraction,
            dailyProgressPercent = percent,
            todayCompletedSessions = snapshot.todayCompletedSessions,
            totalCompletedSessions = totalSessions,
            totalFocusMinutes = totalFocusMinutes,
            streakDays = snapshot.streakDays,
            weekDays = weekOrderedDays,
            hasHiddenDefaults = snapshot.hiddenHabitIds.isNotEmpty(),
        )
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }

    class Factory(private val repository: TinyHabitRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HabitViewModel(repository) as T
        }
    }
}
