package com.example.mathkids

data class MainUiState(
    val screen: Screen = Screen.Home,
    val stats: ProgressStats = ProgressStats(),
    val profile: ChildProfile = ChildProfile()
)

// Все экраны описаны данными, поэтому Activity просто рисует текущее состояние.
sealed class Screen {
    object Home : Screen()
    object Profile : Screen()
    object MiniGamesMenu : Screen()
    object AdvancedSetup : Screen()
    data class DailyChallenge(
        val problem: Problem,
        val dateKey: String,
        val completedToday: Boolean,
        val selectedAnswer: Int? = null,
        val feedback: Boolean? = null,
        val pointsEarned: Int = 0,
        val unlockedAchievements: List<Achievement> = emptyList()
    ) : Screen()
    data class TrainingSetup(
        val difficulty: Difficulty = Difficulty.EASY
    ) : Screen()

    data class Lesson(
        val content: LessonContent,
        val taskIndex: Int = 0,
        val selectedAnswer: Int? = null,
        val feedback: Boolean? = null,
        val pointsEarned: Int = 0,
        val streakBonus: Int = 0,
        val unlockedAchievements: List<Achievement> = emptyList(),
        val hintVisible: Boolean = false,
        val completed: Boolean = false
    ) : Screen() {
        val currentProblem: Problem
            get() = content.tasks[taskIndex]

        val taskNumber: Int
            get() = taskIndex + 1

        val taskCount: Int
            get() = content.tasks.size
    }

    data class Training(
        val operation: MathOperation?,
        val difficulty: Difficulty,
        val problem: Problem,
        val selectedAnswer: Int? = null,
        val feedback: Boolean? = null,
        val pointsEarned: Int = 0,
        val streakBonus: Int = 0,
        val unlockedAchievements: List<Achievement> = emptyList(),
        val hintVisible: Boolean = false,
        val answeredCount: Int = 0
    ) : Screen()

    data class CountGame(
        val game: CountGameState
    ) : Screen()

    data class MatchGame(
        val game: MatchGameState
    ) : Screen()

    data class AdvancedTraining(
        val topic: AdvancedTopic?,
        val problem: AdvancedProblem,
        val selectedAnswer: Int? = null,
        val feedback: Boolean? = null,
        val pointsEarned: Int = 0,
        val unlockedAchievements: List<Achievement> = emptyList(),
        val answeredCount: Int = 0
    ) : Screen()
}
