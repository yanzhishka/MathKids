package com.example.mathkids

data class AnswerResult(
    val stats: ProgressStats,
    val pointsEarned: Int,
    val streakBonus: Int,
    val unlockedAchievements: List<Achievement>
)
