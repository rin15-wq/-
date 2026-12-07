package com.example.data

enum class HabitIconType {
    BOOK,
    WALK,
    STUDY,
    WATER,
    GRATITUDE,
    BREATHE,
    CUSTOM,
}

data class HabitItem(
    val id: String,
    val title: String,
    val category: String,
    val iconType: HabitIconType,
    val isPrimary: Boolean = true,
    val durationSeconds: Int = DEFAULT_FOCUS_SECONDS,
) {
    val durationMinutes: Int
        get() = (durationSeconds / 60).coerceAtLeast(1)

    companion object {
        const val DEFAULT_FOCUS_SECONDS = 600
    }
}

object DefaultHabits {
    const val ID_READ = "read"
    const val ID_WALK = "walk"
    const val ID_STUDY = "study"
    const val ID_WATER = "water"
    const val ID_GRATITUDE = "gratitude"
    const val ID_BREATHE = "breathe"

    val primaryHabits = listOf(
        HabitItem(
            id = ID_READ,
            title = "قراءة كتاب",
            category = "القراءة",
            iconType = HabitIconType.BOOK,
            isPrimary = true,
        ),
        HabitItem(
            id = ID_WALK,
            title = "المشي",
            category = "النشاط",
            iconType = HabitIconType.WALK,
            isPrimary = true,
        ),
        HabitItem(
            id = ID_STUDY,
            title = "مذاكرة",
            category = "التعلّم",
            iconType = HabitIconType.STUDY,
            isPrimary = true,
        ),
    )

    val quickHabits = listOf(
        HabitItem(
            id = ID_WATER,
            title = "شرب الماء",
            category = "العناية",
            iconType = HabitIconType.WATER,
            isPrimary = false,
        ),
        HabitItem(
            id = ID_GRATITUDE,
            title = "الامتنان",
            category = "الهدوء",
            iconType = HabitIconType.GRATITUDE,
            isPrimary = false,
        ),
        HabitItem(
            id = ID_BREATHE,
            title = "تنفس عميق",
            category = "الاسترخاء",
            iconType = HabitIconType.BREATHE,
            isPrimary = false,
        ),
    )
}

data class HabitAchievementsSnapshot(
    val habitCounts: Map<String, Int> = emptyMap(),
    val completedTodayIds: Set<String> = emptySet(),
    val todayCompletedSessions: Int = 0,
    val streakDays: Int = 0,
    val weekCompletedDays: Set<Int> = emptySet(),
    val customHabits: List<HabitItem> = emptyList(),
    val hiddenHabitIds: Set<String> = emptySet(),
    val habitDurationsSeconds: Map<String, Int> = emptyMap(),
)
