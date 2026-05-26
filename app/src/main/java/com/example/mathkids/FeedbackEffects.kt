package com.example.mathkids

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView

class FeedbackEffects(
    private val context: Context,
    private val screenContainer: () -> FrameLayout,
    private val soundPlayer: SoundPlayer,
    private val soundEnabled: () -> Boolean
) {
    private var lastAnswerAnimationKey: String? = null
    private var lastFeedbackAnimationKey: String? = null

    fun playTap() {
        if (soundEnabled()) soundPlayer.tap()
    }

    fun animateAnswer(key: String, view: View, isCorrect: Boolean) {
        if (lastAnswerAnimationKey == key) return
        lastAnswerAnimationKey = key

        if (isCorrect) animatePop(view) else animateShake(view)
        if (isCorrect) playCorrect() else playWrong()
        view.performHapticFeedback(
            if (isCorrect) HapticFeedbackConstants.VIRTUAL_KEY else HapticFeedbackConstants.LONG_PRESS
        )
    }

    fun animateFeedback(
        key: String,
        view: View,
        isCorrect: Boolean,
        floatingText: String? = null,
        playSound: Boolean = false
    ) {
        if (lastFeedbackAnimationKey == key) return
        lastFeedbackAnimationKey = key

        if (playSound) {
            if (isCorrect) playCorrect() else playWrong()
        }

        if (isCorrect) {
            animatePop(view)
            floatingText?.let(::showFloatingReward)
        } else {
            animateShake(view)
        }
    }

    fun animatePop(view: View) {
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
        val rewardView = TextView(context).apply {
            this.text = text
            setTextColor(context.getColor(R.color.ink))
            textSize = 20f
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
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
        val container = screenContainer()
        container.addView(rewardView, params)

        val fade = PropertyValuesHolder.ofFloat("alpha", 0f, 1f, 0f)
        val move = PropertyValuesHolder.ofFloat("translationY", 0f, -42f)
        ObjectAnimator.ofPropertyValuesHolder(rewardView, fade, move).apply {
            duration = 900L
            start()
        }
        rewardView.postDelayed({ runCatching { container.removeView(rewardView) } }, 950L)
    }

    private fun playCorrect() {
        if (soundEnabled()) soundPlayer.correct()
    }

    private fun playWrong() {
        if (soundEnabled()) soundPlayer.wrong()
    }
}
