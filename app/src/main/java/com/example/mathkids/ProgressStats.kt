package com.example.mathkids

data class ProgressStats(
    val correctAnswers: Int = 0,
    val wrongAnswers: Int = 0,
    val points: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val dailyCompletedDate: String? = null,
    val dailyStreak: Int = 0,
    val topicCorrect: Map<MathOperation, Int> = emptyMap(),
    val topicWrong: Map<MathOperation, Int> = emptyMap(),
    val advancedTopicCorrect: Map<AdvancedTopic, Int> = emptyMap(),
    val advancedTopicWrong: Map<AdvancedTopic, Int> = emptyMap()
) {
    val totalAnswers: Int
        get() = correctAnswers + wrongAnswers

    val accuracy: Int
        get() = if (totalAnswers == 0) 0 else (correctAnswers * 100) / totalAnswers

    val level: Int
        get() = points / POINTS_PER_LEVEL + 1

    val pointsToNextLevel: Int
        get() = level * POINTS_PER_LEVEL - points

    val levelProgress: Int
        get() = points % POINTS_PER_LEVEL

    val unlockedAchievements: List<Achievement>
        get() = Achievement.entries.filter { it.isUnlocked(this) }

    fun isDailyCompleted(dateKey: String): Boolean = dailyCompletedDate == dateKey

    fun correctFor(operation: MathOperation): Int = topicCorrect[operation] ?: 0

    fun wrongFor(operation: MathOperation): Int = topicWrong[operation] ?: 0

    fun correctFor(topic: AdvancedTopic): Int = advancedTopicCorrect[topic] ?: 0

    fun wrongFor(topic: AdvancedTopic): Int = advancedTopicWrong[topic] ?: 0

    private companion object {
        const val POINTS_PER_LEVEL = 100
    }
}
