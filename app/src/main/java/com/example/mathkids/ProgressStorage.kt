package com.example.mathkids

import android.content.Context

// SharedPreferences достаточно: прогресс маленький и нужен сразу при старте.
class ProgressStorage(context: Context) {
    private val preferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): ProgressStats {
        return ProgressStats(
            correctAnswers = preferences.getInt(KEY_CORRECT, 0),
            wrongAnswers = preferences.getInt(KEY_WRONG, 0),
            points = preferences.getInt(KEY_POINTS, 0),
            currentStreak = preferences.getInt(KEY_CURRENT_STREAK, 0),
            bestStreak = preferences.getInt(KEY_BEST_STREAK, 0),
            dailyCompletedDate = preferences.getString(KEY_DAILY_COMPLETED_DATE, null),
            dailyStreak = preferences.getInt(KEY_DAILY_STREAK, 0),
            topicCorrect = MathOperation.entries.associateWith { operation ->
                preferences.getInt(operationKey(operation, KEY_TOPIC_CORRECT), 0)
            },
            topicWrong = MathOperation.entries.associateWith { operation ->
                preferences.getInt(operationKey(operation, KEY_TOPIC_WRONG), 0)
            },
            advancedTopicCorrect = AdvancedTopic.entries.associateWith { topic ->
                preferences.getInt(advancedTopicKey(topic, KEY_TOPIC_CORRECT), 0)
            },
            advancedTopicWrong = AdvancedTopic.entries.associateWith { topic ->
                preferences.getInt(advancedTopicKey(topic, KEY_TOPIC_WRONG), 0)
            }
        )
    }

    fun recordAnswer(
        operation: MathOperation,
        isCorrect: Boolean,
        difficulty: Difficulty
    ): AnswerResult {
        val current = load()
        val newStreak = if (isCorrect) current.currentStreak + 1 else 0

        // Каждые несколько правильных ответов подряд дают маленький бонус.
        val streakBonus = if (isCorrect && newStreak % STREAK_BONUS_STEP == 0) {
            difficulty.streakBonusPoints
        } else {
            0
        }
        val pointsEarned = if (isCorrect) {
            difficulty.pointsForCorrectAnswer + streakBonus
        } else {
            0
        }

        val updated = if (isCorrect) {
            current.copy(
                correctAnswers = current.correctAnswers + 1,
                points = current.points + pointsEarned,
                currentStreak = newStreak,
                bestStreak = maxOf(current.bestStreak, newStreak),
                topicCorrect = current.topicCorrect.addOne(operation)
            )
        } else {
            current.copy(
                wrongAnswers = current.wrongAnswers + 1,
                currentStreak = 0,
                topicWrong = current.topicWrong.addOne(operation)
            )
        }
        save(updated)
        return AnswerResult(
            stats = updated,
            pointsEarned = pointsEarned,
            streakBonus = streakBonus,
            unlockedAchievements = newlyUnlockedAchievements(current, updated)
        )
    }

    fun recordAdvancedAnswer(topic: AdvancedTopic, isCorrect: Boolean): AnswerResult {
        val current = load()
        val newStreak = if (isCorrect) current.currentStreak + 1 else 0
        val streakBonus = if (isCorrect && newStreak % STREAK_BONUS_STEP == 0) {
            Difficulty.HARD.streakBonusPoints
        } else {
            0
        }
        val pointsEarned = if (isCorrect) {
            ADVANCED_POINTS + streakBonus
        } else {
            0
        }

        val updated = if (isCorrect) {
            current.copy(
                correctAnswers = current.correctAnswers + 1,
                points = current.points + pointsEarned,
                currentStreak = newStreak,
                bestStreak = maxOf(current.bestStreak, newStreak),
                advancedTopicCorrect = current.advancedTopicCorrect.addOne(topic)
            )
        } else {
            current.copy(
                wrongAnswers = current.wrongAnswers + 1,
                currentStreak = 0,
                advancedTopicWrong = current.advancedTopicWrong.addOne(topic)
            )
        }

        save(updated)
        return AnswerResult(
            stats = updated,
            pointsEarned = pointsEarned,
            streakBonus = streakBonus,
            unlockedAchievements = newlyUnlockedAchievements(current, updated)
        )
    }

    fun recordDailyChallenge(
        operation: MathOperation,
        isCorrect: Boolean,
        dateKey: String,
        yesterdayKey: String
    ): AnswerResult {
        val current = load()
        if (current.isDailyCompleted(dateKey)) {
            return AnswerResult(
                stats = current,
                pointsEarned = 0,
                streakBonus = 0,
                unlockedAchievements = emptyList()
            )
        }

        val newStreak = if (isCorrect) current.currentStreak + 1 else 0
        val dailyStreak = if (isCorrect) {
            if (current.dailyCompletedDate == yesterdayKey) current.dailyStreak + 1 else 1
        } else {
            current.dailyStreak
        }
        val pointsEarned = if (isCorrect) DAILY_BONUS_POINTS else 0

        val updated = if (isCorrect) {
            current.copy(
                correctAnswers = current.correctAnswers + 1,
                points = current.points + pointsEarned,
                currentStreak = newStreak,
                bestStreak = maxOf(current.bestStreak, newStreak),
                dailyCompletedDate = dateKey,
                dailyStreak = dailyStreak,
                topicCorrect = current.topicCorrect.addOne(operation)
            )
        } else {
            current.copy(
                wrongAnswers = current.wrongAnswers + 1,
                currentStreak = 0,
                topicWrong = current.topicWrong.addOne(operation)
            )
        }

        save(updated)
        return AnswerResult(
            stats = updated,
            pointsEarned = pointsEarned,
            streakBonus = 0,
            unlockedAchievements = newlyUnlockedAchievements(current, updated)
        )
    }

    fun reset(): ProgressStats {
        preferences.edit().clear().apply()
        return ProgressStats()
    }

    private fun save(stats: ProgressStats) {
        preferences.edit()
            .putInt(KEY_CORRECT, stats.correctAnswers)
            .putInt(KEY_WRONG, stats.wrongAnswers)
            .putInt(KEY_POINTS, stats.points)
            .putInt(KEY_CURRENT_STREAK, stats.currentStreak)
            .putInt(KEY_BEST_STREAK, stats.bestStreak)
            .putString(KEY_DAILY_COMPLETED_DATE, stats.dailyCompletedDate)
            .putInt(KEY_DAILY_STREAK, stats.dailyStreak)
            .also { editor ->
                MathOperation.entries.forEach { operation ->
                    editor.putInt(
                        operationKey(operation, KEY_TOPIC_CORRECT),
                        stats.correctFor(operation)
                    )
                    editor.putInt(
                        operationKey(operation, KEY_TOPIC_WRONG),
                        stats.wrongFor(operation)
                    )
                }
                AdvancedTopic.entries.forEach { topic ->
                    editor.putInt(
                        advancedTopicKey(topic, KEY_TOPIC_CORRECT),
                        stats.correctFor(topic)
                    )
                    editor.putInt(
                        advancedTopicKey(topic, KEY_TOPIC_WRONG),
                        stats.wrongFor(topic)
                    )
                }
            }
            .apply()
    }

    private fun Map<MathOperation, Int>.addOne(operation: MathOperation): Map<MathOperation, Int> {
        return toMutableMap().apply {
            this[operation] = (this[operation] ?: 0) + 1
        }
    }

    private fun Map<AdvancedTopic, Int>.addOne(topic: AdvancedTopic): Map<AdvancedTopic, Int> {
        return toMutableMap().apply {
            this[topic] = (this[topic] ?: 0) + 1
        }
    }

    private fun newlyUnlockedAchievements(
        oldStats: ProgressStats,
        newStats: ProgressStats
    ): List<Achievement> {
        return Achievement.entries.filter { achievement ->
            !achievement.isUnlocked(oldStats) && achievement.isUnlocked(newStats)
        }
    }

    private fun operationKey(operation: MathOperation, suffix: String): String {
        // Храним статистику по темам отдельными ключами.
        return "${operation.name.lowercase()}_$suffix"
    }

    private fun advancedTopicKey(topic: AdvancedTopic, suffix: String): String {
        return "advanced_${topic.name.lowercase()}_$suffix"
    }

    private companion object {
        const val PREFS_NAME = "math_kids_progress"
        const val KEY_CORRECT = "correct_answers"
        const val KEY_WRONG = "wrong_answers"
        const val KEY_POINTS = "points"
        const val KEY_CURRENT_STREAK = "current_streak"
        const val KEY_BEST_STREAK = "best_streak"
        const val KEY_DAILY_COMPLETED_DATE = "daily_completed_date"
        const val KEY_DAILY_STREAK = "daily_streak"
        const val KEY_TOPIC_CORRECT = "correct"
        const val KEY_TOPIC_WRONG = "wrong"
        const val STREAK_BONUS_STEP = 3
        const val DAILY_BONUS_POINTS = 30
        const val ADVANCED_POINTS = 30
    }
}
