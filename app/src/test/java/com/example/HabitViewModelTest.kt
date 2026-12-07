package com.example

import com.example.data.DefaultHabits
import com.example.data.HabitAchievementsSnapshot
import com.example.data.HabitIconType
import com.example.data.HabitItem
import com.example.data.TinyHabitRepository
import com.example.ui.HabitViewModel
import com.example.ui.TimerNavigationEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

private class FakeTinyHabitRepository : TinyHabitRepository {
    private val state = MutableStateFlow(HabitAchievementsSnapshot())
    override val achievementsFlow: Flow<HabitAchievementsSnapshot> = state

    override suspend fun recordHabitCompletion(habitId: String) {
        val current = state.value
        val updatedCounts = current.habitCounts.toMutableMap()
        updatedCounts[habitId] = (updatedCounts[habitId] ?: 0) + 1
        state.value = current.copy(
            habitCounts = updatedCounts,
            completedTodayIds = current.completedTodayIds + habitId,
            todayCompletedSessions = current.todayCompletedSessions + 1,
            streakDays = maxOf(1, current.streakDays),
        )
    }

    override suspend fun adjustHabitCount(habitId: String, delta: Int) {
        val current = state.value
        val updatedCounts = current.habitCounts.toMutableMap()
        val next = ((updatedCounts[habitId] ?: 0) + delta).coerceAtLeast(0)
        updatedCounts[habitId] = next
        val completedIds = if (delta > 0) {
            current.completedTodayIds + habitId
        } else if (next == 0) {
            current.completedTodayIds - habitId
        } else {
            current.completedTodayIds
        }
        state.value = current.copy(habitCounts = updatedCounts, completedTodayIds = completedIds)
    }

    override suspend fun updateHabitDuration(habitId: String, durationMinutes: Int) {
        val current = state.value
        val durations = current.habitDurationsSeconds.toMutableMap()
        durations[habitId] = durationMinutes * 60
        state.value = current.copy(habitDurationsSeconds = durations)
    }

    override suspend fun addCustomHabit(title: String, category: String, durationMinutes: Int) {
        val current = state.value
        val id = "custom_${current.customHabits.size + 1}"
        val newHabit = HabitItem(
            id = id,
            title = title,
            category = category.ifEmpty { "عادة خاصة" },
            iconType = HabitIconType.CUSTOM,
            durationSeconds = durationMinutes * 60,
        )
        state.value = current.copy(customHabits = current.customHabits + newHabit)
    }

    override suspend fun removeHabit(habitId: String) {
        val current = state.value
        state.value = current.copy(hiddenHabitIds = current.hiddenHabitIds + habitId)
    }

    override suspend fun restoreDefaultHabits() {
        state.value = state.value.copy(hiddenHabitIds = emptySet())
    }

    override suspend fun resetAllAchievements() {
        state.value = HabitAchievementsSnapshot()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class HabitViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `completing 600 second timer increments progress and habit count`() = runTest(testDispatcher) {
        val repo = FakeTinyHabitRepository()
        val viewModel = HabitViewModel(repository = repo, tickDelayMs = 1L)
        val collectorJob = launch { viewModel.dashboardUiState.collect {} }

        val events = mutableListOf<TimerNavigationEvent>()
        val eventJob = launch { viewModel.navigationEvents.collect { events.add(it) } }

        val readHabit = DefaultHabits.primaryHabits.first { it.id == DefaultHabits.ID_READ }
        assertEquals(600, readHabit.durationSeconds)

        viewModel.startFocusTimer(readHabit)
        advanceTimeBy(10L)
        assertEquals(readHabit.id, viewModel.timerUiState.value.activeHabit?.id)

        advanceUntilIdle()

        val snapshot = repo.achievementsFlow.first()
        assertEquals(1, snapshot.habitCounts[DefaultHabits.ID_READ])
        assertEquals(1, snapshot.todayCompletedSessions)
        assertEquals(listOf(TimerNavigationEvent.CompletedAndClosed), events)

        val dash = viewModel.dashboardUiState.value
        assertEquals(33, dash.dailyProgressPercent)
        assertEquals(10, dash.totalFocusMinutes)

        collectorJob.cancel()
        eventJob.cancel()
    }

    @Test
    fun `early end stops timer silently without updating progress`() = runTest(testDispatcher) {
        val repo = FakeTinyHabitRepository()
        val viewModel = HabitViewModel(repository = repo, tickDelayMs = 100L)
        val collectorJob = launch { viewModel.dashboardUiState.collect {} }

        val events = mutableListOf<TimerNavigationEvent>()
        val eventJob = launch { viewModel.navigationEvents.collect { events.add(it) } }

        val walkHabit = DefaultHabits.primaryHabits.first { it.id == DefaultHabits.ID_WALK }
        viewModel.startFocusTimer(walkHabit)
        advanceTimeBy(250L)

        viewModel.earlyEndTimer()
        advanceUntilIdle()

        assertFalse(viewModel.timerUiState.value.isRunning)
        val snapshot = repo.achievementsFlow.first()
        assertEquals(0, snapshot.habitCounts[DefaultHabits.ID_WALK] ?: 0)
        assertEquals(0, snapshot.todayCompletedSessions)
        assertEquals(listOf(TimerNavigationEvent.EarlyEndedAndClosed), events)

        collectorJob.cancel()
        eventJob.cancel()
    }

    @Test
    fun `adjusting habit count increases and decreases safely`() = runTest(testDispatcher) {
        val repo = FakeTinyHabitRepository()
        val viewModel = HabitViewModel(repository = repo)
        val collectorJob = launch { viewModel.dashboardUiState.collect {} }

        viewModel.adjustHabitCount(DefaultHabits.ID_STUDY, 1)
        viewModel.adjustHabitCount(DefaultHabits.ID_STUDY, 1)
        advanceUntilIdle()
        assertEquals(2, viewModel.dashboardUiState.value.totalCompletedSessions)

        viewModel.adjustHabitCount(DefaultHabits.ID_STUDY, -1)
        advanceUntilIdle()
        assertEquals(1, viewModel.dashboardUiState.value.totalCompletedSessions)

        collectorJob.cancel()
    }

    @Test
    fun `adding custom habit includes it in primary habits`() = runTest(testDispatcher) {
        val repo = FakeTinyHabitRepository()
        val viewModel = HabitViewModel(repository = repo)
        val collectorJob = launch { viewModel.dashboardUiState.collect {} }

        viewModel.addCustomHabit("تأمل صباحي", "الهدوء", 15)
        advanceUntilIdle()

        val primary = viewModel.dashboardUiState.value.primaryHabits
        assertEquals(4, primary.size)
        assertEquals(15, primary.last().habit.durationMinutes)

        collectorJob.cancel()
    }

    @Test
    fun `timer formats 600 seconds as 10 colon 00`() = runTest(testDispatcher) {
        val repo = FakeTinyHabitRepository()
        val viewModel = HabitViewModel(repository = repo, tickDelayMs = 1000L)
        val habit = HabitItem("test", "اختبار", "تصنيف", HabitIconType.BOOK)
        viewModel.startFocusTimer(habit)
        assertEquals("10:00", viewModel.timerUiState.value.formattedTime)
        viewModel.earlyEndTimer()
    }
}
