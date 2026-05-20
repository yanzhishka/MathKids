package com.example.mathkids

enum class Difficulty(
    val title: String,
    val description: String,
    val multiplier: Int
) {
    EASY(
        title = "Легко",
        description = "маленькие числа",
        multiplier = 1
    ),
    MEDIUM(
        title = "Средне",
        description = "числа побольше",
        multiplier = 2
    ),
    HARD(
        title = "Смело",
        description = "настоящий вызов",
        multiplier = 3
    );

    val pointsForCorrectAnswer: Int
        get() = BASE_POINTS * multiplier

    val streakBonusPoints: Int
        get() = STREAK_BONUS * multiplier

    private companion object {
        const val BASE_POINTS = 10
        const val STREAK_BONUS = 5
    }
}
