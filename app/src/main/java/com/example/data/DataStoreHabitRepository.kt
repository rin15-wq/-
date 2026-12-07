package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.tinyHabitDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "tiny_habit_db"
)

class DataStoreHabitRepository(
    private val context: Context,
    private val calendarProvider: () -> Calendar = { Calendar.getInstance() },
) : TinyHabitRepository {

    private object Keys {
        val LAST_ACTIVE_DATE = stringPreferencesKey("last_active_date")
        val LAST_COMPLETED_DATE = stringPreferencesKey("last_completed_date")
        val COMPLETED_TODAY_IDS = stringSetPreferencesKey("completed_today_ids")
        val TODAY_SESSIONS_COUNT = intPreferencesKey("today_sessions_count")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val WEEK_YEAR_KEY = stringPreferencesKey("week_year_key")
        val WEEK_COMPLETED_DAYS = stringSetPreferencesKey("week_completed_days")
        val CUSTOM_HABITS = stringSetPreferencesKey("custom_habits_v1")
        val CUSTOM_COUNTS = stringSetPreferencesKey("custom_counts_v1")
        val HIDDEN_HABIT_IDS = stringSetPreferencesKey("hidden_habit_ids_v1")
        val HABIT_DURATIONS = stringSetPreferencesKey("habit_durations_v1")

        fun countKeyFor(habitId: String) = intPreferencesKey("habit_count_$habitId")
    }

    override val achievementsFlow: Flow<HabitAchievementsSnapshot> =
        context.tinyHabitDataStore.data.map { prefs ->
            val now = calendarProvider()
            val todayKey = formatDate(now)
            val weekKey = formatWeekYear(now)

            val storedDate = prefs[Keys.LAST_ACTIVE_DATE]
            val isSameDay = storedDate == todayKey

            val builtInIds = (DefaultHabits.primaryHabits + DefaultHabits.quickHabits).map { it.id }
            val counts = mutableMapOf<String, Int>()
            builtInIds.forEach { id ->
                counts[id] = prefs[Keys.countKeyFor(id)] ?: 0
            }

            val customHabits = parseCustomHabits(prefs[Keys.CUSTOM_HABITS].orEmpty())
            val customCounts = parseIntMap(prefs[Keys.CUSTOM_COUNTS].orEmpty())
            customHabits.forEach { custom ->
                counts[custom.id] = customCounts[custom.id] ?: 0
            }

            val storedWeekKey = prefs[Keys.WEEK_YEAR_KEY]
            val weekDays = if (storedWeekKey == weekKey) {
                prefs[Keys.WEEK_COMPLETED_DAYS].orEmpty().mapNotNull { it.toIntOrNull() }.toSet()
            } else {
                emptySet()
            }

            val durationsMap = parseIntMap(prefs[Keys.HABIT_DURATIONS].orEmpty())

            HabitAchievementsSnapshot(
                habitCounts = counts,
                completedTodayIds = if (isSameDay) prefs[Keys.COMPLETED_TODAY_IDS].orEmpty() else emptySet(),
                todayCompletedSessions = if (isSameDay) (prefs[Keys.TODAY_SESSIONS_COUNT] ?: 0) else 0,
                streakDays = prefs[Keys.STREAK_DAYS] ?: 0,
                weekCompletedDays = weekDays,
                customHabits = customHabits,
                hiddenHabitIds = prefs[Keys.HIDDEN_HABIT_IDS].orEmpty(),
                habitDurationsSeconds = durationsMap,
            )
        }

    override suspend fun recordHabitCompletion(habitId: String) {
        val now = calendarProvider()
        val todayKey = formatDate(now)
        val yesterdayCal = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterdayKey = formatDate(yesterdayCal)
        val weekKey = formatWeekYear(now)
        val todayDayOfWeek = now.get(Calendar.DAY_OF_WEEK)

        val builtInIds = (DefaultHabits.primaryHabits + DefaultHabits.quickHabits).map { it.id }.toSet()

        context.tinyHabitDataStore.edit { prefs ->
            if (habitId in builtInIds) {
                val key = Keys.countKeyFor(habitId)
                prefs[key] = (prefs[key] ?: 0) + 1
            } else {
                val existingCounts = parseIntMap(prefs[Keys.CUSTOM_COUNTS].orEmpty()).toMutableMap()
                existingCounts[habitId] = (existingCounts[habitId] ?: 0) + 1
                prefs[Keys.CUSTOM_COUNTS] = encodeIntMap(existingCounts)
            }

            val storedDate = prefs[Keys.LAST_ACTIVE_DATE]
            val currentTodayIds = if (storedDate == todayKey) {
                prefs[Keys.COMPLETED_TODAY_IDS].orEmpty().toMutableSet()
            } else {
                mutableSetOf()
            }
            val currentTodaySessions = if (storedDate == todayKey) {
                prefs[Keys.TODAY_SESSIONS_COUNT] ?: 0
            } else {
                0
            }
            currentTodayIds.add(habitId)
            prefs[Keys.LAST_ACTIVE_DATE] = todayKey
            prefs[Keys.COMPLETED_TODAY_IDS] = currentTodayIds
            prefs[Keys.TODAY_SESSIONS_COUNT] = currentTodaySessions + 1

            val lastCompletedDate = prefs[Keys.LAST_COMPLETED_DATE]
            val currentStreak = prefs[Keys.STREAK_DAYS] ?: 0
            val updatedStreak = when (lastCompletedDate) {
                todayKey -> maxOf(1, currentStreak)
                yesterdayKey -> currentStreak + 1
                else -> 1
            }
            prefs[Keys.STREAK_DAYS] = updatedStreak
            prefs[Keys.LAST_COMPLETED_DATE] = todayKey

            val storedWeekKey = prefs[Keys.WEEK_YEAR_KEY]
            val weekDays = if (storedWeekKey == weekKey) {
                prefs[Keys.WEEK_COMPLETED_DAYS].orEmpty().toMutableSet()
            } else {
                mutableSetOf()
            }
            weekDays.add(todayDayOfWeek.toString())
            prefs[Keys.WEEK_YEAR_KEY] = weekKey
            prefs[Keys.WEEK_COMPLETED_DAYS] = weekDays
        }
    }

    override suspend fun adjustHabitCount(habitId: String, delta: Int) {
        if (delta == 0) return
        val now = calendarProvider()
        val todayKey = formatDate(now)
        val builtInIds = (DefaultHabits.primaryHabits + DefaultHabits.quickHabits).map { it.id }.toSet()

        context.tinyHabitDataStore.edit { prefs ->
            val newValue: Int
            if (habitId in builtInIds) {
                val key = Keys.countKeyFor(habitId)
                val current = prefs[key] ?: 0
                newValue = (current + delta).coerceAtLeast(0)
                prefs[key] = newValue
            } else {
                val existingCounts = parseIntMap(prefs[Keys.CUSTOM_COUNTS].orEmpty()).toMutableMap()
                val current = existingCounts[habitId] ?: 0
                newValue = (current + delta).coerceAtLeast(0)
                existingCounts[habitId] = newValue
                prefs[Keys.CUSTOM_COUNTS] = encodeIntMap(existingCounts)
            }

            val storedDate = prefs[Keys.LAST_ACTIVE_DATE]
            val currentTodayIds = if (storedDate == todayKey) {
                prefs[Keys.COMPLETED_TODAY_IDS].orEmpty().toMutableSet()
            } else {
                mutableSetOf()
            }
            if (delta > 0) {
                currentTodayIds.add(habitId)
                prefs[Keys.LAST_ACTIVE_DATE] = todayKey
                prefs[Keys.COMPLETED_TODAY_IDS] = currentTodayIds
            } else if (newValue == 0 && storedDate == todayKey) {
                currentTodayIds.remove(habitId)
                prefs[Keys.COMPLETED_TODAY_IDS] = currentTodayIds
            }
        }
    }

    override suspend fun updateHabitDuration(habitId: String, durationMinutes: Int) {
        val clampedSeconds = (durationMinutes.coerceIn(1, 120)) * 60
        context.tinyHabitDataStore.edit { prefs ->
            val durations = parseIntMap(prefs[Keys.HABIT_DURATIONS].orEmpty()).toMutableMap()
            durations[habitId] = clampedSeconds
            prefs[Keys.HABIT_DURATIONS] = encodeIntMap(durations)
        }
    }

    override suspend fun addCustomHabit(title: String, category: String, durationMinutes: Int) {
        val cleanTitle = title.trim().replace("|", " ")
        if (cleanTitle.isEmpty()) return
        val cleanCategory = category.trim().replace("|", " ").ifEmpty { "عادة خاصة" }
        val newId = "custom_${System.currentTimeMillis()}"
        val clampedSeconds = (durationMinutes.coerceIn(1, 120)) * 60

        context.tinyHabitDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_HABITS].orEmpty().toMutableSet()
            current.add("$newId|$cleanTitle|$cleanCategory")
            prefs[Keys.CUSTOM_HABITS] = current

            if (clampedSeconds != HabitItem.DEFAULT_FOCUS_SECONDS) {
                val durations = parseIntMap(prefs[Keys.HABIT_DURATIONS].orEmpty()).toMutableMap()
                durations[newId] = clampedSeconds
                prefs[Keys.HABIT_DURATIONS] = encodeIntMap(durations)
            }
        }
    }

    override suspend fun removeHabit(habitId: String) {
        val builtInIds = (DefaultHabits.primaryHabits + DefaultHabits.quickHabits).map { it.id }.toSet()
        context.tinyHabitDataStore.edit { prefs ->
            if (habitId in builtInIds) {
                val hidden = prefs[Keys.HIDDEN_HABIT_IDS].orEmpty().toMutableSet()
                hidden.add(habitId)
                prefs[Keys.HIDDEN_HABIT_IDS] = hidden
            } else {
                val current = prefs[Keys.CUSTOM_HABITS].orEmpty()
                    .filterNot { it.startsWith("$habitId|") }
                    .toSet()
                prefs[Keys.CUSTOM_HABITS] = current

                val counts = parseIntMap(prefs[Keys.CUSTOM_COUNTS].orEmpty()).toMutableMap()
                counts.remove(habitId)
                prefs[Keys.CUSTOM_COUNTS] = encodeIntMap(counts)
            }
        }
    }

    override suspend fun restoreDefaultHabits() {
        context.tinyHabitDataStore.edit { prefs ->
            prefs.remove(Keys.HIDDEN_HABIT_IDS)
        }
    }

    override suspend fun resetAllAchievements() {
        context.tinyHabitDataStore.edit { prefs ->
            val customHabits = prefs[Keys.CUSTOM_HABITS]
            val hiddenIds = prefs[Keys.HIDDEN_HABIT_IDS]
            val durations = prefs[Keys.HABIT_DURATIONS]
            prefs.clear()
            if (!customHabits.isNullOrEmpty()) prefs[Keys.CUSTOM_HABITS] = customHabits
            if (!hiddenIds.isNullOrEmpty()) prefs[Keys.HIDDEN_HABIT_IDS] = hiddenIds
            if (!durations.isNullOrEmpty()) prefs[Keys.HABIT_DURATIONS] = durations
        }
    }

    private fun parseCustomHabits(raw: Set<String>): List<HabitItem> =
        raw.mapNotNull { entry ->
            val parts = entry.split("|")
            if (parts.size >= 3) {
                HabitItem(
                    id = parts[0],
                    title = parts[1],
                    category = parts[2],
                    iconType = HabitIconType.CUSTOM,
                    isPrimary = true,
                )
            } else {
                null
            }
        }.sortedBy { it.id }

    private fun parseIntMap(raw: Set<String>): Map<String, Int> =
        raw.mapNotNull { entry ->
            val idx = entry.indexOf('=')
            if (idx > 0) {
                val id = entry.substring(0, idx)
                val value = entry.substring(idx + 1).toIntOrNull() ?: return@mapNotNull null
                id to value
            } else {
                null
            }
        }.toMap()

    private fun encodeIntMap(map: Map<String, Int>): Set<String> =
        map.entries.map { "${it.key}=${it.value}" }.toSet()

    private fun formatDate(calendar: Calendar): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)

    private fun formatWeekYear(calendar: Calendar): String {
        val year = calendar.get(Calendar.YEAR)
        val week = calendar.get(Calendar.WEEK_OF_YEAR)
        return "$year-W$week"
    }
}
