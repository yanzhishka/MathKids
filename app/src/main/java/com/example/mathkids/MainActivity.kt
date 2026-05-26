package com.example.mathkids

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.IdRes
import androidx.annotation.LayoutRes
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.SwitchCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private val viewModel: MainViewModel by viewModels()
    private lateinit var screenContainer: FrameLayout

    // Короткие системные тоны легче поддерживать, чем набор аудиофайлов.
    private val soundPlayer = SoundPlayer()
    private val effects by lazy {
        FeedbackEffects(
            context = this,
            screenContainer = { screenContainer },
            soundPlayer = soundPlayer,
            soundEnabled = { soundEnabled }
        )
    }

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
            getString(R.string.home_stats_format, stats.level, stats.points, stats.currentStreak)
        updateHomeAvatar(view, profile)
        view.find<TextView>(R.id.homeProfileNameText).text = profile.name
        view.find<TextView>(R.id.homeSoundText).text = getString(
            R.string.home_sound_status_format,
            getString(if (profile.soundEnabled) R.string.sound_enabled else R.string.sound_disabled),
            getString(if (profile.darkThemeEnabled) R.string.theme_dark else R.string.theme_light)
        )
        view.find<View>(R.id.homeProfileCard).setOnClickListener {
            effects.playTap()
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
            effects.playTap()
            viewModel.openDailyChallenge()
        }
        view.find<Button>(R.id.miniGamesButton).setOnClickListener {
            effects.playTap()
            viewModel.openMiniGames()
        }
        view.find<Button>(R.id.advancedButton).setOnClickListener {
            effects.playTap()
            viewModel.openAdvancedSetup()
        }
    }

    private fun renderProfile(profile: ChildProfile, stats: ProgressStats) {
        val view = inflateScreen(R.layout.screen_profile)
        val nameEditText = view.find<EditText>(R.id.nameEditText)
        val soundSwitch = view.find<SwitchCompat>(R.id.soundSwitch)
        val darkThemeSwitch = view.find<SwitchCompat>(R.id.darkThemeSwitch)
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
            effects.playTap()
            avatarPicker.launch(arrayOf("image/*"))
        }
        view.find<Button>(R.id.removeGalleryAvatarButton).setOnClickListener {
            effects.playTap()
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
            effects.playTap()
            viewModel.startCountGame()
        }
        view.find<Button>(R.id.matchGameButton).setOnClickListener {
            effects.playTap()
            viewModel.startMatchGame()
        }
    }

    private fun renderAdvancedSetup() {
        val view = inflateScreen(R.layout.screen_advanced_setup)
        view.find<Button>(R.id.backButton).setOnClickListener { viewModel.openHome() }
        view.find<Button>(R.id.advancedAllButton).setOnClickListener {
            effects.playTap()
            viewModel.startAdvancedTraining(null)
        }
        view.find<Button>(R.id.powersButton).setOnClickListener {
            effects.playTap()
            viewModel.startAdvancedTraining(AdvancedTopic.POWERS)
        }
        view.find<Button>(R.id.rootsButton).setOnClickListener {
            effects.playTap()
            viewModel.startAdvancedTraining(AdvancedTopic.ROOTS)
        }
        view.find<Button>(R.id.logarithmsButton).setOnClickListener {
            effects.playTap()
            viewModel.startAdvancedTraining(AdvancedTopic.LOGARITHMS)
        }
        view.find<Button>(R.id.trigonometryButton).setOnClickListener {
            effects.playTap()
            viewModel.startAdvancedTraining(AdvancedTopic.TRIGONOMETRY)
        }
    }

    private fun renderTrainingSetup(screen: Screen.TrainingSetup) {
        val view = inflateScreen(R.layout.screen_training_setup)

        view.find<Button>(R.id.backButton).setOnClickListener { viewModel.openHome() }
        view.find<TextView>(R.id.difficultyDescriptionText).text =
            getString(
                R.string.difficulty_description_format,
                screen.difficulty.title,
                screen.difficulty.description,
                screen.difficulty.pointsForCorrectAnswer
            )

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
                getString(R.string.daily_completed_status_format, stats.dailyStreak)
            } else {
                getString(R.string.daily_bonus_status)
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
            successText = UiTextFormatter.rewardText(
                this,
                getString(R.string.daily_success_title),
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
            effects.animatePop(completeGroup)
            return
        }

        taskCard.visibility = View.VISIBLE
        completeGroup.visibility = View.GONE

        val problem = screen.currentProblem
        view.find<TextView>(R.id.taskCounter).text =
            getString(R.string.task_counter_format, screen.taskNumber, screen.taskCount)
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
            successText = UiTextFormatter.rewardText(
                this,
                getString(R.string.correct_title),
                screen.pointsEarned,
                screen.streakBonus,
                screen.unlockedAchievements
            ),
            nextText = if (screen.taskNumber == screen.taskCount) {
                getString(R.string.complete_topic_button)
            } else {
                getString(R.string.next_task_button)
            }
        ) {
            viewModel.nextLessonTask()
        }
    }

    private fun renderTraining(screen: Screen.Training, stats: ProgressStats) {
        val view = inflateScreen(R.layout.screen_training)
        val problem = screen.problem
        val title = screen.operation?.title ?: getString(R.string.all_topics_button)

        view.find<Button>(R.id.backButton).setOnClickListener {
            viewModel.openTrainingSetup()
        }
        view.find<TextView>(R.id.trainingTitle).text = getString(R.string.training_title_format, title)
        view.find<TextView>(R.id.trainingCounter).text = getString(R.string.solved_count_format, screen.answeredCount)
        view.find<TextView>(R.id.trainingPoints).text =
            getString(R.string.difficulty_points_format, screen.difficulty.title, screen.difficulty.pointsForCorrectAnswer)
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
            successText = UiTextFormatter.rewardText(
                this,
                getString(R.string.excellent_title),
                screen.pointsEarned,
                screen.streakBonus,
                screen.unlockedAchievements
            ),
            nextText = getString(R.string.next_example_button)
        ) {
            viewModel.nextTrainingProblem()
        }
    }

    private fun renderAdvancedTraining(screen: Screen.AdvancedTraining) {
        val view = inflateScreen(R.layout.screen_advanced_training)
        val problem = screen.problem
        val title = screen.topic?.title ?: getString(R.string.all_advanced_topics_title)

        view.find<Button>(R.id.backButton).setOnClickListener {
            viewModel.openAdvancedSetup()
        }
        view.find<TextView>(R.id.advancedTitle).text = title
        view.find<TextView>(R.id.advancedCounter).text =
            getString(R.string.advanced_counter_format, screen.answeredCount, problem.topic.title)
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
            successText = UiTextFormatter.rewardText(
                this,
                getString(R.string.advanced_success_title),
                screen.pointsEarned,
                0,
                screen.unlockedAchievements
            )
        )
    }

    private fun bindProgress(root: View, stats: ProgressStats) {
        root.find<TextView>(R.id.correctAnswersText).text = getString(R.string.correct_answers_format, stats.correctAnswers)
        root.find<TextView>(R.id.wrongAnswersText).text = getString(R.string.wrong_answers_format, stats.wrongAnswers)
        root.find<TextView>(R.id.pointsText).text = getString(R.string.points_format, stats.points)
        root.find<TextView>(R.id.levelText).text =
            getString(R.string.level_format, stats.level, stats.pointsToNextLevel)
        root.find<ProgressBar>(R.id.levelProgress).apply {
            progress = stats.levelProgress
            contentDescription = getString(R.string.level_progress_content_description, stats.levelProgress)
        }
        root.find<TextView>(R.id.streakText).text =
            getString(R.string.streak_format, stats.currentStreak, stats.bestStreak)
        root.find<TextView>(R.id.dailyProgressText).text =
            getString(R.string.daily_progress_format, stats.dailyStreak)
        root.find<TextView>(R.id.accuracyText).text = getString(R.string.accuracy_format, stats.accuracy)
        root.find<ProgressBar>(R.id.accuracyProgress).apply {
            progress = stats.accuracy
            contentDescription = getString(R.string.accuracy_progress_content_description, stats.accuracy)
        }
        root.find<TextView>(R.id.totalAnswersText).text =
            getString(R.string.total_answers_format, stats.totalAnswers)
        root.find<TextView>(R.id.topicProgressText).text = UiTextFormatter.topicProgressText(this, stats)
        root.findViewById<TextView>(R.id.advancedProgressText)?.text =
            UiTextFormatter.advancedTopicProgressText(this, stats)
        root.find<TextView>(R.id.achievementsText).text = UiTextFormatter.achievementsText(this, stats)

        root.find<Button>(R.id.resetProgressButton).setOnClickListener {
            confirmResetProgress()
        }
    }

    private fun renderCountGame(screen: Screen.CountGame) {
        val view = inflateScreen(R.layout.screen_count_game)
        val game = screen.game

        view.find<Button>(R.id.backButton).setOnClickListener { viewModel.openMiniGames() }
        view.find<TextView>(R.id.countGameTitle).text =
            getString(R.string.count_game_title_format, game.roundsWon)
        view.find<TextView>(R.id.countTargetText).text =
            getString(R.string.count_target_format, game.target)
        view.find<TextView>(R.id.countItemsText).text = UiTextFormatter.countItemsText(this, game.selectedCount)
        view.find<TextView>(R.id.countSelectedText).text =
            getString(R.string.count_selected_format, game.selectedCount)

        view.find<Button>(R.id.addOneButton).setOnClickListener {
            effects.playTap()
            viewModel.addCountItems(1)
        }
        view.find<Button>(R.id.addTwoButton).setOnClickListener {
            effects.playTap()
            viewModel.addCountItems(2)
        }
        view.find<Button>(R.id.removeOneButton).setOnClickListener {
            effects.playTap()
            viewModel.addCountItems(-1)
        }
        view.find<Button>(R.id.clearButton).setOnClickListener {
            effects.playTap()
            viewModel.clearCountItems()
        }

        val checkButton = view.find<Button>(R.id.checkButton)
        if (game.feedback == null) {
            checkButton.text = getString(R.string.check_button)
            checkButton.setOnClickListener { viewModel.checkCountGame() }
        } else {
            checkButton.text = getString(R.string.new_round_button)
            checkButton.setOnClickListener { viewModel.nextCountGameRound() }
        }

        bindMiniGameFeedback(
            root = view,
            key = "count-${game.target}-${game.selectedCount}-${game.feedback}-${game.roundsWon}",
            feedback = game.feedback,
            successText = UiTextFormatter.rewardText(
                this,
                getString(R.string.count_success_title),
                game.pointsEarned,
                0,
                game.unlockedAchievements
            ),
            wrongText = getString(R.string.count_wrong_format, game.target)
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
            getString(R.string.match_game_title_format, game.roundsWon)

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
                effects.playTap()
                viewModel.selectMatchExpression(pair.id)
            }
            button.contentDescription = getString(R.string.match_expression_content_description, pair.expression)
        }

        answerButtons.zip(game.answerOptions).forEach { (button, answer) ->
            button.text = getString(R.string.integer_format, answer)
            button.contentDescription = getString(R.string.match_answer_content_description, answer)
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
                UiTextFormatter.rewardText(
                    this,
                    getString(R.string.match_round_success_title),
                    game.pointsEarned,
                    0,
                    game.unlockedAchievements
                )
            } else {
                UiTextFormatter.rewardText(
                    this,
                    getString(R.string.match_pair_success_title),
                    game.pointsEarned,
                    0,
                    game.unlockedAchievements
                )
            },
            wrongText = getString(R.string.match_wrong)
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

        val loaded = runCatching {
            imageView.setImageURI(Uri.parse(imageUri))
        }.isSuccess
        if (!loaded || imageView.drawable == null) {
            imageView.visibility = View.GONE
            imageView.setImageDrawable(null)
            textView.visibility = View.VISIBLE
            textView.text = avatarInitial(name)
            return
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

        hintButton.text = getString(if (hintVisible) R.string.hide_hint_button else R.string.hint_button)
        hintButton.setOnClickListener { viewModel.toggleHint() }
        hintText.text = problem.hint
        hintText.visibility = if (hintVisible) View.VISIBLE else View.GONE

        if (hintVisible) {
            effects.animatePop(hintText)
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
            button.text = getString(R.string.integer_format, option)
            button.contentDescription = getString(R.string.answer_option_content_description, option)
            button.isEnabled = feedback == null
            button.alpha = AnswerButtonStyle.alpha(option, problem.answer, selectedAnswer, feedback)
            button.setBackgroundResource(
                AnswerButtonStyle.background(option, problem.answer, selectedAnswer, feedback)
            )
            button.setOnClickListener { viewModel.answer(option) }

            if (feedback != null && selectedAnswer == option) {
                val key = "${problem.hashCode()}-$selectedAnswer-$feedback-answer"
                effects.animateAnswer(key, button, feedback)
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
            button.text = getString(R.string.integer_format, option)
            button.contentDescription = getString(R.string.answer_option_content_description, option)
            button.isEnabled = feedback == null
            button.alpha = AnswerButtonStyle.alpha(option, problem.answer, selectedAnswer, feedback)
            button.setBackgroundResource(
                AnswerButtonStyle.background(option, problem.answer, selectedAnswer, feedback)
            )
            button.setOnClickListener { viewModel.answer(option) }

            if (feedback != null && selectedAnswer == option) {
                val key = "advanced-${problem.expression}-$selectedAnswer-$feedback"
                effects.animateAnswer(key, button, feedback)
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
            getString(R.string.wrong_answer_format, problem.answer)
        }
        feedbackText.setBackgroundResource(
            if (feedback) R.drawable.bg_feedback_correct else R.drawable.bg_feedback_wrong
        )

        nextButton.visibility = View.VISIBLE
        nextButton.text = nextText
        nextButton.setOnClickListener { onNext() }

        val key = "${problem.hashCode()}-$selectedAnswer-$feedback-feedback"
        effects.animateFeedback(
            key = key,
            view = feedbackText,
            isCorrect = feedback,
            floatingText = if (feedback) successText.lineSequence().first() else null
        )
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

        effects.animateFeedback(
            key = key,
            view = feedbackText,
            isCorrect = feedback,
            floatingText = if (feedback) successText.lineSequence().first() else null,
            playSound = true
        )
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
            getString(R.string.wrong_answer_format, problem.answer)
        }
        feedbackText.setBackgroundResource(
            if (feedback) R.drawable.bg_feedback_correct else R.drawable.bg_feedback_wrong
        )
        nextButton.visibility = View.VISIBLE
        nextButton.setOnClickListener { viewModel.nextAdvancedProblem() }

        val key = "advanced-feedback-${problem.expression}-$selectedAnswer-$feedback"
        effects.animateFeedback(
            key = key,
            view = feedbackText,
            isCorrect = feedback,
            floatingText = if (feedback) successText.lineSequence().first() else null
        )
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
                feedbackText.text = getString(R.string.daily_already_completed)
                feedbackText.setBackgroundResource(R.drawable.bg_feedback_correct)
                homeButton.visibility = View.VISIBLE
            }
            feedback != null && selectedAnswer != null -> {
                feedbackText.visibility = View.VISIBLE
                feedbackText.text = if (feedback) {
                    successText
                } else {
                    getString(R.string.daily_wrong_format, problem.answer)
                }
                feedbackText.setBackgroundResource(
                    if (feedback) R.drawable.bg_feedback_correct else R.drawable.bg_feedback_wrong
                )
                homeButton.visibility = View.VISIBLE

                val key = "daily-${problem.hashCode()}-$selectedAnswer-$feedback"
                effects.animateFeedback(
                    key = key,
                    view = feedbackText,
                    isCorrect = feedback,
                    floatingText = if (feedback) successText.lineSequence().first() else null
                )
            }
            else -> {
                feedbackText.visibility = View.GONE
                homeButton.visibility = View.GONE
            }
        }

        homeButton.setOnClickListener { viewModel.openHome() }
    }

    private fun answerButtons(root: View): List<Button> {
        return listOf(
            root.find(R.id.answerOne),
            root.find(R.id.answerTwo),
            root.find(R.id.answerThree),
            root.find(R.id.answerFour)
        )
    }

    private fun confirmResetProgress() {
        AlertDialog.Builder(this)
            .setTitle(R.string.reset_progress_title)
            .setMessage(R.string.reset_progress_message)
            .setNegativeButton(R.string.reset_progress_cancel, null)
            .setPositiveButton(R.string.reset_progress_confirm) { _, _ ->
                viewModel.resetProgress()
            }
            .show()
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
