package com.example.mathkids

import android.content.Context

object UiTextFormatter {
    fun countItemsText(context: Context, count: Int): String {
        if (count == 0) return context.getString(R.string.count_items_empty)
        return buildString {
            repeat(count) {
                append("● ")
            }
        }.trim()
    }

    fun rewardText(
        context: Context,
        title: String,
        pointsEarned: Int,
        streakBonus: Int,
        achievements: List<Achievement>
    ): String {
        val parts = mutableListOf(context.getString(R.string.reward_points_format, title, pointsEarned))
        if (streakBonus > 0) {
            parts += context.getString(R.string.reward_streak_bonus_format, streakBonus)
        }
        if (achievements.isNotEmpty()) {
            parts += context.getString(
                R.string.reward_new_achievement_format,
                achievements.joinToString { it.title }
            )
        }
        return parts.joinToString(separator = "\n")
    }

    fun topicProgressText(context: Context, stats: ProgressStats): String {
        val lines = MathOperation.entries.map { operation ->
            context.getString(
                R.string.topic_progress_line_format,
                operation.title,
                stats.correctFor(operation),
                stats.wrongFor(operation)
            )
        }
        return "${context.getString(R.string.topic_progress_header)}\n${lines.joinToString(separator = "\n")}"
    }

    fun advancedTopicProgressText(context: Context, stats: ProgressStats): String {
        val lines = AdvancedTopic.entries.map { topic ->
            context.getString(
                R.string.topic_progress_line_format,
                topic.title,
                stats.correctFor(topic),
                stats.wrongFor(topic)
            )
        }
        return "${context.getString(R.string.advanced_topic_progress_header)}\n${lines.joinToString(separator = "\n")}"
    }

    fun achievementsText(context: Context, stats: ProgressStats): String {
        val lines = Achievement.entries.map { achievement ->
            val mark = if (achievement.isUnlocked(stats)) {
                context.getString(R.string.achievement_unlocked)
            } else {
                context.getString(R.string.achievement_locked)
            }
            context.getString(
                R.string.achievement_line_format,
                mark,
                achievement.title,
                achievement.description
            )
        }
        return "${context.getString(R.string.achievements_header)}\n${lines.joinToString(separator = "\n")}"
    }
}
