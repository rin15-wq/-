package com.example.data

import kotlinx.coroutines.flow.Flow

interface TinyHabitRepository {
    val achievementsFlow: Flow<HabitAchievementsSnapshot>

    suspend fun recordHabitCompletion(habitId: String)

    suspend fun adjustHabitCount(habitId: String, delta: Int)

    suspend fun updateHabitDuration(habitId: String, durationMinutes: Int)

    suspend fun addCustomHabit(title: String, category: String, durationMinutes: Int = 10)

    suspend fun removeHabit(habitId: String)

    suspend fun restoreDefaultHabits()

    suspend fun resetAllAchievements()
}
