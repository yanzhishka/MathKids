package com.example.mathkids

import androidx.annotation.DrawableRes

object AnswerButtonStyle {
    @DrawableRes
    fun background(
        option: Int,
        correctAnswer: Int,
        selectedAnswer: Int?,
        feedback: Boolean?
    ): Int {
        return when {
            feedback == null -> R.drawable.bg_answer_default
            option == correctAnswer -> R.drawable.bg_answer_correct
            option == selectedAnswer -> R.drawable.bg_answer_wrong
            else -> R.drawable.bg_answer_default
        }
    }

    fun alpha(
        option: Int,
        correctAnswer: Int,
        selectedAnswer: Int?,
        feedback: Boolean?
    ): Float {
        return if (feedback != null && option != correctAnswer && option != selectedAnswer) {
            0.55f
        } else {
            1f
        }
    }
}
