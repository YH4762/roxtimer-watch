package com.younghwan.eightrhitimer.presentation

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * 진동 + 오프라인 비프음 헬퍼.
 * 어떤 기기에서도 크래시가 나지 않도록 모든 호출을 방어적으로 감쌉니다.
 */
class WatchFeedback(context: Context) {

    private val appContext = context.applicationContext

    @Volatile
    var soundEnabled: Boolean = true

    /** RACE 설정의 진동 ON/OFF. false면 vibrate/vibrateFinish 호출을 생략한다. */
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

    fun vibrate(ms: Long = 140L) {
        if (!vibrateEnabled) return
        try {
            val vibrator = obtainVibrator() ?: return
            val safeMs = ms.coerceIn(20L, 1000L)
            vibrator.vibrate(
                VibrationEffect.createOneShot(safeMs, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } catch (_: Throwable) {
            // 진동 미지원/무음 환경에서도 크래시 방지
        }
    }

    /** 완료 진동: 파형 2회 연속 진동 */
    fun vibrateFinish() {
        if (!vibrateEnabled) return
        try {
            val vibrator = obtainVibrator() ?: return
            val timings = longArrayOf(0L, 320L, 130L, 320L)
            vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
        } catch (_: Throwable) {
            // 진동 미지원/무음 환경에서도 크래시 방지
        }
    }

    /**
     * 오프라인 비프음.
     * kind: "step" | "pause" | "work" | "rest" | "finish"
     */
    fun beep(kind: String = "step") {
        if (!soundEnabled) return
        try {
            val generator = toneGenerator ?: ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85).also {
                toneGenerator = it
            }
            when (kind) {
                "finish" -> generator.startTone(ToneGenerator.TONE_PROP_BEEP2, 320)
                "pause" -> generator.startTone(ToneGenerator.TONE_PROP_ACK, 120)
                "work" -> generator.startTone(ToneGenerator.TONE_PROP_BEEP, 160)
                "rest" -> generator.startTone(ToneGenerator.TONE_PROP_ACK, 160)
                else -> generator.startTone(ToneGenerator.TONE_PROP_BEEP, 140)
            }
        } catch (_: Throwable) {
            // 무음/스피커 미지원 환경에서도 크래시 방지
        }
    }

    fun release() {
        try {
            toneGenerator?.release()
        } catch (_: Throwable) {
            // 무시
        } finally {
            toneGenerator = null
        }
    }
}
