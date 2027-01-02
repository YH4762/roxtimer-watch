package com.younghwan.eightrhitimer.phone.feedback

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Offline synthesized beep + haptic helper.
 * Uses Android ToneGenerator and Vibrator/VibratorManager with no external audio assets.
 */
class PhoneFeedback(context: Context) {

    private val appContext = context.applicationContext

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var vibrateEnabled: Boolean = true

    @Volatile
    private var toneGenerator: ToneGenerator? = null

    private fun obtainVibrator(): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun vibrate(ms: Long = 120L) {
        if (!vibrateEnabled) return
        try {
            val vibrator = obtainVibrator() ?: return
            val safeMs = ms.coerceIn(20L, 1000L)
            vibrator.vibrate(
                VibrationEffect.createOneShot(safeMs, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } catch (_: Throwable) {
            // Safe fallback on devices without vibrator.
        }
    }

    fun vibrateFinish() {
        if (!vibrateEnabled) return
        try {
            val vibrator = obtainVibrator() ?: return
            val timings = longArrayOf(0L, 300L, 120L, 300L)
            vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
        } catch (_: Throwable) {
            // Safe fallback on devices without vibrator.
        }
    }

    /**
     * Synthesized tone feedback.
     * kind: "countdown" | "go" | "step" | "pause" | "work" | "rest" | "finish"
     */
    fun beep(kind: String = "step") {
        if (!soundEnabled) return
        try {
            val generator = toneGenerator ?: ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90).also {
                toneGenerator = it
            }
            when (kind) {
                "countdown" -> generator.startTone(ToneGenerator.TONE_PROP_BEEP, 110)
                "go" -> generator.startTone(ToneGenerator.TONE_PROP_BEEP2, 260)
                "finish" -> generator.startTone(ToneGenerator.TONE_PROP_BEEP2, 340)
                "pause" -> generator.startTone(ToneGenerator.TONE_PROP_ACK, 120)
                "work" -> generator.startTone(ToneGenerator.TONE_PROP_BEEP, 180)
                "rest" -> generator.startTone(ToneGenerator.TONE_PROP_ACK, 180)
                else -> generator.startTone(ToneGenerator.TONE_PROP_BEEP, 140)
            }
        } catch (_: Throwable) {
            // Safe fallback on silent/headless devices.
        }
    }

    fun release() {
        try {
            toneGenerator?.release()
        } catch (_: Throwable) {
            // Ignore release errors.
        } finally {
            toneGenerator = null
        }
    }
}
