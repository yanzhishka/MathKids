package com.example.mathkids

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Switch
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import androidx.annotation.LayoutRes
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private val viewModel: MainViewModel by viewModels()
    private lateinit var screenContainer: FrameLayout

    // Короткие системные тоны легче поддерживать, чем набор аудиофайлов.
    private val soundPlayer = SoundPlayer()

    // StateFlow может перерисовать тот же ответ; ключи защищают от дубля звука.
    private var lastAnswerAnimationKey: String? = null
    private var lastFeedbackAnimationKey: String? = null
    private var soundEnabled = true
    private var appliedNightMode = AppCompatDelegate.MODE_NIGHT_UNSPECIFIED
    private var profileDraftName = ""
    private var profileDraftAvatarImageUri: String? = null
    private var profileDraftDarkThemeEnabled = false
    private var profileDraftSoundEnabled = true

    private val avatarPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@registerForActivityResult
        keepGalleryImageAccess(uri)
        profileDraftAvatarImageUri = uri.toString()
        updateProfileAvatarPreview(screenContainer, profileDraftName, profileDraftAvatarImageUri)
        screenContainer.findViewById<Button?>(R.id.removeGalleryAvatarButton)?.visibility = View.VISIBLE
        saveProfileDraft(refreshState = false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        applyNightMode(ProfileStorage(this).load().darkThemeEnabled)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        screenContainer = findViewById(R.id.screenContainer)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (!viewModel.goBack()) {
                        finish()
                    }
                }
            }
        )

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect(::render)
            }
        }
    }

    private fun render(state: MainUiState) {
        // Activity остаётся тонкой: выбирает XML-экран и привязывает обработчики.
        if (applyNightMode(state.profile.darkThemeEnabled)) return
        soundEnabled = state.profile.soundEnabled
        when (val screen = state.screen) {
            Screen.Home -> renderHome(state.stats, state.profile)
            Screen.Profile -> renderProfile(state.profile, state.stats)
            Screen.MiniGamesMenu -> renderMiniGamesMenu()
            Screen.AdvancedSetup -> renderAdvancedSetup()
            is Screen.DailyChallenge -> renderDailyChallenge(screen, state.stats)
            is Screen.TrainingSetup -> renderTrainingSetup(screen)
            is Screen.Lesson -> renderLesson(screen)
            is Screen.Training -> renderTraining(screen, state.stats)
            is Screen.CountGame -> renderCountGame(screen)
            is Screen.MatchGame -> renderMatchGame(screen)
            is Screen.AdvancedTraining -> renderAdvancedTraining(screen)
        }
    }

    private fun renderHome(stats: ProgressStats, profile: ChildProfile) {
        val view = inflateScreen(R.layout.screen_home)

        view.find<TextView>(R.id.homeStatsText).text =
            "Уровень ${stats.level}   Очки: ${stats.points}   Серия: ${stats.currentStreak}"
        updateHomeAvatar(view, profile)
        view.find<TextView>(R.id.homeProfileNameText).text = profile.name
        view.find<TextView>(R.id.homeSoundText).text =
            "${if (profile.soundEnabled) "Звук включён" else "Звук выключен"} · ${if (profile.darkThemeEnabled) "Тёмная тема" else "Светлая тема"}"
        view.find<View>(R.id.homeProfileCard).setOnClickListener {
            playTap()
            viewModel.openProfile()
        }

        view.find<Button>(R.id.additionButton).setOnClickListener {
            viewModel.startLesson(MathOperation.ADDITION)
        }
        view.find<Button>(R.id.subtractionButton).setOnClickListener {
            viewModel.startLesson(MathOperation.SUBTRACTION)
        }
        view.find<Button>(R.id.multiplicationButton).setOnClickListener {
            viewModel.startLesson(MathOperation.MULTIPLICATION)
        }
        view.find<Button>(R.id.divisionButton).setOnClickListener {
            viewModel.startLesson(MathOperation.DIVISION)
        }
        view.find<Button>(R.id.trainingButton).setOnClickListener {
            viewModel.openTrainingSetup()
        }
        view.find<Button>(R.id.dailyChallengeButton).setOnClickListener {
            playTap()
            viewModel.openDailyChallenge()
        }
        view.find<Button>(R.id.miniGamesButton).setOnClickListener {
            playTap()
            viewModel.openMiniGames()
        }
        view.find<Button>(R.id.advancedButton).setOnClickListener {
            playTap()
            viewModel.openAdvancedSetup()
        }
    }

    private fun renderProfile(profile: ChildProfile, stats: ProgressStats) {
        val view = inflateScreen(R.layout.screen_profile)
        val nameEditText = view.find<EditText>(R.id.nameEditText)
        val soundSwitch = view.find<Switch>(R.id.soundSwitch)
        val darkThemeSwitch = view.find<Switch>(R.id.darkThemeSwitch)
        profileDraftName = profile.name
        profileDraftAvatarImageUri = profile.avatarImageUri
        profileDraftDarkThemeEnabled = profile.darkThemeEnabled
        profileDraftSoundEnabled = profile.soundEnabled

        view.find<Button>(R.id.backButton).setOnClickListener { viewModel.openHome() }
        nameEditText.setText(profile.name)
        soundSwitch.isChecked = profile.soundEnabled
        darkThemeSwitch.isChecked = profile.darkThemeEnabled

        fun updateProfileControls() {
            updateProfileAvatarPreview(view, profileDraftName, profileDraftAvatarImageUri)
            view.find<Button>(R.id.removeGalleryAvatarButton).visibility =
                if (profileDraftAvatarImageUri == null) View.GONE else View.VISIBLE
        }

        updateProfileControls()
        nameEditText.addTextChangedListener(
            object : TextWatcher {
                override fun beforeTextChanged(text: CharSequence?, start: Int, count: Int, after: Int) = Unit

                override fun onTextChanged(text: CharSequence?, start: Int, before: Int, count: Int) {
                    profileDraftName = text?.toString().orEmpty()
                    updateProfileControls()
                    saveProfileDraft(refreshState = false)
                }

                override fun afterTextChanged(text: Editable?) = Unit
            }
        )
        soundSwitch.setOnCheckedChangeListener { _, isChecked ->
            profileDraftSoundEnabled = isChecked
            soundEnabled = isChecked
            saveProfileDraft(refreshState = false)
        }
        darkThemeSwitch.setOnCheckedChangeListener { _, isChecked ->
            profileDraftDarkThemeEnabled = isChecked
            saveProfileDraft(refreshState = true)
        }
        view.find<Button>(R.id.galleryAvatarButton).setOnClickListener {
            playTap()
            avatarPicker.launch(arrayOf("image/*"))
        }
        view.find<Button>(R.id.removeGalleryAvatarButton).setOnClickListener {
            playTap()
            profileDraftAvatarImageUri = null
            updateProfileControls()
            saveProfileDraft(refreshState = false)
        }
        bindProgress(view, stats)
    }

    private fun renderMiniGamesMenu() {
        val view = inflateScreen(R.layout.screen_mini_games)
        view.find<Button>(R.id.backButton).setOnClickListener { viewModel.openHome() }
        view.find<Button>(R.id.countGameButton).setOnClickListener {
            playTap()
            viewModel.startCountGame()
        }
        view.find<Button>(R.id.matchGameButton).setOnClickListener {
            playTap()
            viewModel.startMatchGame()
        }
    }

    private fun renderAdvancedSetup() {
        val view = inflateScreen(R.layout.screen_advanced_setup)
        view.find<Button>(R.id.backButton).setOnClickListener { viewModel.openHome() }
        view.find<Button>(R.id.advancedAllButton).setOnClickListener {
            playTap()
            viewModel.startAdvancedTraining(null)
        }
        view.find<Button>(R.id.powersButton).setOnClickListener {
            playTap()
            viewModel.startAdvancedTraining(AdvancedTopic.POWERS)
        }
        view.find<Button>(R.id.rootsButton).setOnClickListener {
            playTap()
            viewModel.startAdvancedTraining(AdvancedTopic.ROOTS)
        }
        view.find<Button>(R.id.logarithmsButton).setOnClickListener {
            playTap()
            viewModel.startAdvancedTraining(AdvancedTopic.LOGARITHMS)
        }
        view.find<Button>(R.id.trigonometryButton).setOnClickListener {
            playTap()
            viewModel.startAdvancedTraining(AdvancedTopic.TRIGONOMETRY)
        }
    }

    private fun renderTrainingSetup(screen: Screen.TrainingSetup) {
        val view = inflateScreen(R.layout.screen_training_setup)

        view.find<Button>(R.id.backButton).setOnClickListener { viewModel.openHome() }
        view.find<TextView>(R.id.difficultyDescriptionText).text =
            "${screen.difficulty.title}: ${screen.difficulty.description}, +${screen.difficulty.pointsForCorrectAnswer} очков за верный ответ"

        bindDifficultyButton(view, R.id.difficultyEasyButton, screen.difficulty, Difficulty.EASY)
        bindDifficultyButton(view, R.id.difficultyMediumButton, screen.difficulty, Difficulty.MEDIUM)
        bindDifficultyButton(view, R.id.difficultyHardButton, screen.difficulty, Difficulty.HARD)

        view.find<Button>(R.id.trainingAllButton).setOnClickListener {
            viewModel.startTraining(null)
        }
        view.find<Button>(R.id.trainingAdditionButton).setOnClickListener {
            viewModel.startTraining(MathOperation.ADDITION)
        }
        view.find<Button>(R.id.trainingSubtractionButton).setOnClickListener {
            viewModel.startTraining(MathOperation.SUBTRACTION)
        }
        view.find<Button>(R.id.trainingMultiplicationButton).setOnClickListener {
            viewModel.startTraining(MathOperation.MULTIPLICATION)
        }
        view.find<Button>(R.id.trainingDivisionButton).setOnClickListener {
            viewModel.startTraining(MathOperation.DIVISION)
        }
    }

    private fun renderDailyChallenge(screen: Screen.DailyChallenge, stats: ProgressStats) {
        val view = inflateScreen(R.layout.screen_daily_challenge)
        val problem = screen.problem
        val displayFeedback = screen.feedback ?: if (screen.completedToday) true else null

        view.find<Button>(R.id.backButton).setOnClickListener { viewModel.openHome() }
        view.find<TextView>(R.id.dailyStatusText).text =
            if (screen.completedToday) {
                "Сегодня выполнено · серия дней: ${stats.dailyStreak}"
            } else {
                "Бонус за сегодня: +30 очков"
            }
        view.find<TextView>(R.id.problemStory).text = problem.story
        view.find<TextView>(R.id.problemExpression).text = problem.expression

        bindAnswerButtons(
            root = view,
            problem = problem,
            selectedAnswer = screen.selectedAnswer,
            feedback = displayFeedback
        )

        bindDailyFeedback(
            root = view,
            problem = problem,
            selectedAnswer = screen.selectedAnswer,
            feedback = screen.feedback,
            completedToday = screen.completedToday,
            successText = rewardText(
                "Задание дня готово!",
                screen.pointsEarned,
                0,
                screen.unlockedAchievements
            )
        )
    }

    private fun renderLesson(screen: Screen.Lesson) {
        val view = inflateScreen(R.layout.screen_lesson)
        val content = screen.content

        view.find<Button>(R.id.backButton).setOnClickListener { viewModel.openHome() }
        view.find<TextView>(R.id.lessonTitle).text = content.title
        view.find<TextView>(R.id.lessonExplanation).text = content.explanation
        view.find<TextView>(R.id.lessonExample).text = content.example

        val taskCard = view.find<View>(R.id.taskCard)
        val completeGroup = view.find<View>(R.id.lessonCompleteGroup)

        if (screen.completed) {
            taskCard.visibility = View.GONE
            completeGroup.visibility = View.VISIBLE
            view.find<Button>(R.id.completeTrainingButton).setOnClickListener {
                viewModel.startTraining(content.operation)
            }
            view.find<Button>(R.id.completeHomeButton).setOnClickListener {
                viewModel.openHome()
            }
            animatePop(completeGroup)
            return
        }

        taskCard.visibility = View.VISIBLE
        completeGroup.visibility = View.GONE

        val problem = screen.currentProblem
        view.find<TextView>(R.id.taskCounter).text =
            "Задание ${screen.taskNumber} из ${screen.taskCount}"
        view.find<TextView>(R.id.problemStory).text = problem.story
        view.find<TextView>(R.id.problemExpression).text = problem.expression
        bindHint(view, problem, screen.hintVisible)

        bindAnswerButtons(
            root = view,
            problem = problem,
            selectedAnswer = screen.selectedAnswer,
            feedback = screen.feedback
        )

        bindFeedback(
            root = view,
            problem = problem,
            selectedAnswer = screen.selectedAnswer,
            feedback = screen.feedback,
            successText = rewardText("Правильно!", screen.pointsEarned, screen.streakBonus, screen.unlockedAchievements),
            nextText = if (screen.taskNumber == screen.taskCount) "Завершить тему" else "Следующее задание"
        ) {
            viewModel.nextLessonTask()
        }
    }

    private fun renderTraining(screen: Screen.Training, stats: ProgressStats) {
        val view = inflateScreen(R.layout.screen_training)
        val problem = screen.problem
        val title = screen.operation?.title ?: "Все темы"

        view.find<Button>(R.id.backButton).setOnClickListener {
            viewModel.openTrainingSetup()
        }
        view.find<TextView>(R.id.trainingTitle).text = "Тренировка: $title"
        view.find<TextView>(R.id.trainingCounter).text = "Решено: ${screen.answeredCount}"
        view.find<TextView>(R.id.trainingPoints).text =
            "${screen.difficulty.title}: +${screen.difficulty.pointsForCorrectAnswer}"
        view.find<TextView>(R.id.problemStory).text = problem.story
        view.find<TextView>(R.id.problemExpression).text = problem.expression
        bindHint(view, problem, screen.hintVisible)

        bindAnswerButtons(
            root = view,
            problem = problem,
            selectedAnswer = screen.selectedAnswer,
            feedback = screen.feedback
        )

        bindFeedback(
            root = view,
            problem = problem,
            selectedAnswer = screen.selectedAnswer,
            feedback = screen.feedback,
            successText = rewardText("Отлично!", screen.pointsEarned, screen.streakBonus, screen.unlockedAchievements),
            nextText = "Еще пример"
        ) {
            viewModel.nextTrainingProblem()
        }
    }

    private fun renderAdvancedTraining(screen: Screen.AdvancedTraining) {
        val view = inflateScreen(R.layout.screen_advanced_training)
        val problem = screen.problem
        val title = screen.topic?.title ?: "Все сложные темы"

        view.find<Button>(R.id.backButton).setOnClickListener {
            viewModel.openAdvancedSetup()
        }
        view.find<TextView>(R.id.advancedTitle).text = title
        view.find<TextView>(R.id.advancedCounter).text =
            "Решено: ${screen.answeredCount} · тема: ${problem.topic.title}"
        view.find<TextView>(R.id.problemStory).text = problem.story
        view.find<TextView>(R.id.problemExpression).text = problem.expression
        val hintText = view.find<TextView>(R.id.hintText)
        if (problem.topic == AdvancedTopic.TRIGONOMETRY) {
            hintText.visibility = View.GONE
        } else {
            hintText.visibility = View.VISIBLE
            hintText.text = problem.hint
        }

        bindAdvancedAnswerButtons(
            root = view,
            problem = problem,
            selectedAnswer = screen.selectedAnswer,
            feedback = screen.feedback
        )

        bindAdvancedFeedback(
            root = view,
            problem = problem,
            selectedAnswer = screen.selectedAnswer,
            feedback = screen.feedback,
            successText = rewardText(
                "Сложный пример решён!",
                screen.pointsEarned,
                0,
                screen.unlockedAchievements
            )
        )
    }

    private fun bindProgress(root: View, stats: ProgressStats) {
        root.find<TextView>(R.id.correctAnswersText).text = "Верно\n${stats.correctAnswers}"
        root.find<TextView>(R.id.wrongAnswersText).text = "Ошибки\n${stats.wrongAnswers}"
        root.find<TextView>(R.id.pointsText).text = "Очки\n${stats.points}"
        root.find<TextView>(R.id.levelText).text =
            "Уровень ${stats.level}: до следующего ${stats.pointsToNextLevel} очков"
        root.find<ProgressBar>(R.id.levelProgress).progress = stats.levelProgress
        root.find<TextView>(R.id.streakText).text =
            "Текущая серия: ${stats.currentStreak}. Лучшая серия: ${stats.bestStreak}."
        root.find<TextView>(R.id.dailyProgressText).text =
            "Задание дня: серия ${stats.dailyStreak} дн."
        root.find<TextView>(R.id.accuracyText).text = "Точность: ${stats.accuracy}%"
        root.find<ProgressBar>(R.id.accuracyProgress).progress = stats.accuracy
        root.find<TextView>(R.id.totalAnswersText).text =
            "Всего ответов: ${stats.totalAnswers}"
        root.find<TextView>(R.id.topicProgressText).text = topicProgressText(stats)
        root.findViewById<TextView>(R.id.advancedProgressText)?.text = advancedTopicProgressText(stats)
        root.find<TextView>(R.id.achievementsText).text = achievementsText(stats)

        root.find<Button>(R.id.resetProgressButton).setOnClickListener {
            viewModel.resetProgress()
        }
    }

    private fun renderCountGame(screen: Screen.CountGame) {
        val view = inflateScreen(R.layout.screen_count_game)
        val game = screen.game

        view.find<Button>(R.id.backButton).setOnClickListener { viewModel.openMiniGames() }
        view.find<TextView>(R.id.countGameTitle).text =
            "Собери число · побед: ${game.roundsWon}"
        view.find<TextView>(R.id.countTargetText).text =
            "Нужно собрать: ${game.target}"
        view.find<TextView>(R.id.countItemsText).text = countItemsText(game.selectedCount)
        view.find<TextView>(R.id.countSelectedText).text =
            "Сейчас собрано: ${game.selectedCount}"

        view.find<Button>(R.id.addOneButton).setOnClickListener {
            playTap()
            viewModel.addCountItems(1)
        }
        view.find<Button>(R.id.addTwoButton).setOnClickListener {
            playTap()
            viewModel.addCountItems(2)
        }
        view.find<Button>(R.id.removeOneButton).setOnClickListener {
            playTap()
            viewModel.addCountItems(-1)
        }
        view.find<Button>(R.id.clearButton).setOnClickListener {
            playTap()
            viewModel.clearCountItems()
        }

        val checkButton = view.find<Button>(R.id.checkButton)
        if (game.feedback == null) {
            checkButton.text = "Проверить"
            checkButton.setOnClickListener { viewModel.checkCountGame() }
        } else {
            checkButton.text = "Новый раунд"
            checkButton.setOnClickListener { viewModel.nextCountGameRound() }
        }

        bindMiniGameFeedback(
            root = view,
            key = "count-${game.target}-${game.selectedCount}-${game.feedback}-${game.roundsWon}",
            feedback = game.feedback,
            successText = rewardText("Собрано!", game.pointsEarned, 0, game.unlockedAchievements),
            wrongText = "Почти! Нужно собрать ровно ${game.target}."
        )
    }

    private fun renderMatchGame(screen: Screen.MatchGame) {
        val view = inflateScreen(R.layout.screen_match_game)
        val game = screen.game
        val expressionButtons = listOf(
            view.find<Button>(R.id.expressionOneButton),
            view.find<Button>(R.id.expressionTwoButton),
            view.find<Button>(R.id.expressionThreeButton)
        )
        val answerButtons = listOf(
            view.find<Button>(R.id.matchAnswerOneButton),
            view.find<Button>(R.id.matchAnswerTwoButton),
            view.find<Button>(R.id.matchAnswerThreeButton)
        )

        view.find<Button>(R.id.backButton).setOnClickListener { viewModel.openMiniGames() }
        view.find<TextView>(R.id.matchGameTitle).text =
            "Найди пару · побед: ${game.roundsWon}"

        // Левая колонка выбирает пример, правая колонка проверяет ответ.
        expressionButtons.zip(game.pairs).forEach { (button, pair) ->
            button.text = pair.expression
            button.isEnabled = pair.id !in game.matchedPairIds
            button.alpha = if (pair.id in game.matchedPairIds) 0.5f else 1f
            button.setBackgroundResource(
                when {
                    pair.id in game.matchedPairIds -> R.drawable.bg_answer_correct
                    game.selectedExpressionId == pair.id -> R.drawable.bg_button_selected
                    else -> R.drawable.bg_answer_default
                }
            )
            button.setOnClickListener {
                playTap()
                viewModel.selectMatchExpression(pair.id)
            }
        }

        answerButtons.zip(game.answerOptions).forEach { (button, answer) ->
            button.text = answer.toString()
            button.isEnabled = !game.completed
            button.alpha = if (answer in game.matchedPairIds.mapNotNull { id ->
                    game.pairs.firstOrNull { it.id == id }?.answer
                }
            ) 0.5f else 1f
            button.setOnClickListener {
                viewModel.selectMatchAnswer(answer)
            }
        }

        val nextButton = view.find<Button>(R.id.nextButton)
        nextButton.visibility = if (game.completed) View.VISIBLE else View.GONE
        nextButton.setOnClickListener { viewModel.nextMatchGameRound() }

        bindMiniGameFeedback(
            root = view,
            key = "match-${game.selectedExpressionId}-${game.feedback}-${game.matchedPairIds.size}-${game.roundsWon}",
            feedback = game.feedback,
            successText = if (game.completed) {
                rewardText("Раунд пройден!", game.pointsEarned, 0, game.unlockedAchievements)
            } else {
                rewardText("Пара найдена!", game.pointsEarned, 0, game.unlockedAchievements)
            },
            wrongText = "Не эта пара. Выбери другой ответ."
        )
    }

    private fun bindDifficultyButton(
        root: View,
        @IdRes id: Int,
        selectedDifficulty: Difficulty,
        difficulty: Difficulty
    ) {
        val button = root.find<Button>(id)
        button.text = difficulty.title
        button.setBackgroundResource(
            if (difficulty == selectedDifficulty) {
                R.drawable.bg_button_selected
            } else {
                R.drawable.bg_button_soft
            }
        )
        button.setOnClickListener { viewModel.selectDifficulty(difficulty) }
    }

    private fun updateHomeAvatar(root: View, profile: ChildProfile) {
        val imageView = root.find<ImageView>(R.id.homeAvatarImage)
        val textView = root.find<TextView>(R.id.homeAvatarText)
        updateAvatarViews(imageView, textView, profile.name, profile.avatarImageUri)
    }

    private fun updateProfileAvatarPreview(root: View, name: String, imageUri: String?) {
        val imageView = root.findViewById<ImageView?>(R.id.profileAvatarImagePreview) ?: return
        val textView = root.findViewById<TextView?>(R.id.profileAvatarPreview) ?: return
        updateAvatarViews(imageView, textView, name, imageUri)
    }

    private fun updateAvatarViews(
        imageView: ImageView,
        textView: TextView,
        name: String,
        imageUri: String?
    ) {
        if (imageUri.isNullOrBlank()) {
            imageView.visibility = View.GONE
            imageView.setImageDrawable(null)
            textView.visibility = View.VISIBLE
            textView.text = avatarInitial(name)
            return
        }

        runCatching {
            imageView.setImageURI(Uri.parse(imageUri))
        }
        imageView.visibility = View.VISIBLE
        textView.visibility = View.GONE
    }

    private fun avatarInitial(name: String): String {
        return name.trim().firstOrNull()?.uppercase() ?: "M"
    }

    private fun saveProfileDraft(refreshState: Boolean) {
        viewModel.saveProfileSettings(
            name = profileDraftName,
            avatarImageUri = profileDraftAvatarImageUri,
            darkThemeEnabled = profileDraftDarkThemeEnabled,
            soundEnabled = profileDraftSoundEnabled,
            refreshState = refreshState
        )
    }

    private fun keepGalleryImageAccess(uri: Uri) {
        runCatching {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }

    private fun bindHint(root: View, problem: Problem, hintVisible: Boolean) {
        val hintButton = root.find<Button>(R.id.hintButton)
        val hintText = root.find<TextView>(R.id.hintText)

        hintButton.text = if (hintVisible) "Скрыть подсказку" else "Подсказка"
        hintButton.setOnClickListener { viewModel.toggleHint() }
        hintText.text = problem.hint
        hintText.visibility = if (hintVisible) View.VISIBLE else View.GONE

        if (hintVisible) {
            animatePop(hintText)
        }
    }

    private fun bindAnswerButtons(
        root: View,
        problem: Problem,
        selectedAnswer: Int?,
        feedback: Boolean?
    ) {
        // Один биндинг обслуживает уроки и тренировку с вариантами ответа.
        val buttons = answerButtons(root)
        buttons.zip(problem.options).forEach { (button, option) ->
            button.text = option.toString()
            button.isEnabled = feedback == null
            button.alpha = answerAlpha(option, problem, selectedAnswer, feedback)
            button.setBackgroundResource(answerBackground(option, problem, selectedAnswer, feedback))
            button.setOnClickListener { viewModel.answer(option) }

            if (feedback != null && selectedAnswer == option) {
                val key = "${problem.hashCode()}-$selectedAnswer-$feedback-answer"
                if (lastAnswerAnimationKey != key) {
                    lastAnswerAnimationKey = key
                    if (feedback) animatePop(button) else animateShake(button)
                    if (feedback) playCorrect() else playWrong()
                    button.performHapticFeedback(
                        if (feedback) HapticFeedbackConstants.VIRTUAL_KEY else HapticFeedbackConstants.LONG_PRESS
                    )
                }
            }
        }
    }

    private fun bindAdvancedAnswerButtons(
        root: View,
        problem: AdvancedProblem,
        selectedAnswer: Int?,
        feedback: Boolean?
    ) {
        answerButtons(root).zip(problem.options).forEach { (button, option) ->
            button.text = option.toString()
            button.isEnabled = feedback == null
            button.alpha = advancedAnswerAlpha(option, problem, selectedAnswer, feedback)
            button.setBackgroundResource(advancedAnswerBackground(option, problem, selectedAnswer, feedback))
            button.setOnClickListener { viewModel.answer(option) }

            if (feedback != null && selectedAnswer == option) {
                val key = "advanced-${problem.expression}-$selectedAnswer-$feedback"
                if (lastAnswerAnimationKey != key) {
                    lastAnswerAnimationKey = key
                    if (feedback) animatePop(button) else animateShake(button)
                    if (feedback) playCorrect() else playWrong()
                    button.performHapticFeedback(
                        if (feedback) HapticFeedbackConstants.VIRTUAL_KEY else HapticFeedbackConstants.LONG_PRESS
                    )
                }
            }
        }
    }

    private fun bindFeedback(
        root: View,
        problem: Problem,
        selectedAnswer: Int?,
        feedback: Boolean?,
        successText: String,
        nextText: String,
        onNext: () -> Unit
    ) {
        val feedbackText = root.find<TextView>(R.id.feedbackText)
        val nextButton = root.find<Button>(R.id.nextButton)

        if (feedback == null || selectedAnswer == null) {
            feedbackText.visibility = View.GONE
            nextButton.visibility = View.GONE
            return
        }

        feedbackText.visibility = View.VISIBLE
        feedbackText.text = if (feedback) {
            successText
        } else {
            "Почти! Верный ответ: ${problem.answer}"
        }
        feedbackText.setBackgroundResource(
            if (feedback) R.drawable.bg_feedback_correct else R.drawable.bg_feedback_wrong
        )

        nextButton.visibility = View.VISIBLE
        nextButton.text = nextText
        nextButton.setOnClickListener { onNext() }

        val key = "${problem.hashCode()}-$selectedAnswer-$feedback-feedback"
        if (lastFeedbackAnimationKey != key) {
            lastFeedbackAnimationKey = key
            if (feedback) {
                animatePop(feedbackText)
                showFloatingReward(successText.lineSequence().first())
            } else {
                animateShake(feedbackText)
            }
        }
    }

    private fun bindMiniGameFeedback(
        root: View,
        key: String,
        feedback: Boolean?,
        successText: String,
        wrongText: String
    ) {
        val feedbackText = root.find<TextView>(R.id.feedbackText)
        if (feedback == null) {
            feedbackText.visibility = View.GONE
            return
        }

        feedbackText.visibility = View.VISIBLE
        feedbackText.text = if (feedback) successText else wrongText
        feedbackText.setBackgroundResource(
            if (feedback) R.drawable.bg_feedback_correct else R.drawable.bg_feedback_wrong
        )

        if (lastFeedbackAnimationKey != key) {
            lastFeedbackAnimationKey = key
            if (feedback) {
                playCorrect()
                animatePop(feedbackText)
                showFloatingReward(successText.lineSequence().first())
            } else {
                playWrong()
                animateShake(feedbackText)
            }
        }
    }

    private fun bindAdvancedFeedback(
        root: View,
        problem: AdvancedProblem,
        selectedAnswer: Int?,
        feedback: Boolean?,
        successText: String
    ) {
        val feedbackText = root.find<TextView>(R.id.feedbackText)
        val nextButton = root.find<Button>(R.id.nextButton)

        if (feedback == null || selectedAnswer == null) {
            feedbackText.visibility = View.GONE
            nextButton.visibility = View.GONE
            return
        }

        feedbackText.visibility = View.VISIBLE
        feedbackText.text = if (feedback) {
            successText
        } else {
            "Почти! Верный ответ: ${problem.answer}"
        }
        feedbackText.setBackgroundResource(
            if (feedback) R.drawable.bg_feedback_correct else R.drawable.bg_feedback_wrong
        )
        nextButton.visibility = View.VISIBLE
        nextButton.setOnClickListener { viewModel.nextAdvancedProblem() }

        val key = "advanced-feedback-${problem.expression}-$selectedAnswer-$feedback"
        if (lastFeedbackAnimationKey != key) {
            lastFeedbackAnimationKey = key
            if (feedback) {
                animatePop(feedbackText)
                showFloatingReward(successText.lineSequence().first())
            } else {
                animateShake(feedbackText)
            }
        }
    }

    private fun bindDailyFeedback(
        root: View,
        problem: Problem,
        selectedAnswer: Int?,
        feedback: Boolean?,
        completedToday: Boolean,
        successText: String
    ) {
        val feedbackText = root.find<TextView>(R.id.feedbackText)
        val homeButton = root.find<Button>(R.id.homeButton)

        when {
            completedToday && feedback == null -> {
                feedbackText.visibility = View.VISIBLE
                feedbackText.text = "Сегодняшний бонус уже получен. Завтра будет новый пример."
                feedbackText.setBackgroundResource(R.drawable.bg_feedback_correct)
                homeButton.visibility = View.VISIBLE
            }
            feedback != null && selectedAnswer != null -> {
                feedbackText.visibility = View.VISIBLE
                feedbackText.text = if (feedback) {
                    successText
                } else {
                    "Почти! Верный ответ: ${problem.answer}. Загляни ещё раз и попробуй снова."
                }
                feedbackText.setBackgroundResource(
                    if (feedback) R.drawable.bg_feedback_correct else R.drawable.bg_feedback_wrong
                )
                homeButton.visibility = View.VISIBLE

                val key = "daily-${problem.hashCode()}-$selectedAnswer-$feedback"
                if (lastFeedbackAnimationKey != key) {
                    lastFeedbackAnimationKey = key
                    if (feedback) {
                        animatePop(feedbackText)
                        showFloatingReward(successText.lineSequence().first())
                    } else {
                        animateShake(feedbackText)
                    }
                }
            }
            else -> {
                feedbackText.visibility = View.GONE
                homeButton.visibility = View.GONE
            }
        }

        homeButton.setOnClickListener { viewModel.openHome() }
    }

    private fun countItemsText(count: Int): String {
        if (count == 0) return "Пусто"
        return buildString {
            repeat(count) {
                append("● ")
            }
        }.trim()
    }

    private fun rewardText(
        title: String,
        pointsEarned: Int,
        streakBonus: Int,
        achievements: List<Achievement>
    ): String {
        val parts = mutableListOf("$title +$pointsEarned очков")
        if (streakBonus > 0) {
            parts += "Бонус за серию: +$streakBonus"
        }
        if (achievements.isNotEmpty()) {
            parts += "Новая награда: ${achievements.joinToString { it.title }}"
        }
        return parts.joinToString(separator = "\n")
    }

    private fun topicProgressText(stats: ProgressStats): String {
        val lines = MathOperation.entries.map { operation ->
            "${operation.title}: верно ${stats.correctFor(operation)}, ошибки ${stats.wrongFor(operation)}"
        }
        return "Темы\n${lines.joinToString(separator = "\n")}"
    }

    private fun advancedTopicProgressText(stats: ProgressStats): String {
        val lines = AdvancedTopic.entries.map { topic ->
            "${topic.title}: верно ${stats.correctFor(topic)}, ошибки ${stats.wrongFor(topic)}"
        }
        return "Сложные темы\n${lines.joinToString(separator = "\n")}"
    }

    private fun achievementsText(stats: ProgressStats): String {
        val lines = Achievement.entries.map { achievement ->
            val mark = if (achievement.isUnlocked(stats)) "Открыто" else "Скоро"
            "$mark: ${achievement.title} - ${achievement.description}"
        }
        return "Награды\n${lines.joinToString(separator = "\n")}"
    }

    private fun answerButtons(root: View): List<Button> {
        return listOf(
            root.find(R.id.answerOne),
            root.find(R.id.answerTwo),
            root.find(R.id.answerThree),
            root.find(R.id.answerFour)
        )
    }

    @DrawableRes
    private fun answerBackground(
        option: Int,
        problem: Problem,
        selectedAnswer: Int?,
        feedback: Boolean?
    ): Int {
        return when {
            feedback == null -> R.drawable.bg_answer_default
            option == problem.answer -> R.drawable.bg_answer_correct
            option == selectedAnswer -> R.drawable.bg_answer_wrong
            else -> R.drawable.bg_answer_default
        }
    }

    private fun answerAlpha(
        option: Int,
        problem: Problem,
        selectedAnswer: Int?,
        feedback: Boolean?
    ): Float {
        return if (feedback != null && option != problem.answer && option != selectedAnswer) {
            0.55f
        } else {
            1f
        }
    }

    @DrawableRes
    private fun advancedAnswerBackground(
        option: Int,
        problem: AdvancedProblem,
        selectedAnswer: Int?,
        feedback: Boolean?
    ): Int {
        return when {
            feedback == null -> R.drawable.bg_answer_default
            option == problem.answer -> R.drawable.bg_answer_correct
            option == selectedAnswer -> R.drawable.bg_answer_wrong
            else -> R.drawable.bg_answer_default
        }
    }

    private fun advancedAnswerAlpha(
        option: Int,
        problem: AdvancedProblem,
        selectedAnswer: Int?,
        feedback: Boolean?
    ): Float {
        return if (feedback != null && option != problem.answer && option != selectedAnswer) {
            0.55f
        } else {
            1f
        }
    }

    private fun animatePop(view: View) {
        val scaleX = PropertyValuesHolder.ofFloat("scaleX", 1f, 1.08f, 1f)
        val scaleY = PropertyValuesHolder.ofFloat("scaleY", 1f, 1.08f, 1f)
        ObjectAnimator.ofPropertyValuesHolder(view, scaleX, scaleY).apply {
            duration = 260L
            start()
        }
    }

    private fun animateShake(view: View) {
        ObjectAnimator.ofFloat(view, "translationX", 0f, -16f, 16f, -10f, 10f, 0f).apply {
            duration = 320L
            start()
        }
    }

    private fun showFloatingReward(text: String) {
        val rewardView = TextView(this).apply {
            this.text = text
            setTextColor(getColor(R.color.ink))
            textSize = 20f
            gravity = Gravity.CENTER
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setBackgroundResource(R.drawable.bg_feedback_correct)
            setPadding(24, 14, 24, 14)
            alpha = 0f
        }
        val params = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.CENTER_HORIZONTAL
        ).apply {
            topMargin = 72
        }
        screenContainer.addView(rewardView, params)

        val fade = PropertyValuesHolder.ofFloat("alpha", 0f, 1f, 0f)
        val move = PropertyValuesHolder.ofFloat("translationY", 0f, -42f)
        ObjectAnimator.ofPropertyValuesHolder(rewardView, fade, move).apply {
            duration = 900L
            start()
        }
        rewardView.postDelayed({ screenContainer.removeView(rewardView) }, 950L)
    }

    private fun playTap() {
        if (soundEnabled) soundPlayer.tap()
    }

    private fun playCorrect() {
        if (soundEnabled) soundPlayer.correct()
    }

    private fun playWrong() {
        if (soundEnabled) soundPlayer.wrong()
    }

    private fun applyNightMode(darkThemeEnabled: Boolean): Boolean {
        val mode = if (darkThemeEnabled) {
            AppCompatDelegate.MODE_NIGHT_YES
        } else {
            AppCompatDelegate.MODE_NIGHT_NO
        }
        if (appliedNightMode == mode) return false
        appliedNightMode = mode
        AppCompatDelegate.setDefaultNightMode(mode)
        return true
    }

    override fun onDestroy() {
        soundPlayer.release()
        super.onDestroy()
    }

    private fun inflateScreen(@LayoutRes layoutRes: Int): View {
        val view = layoutInflater.inflate(layoutRes, screenContainer, false)
        allowChildOverflow(view)
        screenContainer.removeAllViews()
        screenContainer.addView(view)
        return view
    }

    private fun allowChildOverflow(view: View) {
        // Pop-анимации и мягкие тени не должны обрезаться родителями.
        val group = view as? ViewGroup ?: return
        group.clipChildren = false
        group.clipToPadding = false
        for (index in 0 until group.childCount) {
            allowChildOverflow(group.getChildAt(index))
        }
    }

    private inline fun <reified T : View> View.find(@IdRes id: Int): T = findViewById(id)
}
