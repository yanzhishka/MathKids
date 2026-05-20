package com.example.mathkids

data class CountGameState(
    val target: Int,
    val selectedCount: Int = 0,
    val feedback: Boolean? = null,
    val pointsEarned: Int = 0,
    val unlockedAchievements: List<Achievement> = emptyList(),
    val roundsWon: Int = 0
)

data class MatchPair(
    val id: Int,
    val expression: String,
    val answer: Int,
    val operation: MathOperation
)

data class MatchGameState(
    val pairs: List<MatchPair>,
    val answerOptions: List<Int>,
    val selectedExpressionId: Int? = null,
    val matchedPairIds: Set<Int> = emptySet(),
    val feedback: Boolean? = null,
    val pointsEarned: Int = 0,
    val unlockedAchievements: List<Achievement> = emptyList(),
    val roundsWon: Int = 0
) {
    val completed: Boolean
        get() = matchedPairIds.size == pairs.size
}
