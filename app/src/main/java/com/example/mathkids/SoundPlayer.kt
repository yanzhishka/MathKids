package com.example.mathkids

import android.media.AudioManager
import android.media.ToneGenerator

// Простые сигналы работают без дополнительных raw-ресурсов.
class SoundPlayer {
    private val toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 70)

    fun correct() {
        toneGenerator.startTone(ToneGenerator.TONE_PROP_ACK, 140)
    }

    fun wrong() {
        toneGenerator.startTone(ToneGenerator.TONE_PROP_NACK, 180)
    }

    fun tap() {
        toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 60)
    }

    fun release() {
        toneGenerator.release()
    }
}
