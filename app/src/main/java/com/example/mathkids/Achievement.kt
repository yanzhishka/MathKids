package com.example.mathkids

enum class Achievement(
    val title: String,
    val description: String
) {
    FIRST_CORRECT(
        title = "Первый успех",
        description = "ответь правильно один раз"
    ),
    TEN_CORRECT(
        title = "Умная серия",
        description = "дай 10 правильных ответов"
    ),
    FIFTY_POINTS(
        title = "Копилка очков",
        description = "набери 50 очков"
    ),
    STREAK_FIVE(
        title = "Пять подряд",
        description = "ответь верно 5 раз подряд"
    ),
    ALL_TOPICS(
        title = "Все темы",
        description = "реши хотя бы один пример в каждой теме"
    ),
    LEVEL_THREE(
        title = "Юный математик",
        description = "доберись до 3 уровня"
    ),
    DAILY_THREE(
        title = "Три дня",
        description = "выполни задание дня 3 дня подряд"
    );

    fun isUnlocked(stats: ProgressStats): Boolean {
        return when (this) {
            FIRST_CORRECT -> stats.correctAnswers >= 1
            TEN_CORRECT -> stats.correctAnswers >= 10
            FIFTY_POINTS -> stats.points >= 50
            STREAK_FIVE -> stats.bestStreak >= 5
            ALL_TOPICS -> MathOperation.entries.all { stats.correctFor(it) > 0 }
            LEVEL_THREE -> stats.level >= 3
            DAILY_THREE -> stats.dailyStreak >= 3
        }
    }
}
