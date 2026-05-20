package com.example.mathkids

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val progressStorage = ProgressStorage(application)
    private val profileStorage = ProfileStorage(application)

    // Сохраняем выбор, чтобы после примера вернуться к той же сложности.
    private var lastDifficulty = Difficulty.EASY

    // Один StateFlow держит экран, прогресс и профиль ребёнка.
    private val _uiState = MutableStateFlow(
        MainUiState(
            screen = Screen.Home,
            stats = progressStorage.load(),
            profile = profileStorage.load()
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    // Простая навигация: меняем только Screen внутри состояния.
    fun openHome() {
        _uiState.update {
            it.copy(
                screen = Screen.Home,
                profile = profileStorage.load()
            )
        }
    }

    fun openProfile() {
        setScreen(Screen.Profile)
    }

    fun saveProfileSettings(
        name: String,
        avatarImageUri: String?,
        darkThemeEnabled: Boolean,
        soundEnabled: Boolean,
        refreshState: Boolean
    ) {
        val updatedProfile = profileStorage.save(
            ChildProfile(
                name = name.trim(),
                avatar = ChildAvatar.STAR,
                avatarImageUri = avatarImageUri,
                darkThemeEnabled = darkThemeEnabled,
                soundEnabled = soundEnabled
            )
        )
        if (refreshState) {
            _uiState.update { it.copy(profile = updatedProfile) }
        }
    }

    fun openMiniGames() {
        setScreen(Screen.MiniGamesMenu)
    }

    fun openAdvancedSetup() {
        setScreen(Screen.AdvancedSetup)
    }

    fun openDailyChallenge() {
        val dateKey = DailyChallengeFactory.todayKey()
        setScreen(
            Screen.DailyChallenge(
                problem = DailyChallengeFactory.problemForToday(),
                dateKey = dateKey,
                completedToday = _uiState.value.stats.isDailyCompleted(dateKey)
            )
        )
    }

    fun startCountGame() {
        setScreen(Screen.CountGame(MiniGameFactory.countGame()))
    }

    fun startMatchGame() {
        setScreen(Screen.MatchGame(MiniGameFactory.matchGame()))
    }

    fun startAdvancedTraining(topic: AdvancedTopic?) {
        setScreen(
            Screen.AdvancedTraining(
                topic = topic,
                problem = AdvancedProblemGenerator.randomProblem(topic)
            )
        )
    }

    fun openTrainingSetup() {
        setScreen(Screen.TrainingSetup(currentDifficulty()))
    }

    fun selectDifficulty(difficulty: Difficulty) {
        val screen = _uiState.value.screen as? Screen.TrainingSetup ?: return
        lastDifficulty = difficulty
        setScreen(screen.copy(difficulty = difficulty))
    }

    fun startLesson(operation: MathOperation) {
        setScreen(Screen.Lesson(content = LessonCatalog.contentFor(operation)))
    }

    fun startTraining(operation: MathOperation?) {
        val difficulty = currentDifficulty()
        lastDifficulty = difficulty
        setScreen(
            Screen.Training(
                operation = operation,
                difficulty = difficulty,
                problem = ProblemGenerator.randomProblem(operation, difficulty)
            )
        )
    }

    fun toggleHint() {
        when (val screen = _uiState.value.screen) {
            is Screen.Lesson -> setScreen(screen.copy(hintVisible = !screen.hintVisible))
            is Screen.Training -> setScreen(screen.copy(hintVisible = !screen.hintVisible))
            else -> Unit
        }
    }

    fun answer(selectedAnswer: Int) {
        when (val screen = _uiState.value.screen) {
            is Screen.Lesson -> answerLesson(screen, selectedAnswer)
            is Screen.Training -> answerTraining(screen, selectedAnswer)
            is Screen.DailyChallenge -> answerDailyChallenge(screen, selectedAnswer)
            is Screen.AdvancedTraining -> answerAdvancedTraining(screen, selectedAnswer)
            else -> Unit
        }
    }

    fun addCountItems(delta: Int) {
        val screen = _uiState.value.screen as? Screen.CountGame ?: return
        val current = screen.game
        val updatedCount = (current.selectedCount + delta).coerceIn(0, MAX_COUNT_ITEMS)
        setScreen(
            screen.copy(
                game = current.copy(
                    selectedCount = updatedCount,
                    feedback = null,
                    pointsEarned = 0,
                    unlockedAchievements = emptyList()
                )
            )
        )
    }

    fun clearCountItems() {
        val screen = _uiState.value.screen as? Screen.CountGame ?: return
        setScreen(
            screen.copy(
                game = screen.game.copy(
                    selectedCount = 0,
                    feedback = null,
                    pointsEarned = 0,
                    unlockedAchievements = emptyList()
                )
            )
        )
    }

    fun checkCountGame() {
        val screen = _uiState.value.screen as? Screen.CountGame ?: return
        val game = screen.game
        if (game.feedback != null) return

        // Мини-игры тоже пишут в общий прогресс, чтобы награды были едиными.
        val isCorrect = game.selectedCount == game.target
        val result = progressStorage.recordAnswer(
            operation = MathOperation.ADDITION,
            isCorrect = isCorrect,
            difficulty = Difficulty.EASY
        )
        _uiState.value = _uiState.value.copy(
            screen = screen.copy(
                game = game.copy(
                    feedback = isCorrect,
                    pointsEarned = result.pointsEarned,
                    unlockedAchievements = result.unlockedAchievements,
                    roundsWon = game.roundsWon + if (isCorrect) 1 else 0
                )
            ),
            stats = result.stats
        )
    }

    fun nextCountGameRound() {
        val screen = _uiState.value.screen as? Screen.CountGame ?: return
        val roundsWon = screen.game.roundsWon
        setScreen(Screen.CountGame(MiniGameFactory.countGame().copy(roundsWon = roundsWon)))
    }

    fun selectMatchExpression(pairId: Int) {
        val screen = _uiState.value.screen as? Screen.MatchGame ?: return
        if (pairId in screen.game.matchedPairIds) return
        setScreen(
            screen.copy(
                game = screen.game.copy(
                    selectedExpressionId = pairId,
                    feedback = null,
                    pointsEarned = 0,
                    unlockedAchievements = emptyList()
                )
            )
        )
    }

    fun selectMatchAnswer(answer: Int) {
        val screen = _uiState.value.screen as? Screen.MatchGame ?: return
        val game = screen.game
        val selectedPairId = game.selectedExpressionId ?: return
        val pair = game.pairs.firstOrNull { it.id == selectedPairId } ?: return
        if (selectedPairId in game.matchedPairIds) return

        // Ошибка не сбрасывает выбранный пример: ребёнок может попробовать ещё раз.
        val isCorrect = pair.answer == answer
        val result = progressStorage.recordAnswer(
            operation = pair.operation,
            isCorrect = isCorrect,
            difficulty = Difficulty.EASY
        )
        val updatedMatchedIds = if (isCorrect) {
            game.matchedPairIds + selectedPairId
        } else {
            game.matchedPairIds
        }

        _uiState.value = _uiState.value.copy(
            screen = screen.copy(
                game = game.copy(
                    selectedExpressionId = if (isCorrect) null else selectedPairId,
                    matchedPairIds = updatedMatchedIds,
                    feedback = isCorrect,
                    pointsEarned = result.pointsEarned,
                    unlockedAchievements = result.unlockedAchievements,
                    roundsWon = game.roundsWon + if (updatedMatchedIds.size == game.pairs.size) 1 else 0
                )
            ),
            stats = result.stats
        )
    }

    fun nextMatchGameRound() {
        val screen = _uiState.value.screen as? Screen.MatchGame ?: return
        setScreen(Screen.MatchGame(MiniGameFactory.matchGame(screen.game.roundsWon)))
    }

    fun nextAdvancedProblem() {
        val screen = _uiState.value.screen as? Screen.AdvancedTraining ?: return
        if (screen.feedback == null) return
        setScreen(
            screen.copy(
                problem = AdvancedProblemGenerator.randomProblem(screen.topic),
                selectedAnswer = null,
                feedback = null,
                pointsEarned = 0,
                unlockedAchievements = emptyList()
            )
        )
    }

    fun nextLessonTask() {
        val screen = _uiState.value.screen as? Screen.Lesson ?: return
        if (screen.feedback == null) return

        val nextScreen = if (screen.taskIndex == screen.content.tasks.lastIndex) {
            screen.copy(
                selectedAnswer = null,
                feedback = null,
                completed = true
            )
        } else {
            screen.copy(
                taskIndex = screen.taskIndex + 1,
                selectedAnswer = null,
                feedback = null,
                pointsEarned = 0,
                streakBonus = 0,
                unlockedAchievements = emptyList(),
                hintVisible = false
            )
        }
        setScreen(nextScreen)
    }

    fun nextTrainingProblem() {
        val screen = _uiState.value.screen as? Screen.Training ?: return
        if (screen.feedback == null) return

        setScreen(
            screen.copy(
                problem = ProblemGenerator.randomProblem(screen.operation, screen.difficulty),
                selectedAnswer = null,
                feedback = null,
                pointsEarned = 0,
                streakBonus = 0,
                unlockedAchievements = emptyList(),
                hintVisible = false
            )
        )
    }

    fun resetProgress() {
        val clearedStats = progressStorage.reset()
        _uiState.update { it.copy(stats = clearedStats) }
    }

    fun goBack(): Boolean {
        return when (val screen = _uiState.value.screen) {
            Screen.Home -> false
            is Screen.Training -> {
                lastDifficulty = screen.difficulty
                setScreen(Screen.TrainingSetup(screen.difficulty))
                true
            }
            is Screen.CountGame, is Screen.MatchGame -> {
                setScreen(Screen.MiniGamesMenu)
                true
            }
            is Screen.AdvancedTraining -> {
                setScreen(Screen.AdvancedSetup)
                true
            }
            else -> {
                setScreen(Screen.Home)
                true
            }
        }
    }

    private fun answerLesson(screen: Screen.Lesson, selectedAnswer: Int) {
        if (screen.feedback != null || screen.completed) return

        val isCorrect = selectedAnswer == screen.currentProblem.answer
        val result = progressStorage.recordAnswer(
            operation = screen.currentProblem.operation,
            isCorrect = isCorrect,
            difficulty = Difficulty.EASY
        )
        _uiState.value = _uiState.value.copy(
            screen = screen.copy(
                selectedAnswer = selectedAnswer,
                feedback = isCorrect,
                pointsEarned = result.pointsEarned,
                streakBonus = result.streakBonus,
                unlockedAchievements = result.unlockedAchievements
            ),
            stats = result.stats
        )
    }

    private fun answerTraining(screen: Screen.Training, selectedAnswer: Int) {
        if (screen.feedback != null) return

        val isCorrect = selectedAnswer == screen.problem.answer
        val result = progressStorage.recordAnswer(
            operation = screen.problem.operation,
            isCorrect = isCorrect,
            difficulty = screen.difficulty
        )
        _uiState.value = _uiState.value.copy(
            screen = screen.copy(
                selectedAnswer = selectedAnswer,
                feedback = isCorrect,
                pointsEarned = result.pointsEarned,
                streakBonus = result.streakBonus,
                unlockedAchievements = result.unlockedAchievements,
                answeredCount = screen.answeredCount + 1
            ),
            stats = result.stats
        )
    }

    private fun answerDailyChallenge(screen: Screen.DailyChallenge, selectedAnswer: Int) {
        if (screen.feedback != null || screen.completedToday) return

        val isCorrect = selectedAnswer == screen.problem.answer
        val result = progressStorage.recordDailyChallenge(
            operation = screen.problem.operation,
            isCorrect = isCorrect,
            dateKey = screen.dateKey,
            yesterdayKey = DailyChallengeFactory.yesterdayKey()
        )
        _uiState.value = _uiState.value.copy(
            screen = screen.copy(
                selectedAnswer = selectedAnswer,
                feedback = isCorrect,
                completedToday = result.stats.isDailyCompleted(screen.dateKey),
                pointsEarned = result.pointsEarned,
                unlockedAchievements = result.unlockedAchievements
            ),
            stats = result.stats
        )
    }

    private fun answerAdvancedTraining(screen: Screen.AdvancedTraining, selectedAnswer: Int) {
        if (screen.feedback != null) return

        val isCorrect = selectedAnswer == screen.problem.answer
        val result = progressStorage.recordAdvancedAnswer(screen.problem.topic, isCorrect)
        _uiState.value = _uiState.value.copy(
            screen = screen.copy(
                selectedAnswer = selectedAnswer,
                feedback = isCorrect,
                pointsEarned = result.pointsEarned,
                unlockedAchievements = result.unlockedAchievements,
                answeredCount = screen.answeredCount + 1
            ),
            stats = result.stats
        )
    }

    private fun setScreen(screen: Screen) {
        _uiState.update { it.copy(screen = screen) }
    }

    // Если экрана с выбором сложности нет, берём последнюю выбранную.
    private fun currentDifficulty(): Difficulty {
        return when (val screen = _uiState.value.screen) {
            is Screen.TrainingSetup -> screen.difficulty
            is Screen.Training -> screen.difficulty
            else -> lastDifficulty
        }
    }

    private companion object {
        const val MAX_COUNT_ITEMS = 20
    }
}
