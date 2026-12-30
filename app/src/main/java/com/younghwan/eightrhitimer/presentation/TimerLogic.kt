package com.younghwan.eightrhitimer.presentation

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/** 16개 일반명 스테이션 (상표 문자열 없음) */
val RACE_STAGES: List<String> = listOf(
    "RUN 1", "SKI ERG", "RUN 2", "SLED PUSH",
    "RUN 3", "SLED PULL", "RUN 4", "BURPEE JUMP",
    "RUN 5", "ROW", "RUN 6", "FARMER CARRY",
    "RUN 7", "LUNGES", "RUN 8", "WALL BALLS"
)

data class Lap(
    val stage: Int,
    val name: String,
    val lapMs: Long,
    val totalMs: Long
)

enum class SummaryKind { RACE, HIIT }

data class SummaryData(
    val kind: SummaryKind,
    val totalMs: Long,
    val title: String,
    val subtitle: String,
    val laps: List<Lap> = emptyList()
)

/**
 * RACE 타이머: SystemClock.elapsedRealtime() 기반 절대시각 타이머.
 * 일시정지 시 누적 시간을 저장하므로 화면이 꺼졌다 켜지거나 백그라운드에 다녀와도 시간이 정확합니다.
 */
class RaceTimerState {
    var stageIndex by mutableIntStateOf(0)
    var paused by mutableStateOf(false)
    var accumulatedMs by mutableLongStateOf(0L)
    var startElapsed by mutableLongStateOf(SystemClock.elapsedRealtime())
    var lastLapTotalMs by mutableLongStateOf(0L)
    val laps = mutableStateListOf<Lap>()

    fun elapsed(now: Long): Long =
        if (paused) accumulatedMs else (accumulatedMs + (now - startElapsed)).coerceAtLeast(0L)

    fun pause(now: Long) {
        if (!paused) {
            accumulatedMs = elapsed(now)
            paused = true
        }
    }

    fun resume(now: Long) {
        if (paused) {
            startElapsed = now - accumulatedMs
            paused = false
        }
    }

    /** 현재 스테이션 랩을 기록하고 다음 스테이션으로 이동. 마지막 스테이션이었으면 true. */
    fun recordLap(now: Long): Boolean {
        val total = elapsed(now)
        val lapMs = (total - lastLapTotalMs).coerceAtLeast(0L)
        laps.add(Lap(stage = stageIndex + 1, name = RACE_STAGES[stageIndex], lapMs = lapMs, totalMs = total))
        lastLapTotalMs = total
        return if (stageIndex < RACE_STAGES.lastIndex) {
            stageIndex += 1
            false
        } else {
            true
        }
    }
}

data class HiitSettings(
    val rounds: Int = 8,
    val workSec: Int = 40,
    val restSec: Int = 20
) {
    fun shortLabel(): String = "${rounds}×${workSec}s/${restSec}s"

    /** 마지막 라운드 뒤에는 휴식 없이 끝나므로 예상 총 시간에서도 마지막 휴식을 제외한다. */
    val estimatedTotalMs: Long
        get() = rounds * workSec * 1000L + (rounds - 1).coerceAtLeast(0) * restSec * 1000L
}

object HiitPrefs {
    private const val PREFS_NAME = "hiit_settings"
    private const val KEY_ROUNDS = "rounds"
    private const val KEY_WORK = "work_sec"
    private const val KEY_REST = "rest_sec"

    const val MIN_ROUNDS = 1
    const val MAX_ROUNDS = 30
    const val MIN_WORK = 5
    const val MAX_WORK = 300
    const val MIN_REST = 0
    const val MAX_REST = 180

    const val DEFAULT_ROUNDS = 8
    const val DEFAULT_WORK = 40
    const val DEFAULT_REST = 20

    fun load(context: Context): HiitSettings {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            HiitSettings(
                rounds = prefs.getInt(KEY_ROUNDS, DEFAULT_ROUNDS).coerceIn(MIN_ROUNDS, MAX_ROUNDS),
                workSec = prefs.getInt(KEY_WORK, DEFAULT_WORK).coerceIn(MIN_WORK, MAX_WORK),
                restSec = prefs.getInt(KEY_REST, DEFAULT_REST).coerceIn(MIN_REST, MAX_REST)
            )
        } catch (_: Throwable) {
            HiitSettings()
        }
    }

    fun save(context: Context, settings: HiitSettings) {
        try {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_ROUNDS, settings.rounds)
                .putInt(KEY_WORK, settings.workSec)
                .putInt(KEY_REST, settings.restSec)
                .apply()
        } catch (_: Throwable) {
            // 저장 실패해도 앱 동작에는 영향 없음
        }
    }
}

enum class PhaseKind { WORK, REST }

data class HiitPhase(
    val kind: PhaseKind,
    val round: Int,
    val durationMs: Long
)

/**
 * HIIT 타이머: SystemClock.elapsedRealtime() 기반 절대시각 카운트다운.
 * 틱이 늦어지거나 화면이 꺼졌다 켜져도 경과 시간으로 현재 라운드/페이즈/남은 초를 다시 계산합니다.
 */
class HiitRunState(settings: HiitSettings) {

    val phases: List<HiitPhase> = buildList {
        for (round in 1..settings.rounds) {
            add(HiitPhase(PhaseKind.WORK, round, settings.workSec * 1000L))
            if (round < settings.rounds && settings.restSec > 0) {
                add(HiitPhase(PhaseKind.REST, round, settings.restSec * 1000L))
            }
        }
    }

    var phaseIndex by mutableIntStateOf(0)
    var paused by mutableStateOf(false)
    var phaseStartElapsed by mutableLongStateOf(SystemClock.elapsedRealtime())
    var pausedHeldMs by mutableLongStateOf(0L)
    var completedMs by mutableLongStateOf(0L)

    val finished: Boolean get() = phaseIndex >= phases.size

    val current: HiitPhase get() = phases[phaseIndex.coerceIn(0, phases.lastIndex)]

    fun phaseElapsed(now: Long): Long =
        if (paused) pausedHeldMs else (now - phaseStartElapsed).coerceAtLeast(0L)

    fun pause(now: Long) {
        if (!paused && !finished) {
            pausedHeldMs = (now - phaseStartElapsed).coerceAtLeast(0L).coerceAtMost(current.durationMs)
            paused = true
        }
    }

    fun resume(now: Long) {
        if (paused) {
            phaseStartElapsed = now - pausedHeldMs
            paused = false
        }
    }

    /** 경과 시간만큼 페이즈를 넘기고, 넘긴 페이즈 수를 반환한다. */
    fun advanceIfNeeded(now: Long): Int {
        if (paused) return 0
        var transitions = 0
        while (phaseIndex < phases.size) {
            val phase = phases[phaseIndex]
            if (now - phaseStartElapsed < phase.durationMs) break
            completedMs += phase.durationMs
            phaseStartElapsed += phase.durationMs
            phaseIndex += 1
            transitions += 1
        }
        return transitions
    }
}

fun formatSeconds(totalSec: Long): String {
    val safe = totalSec.coerceAtLeast(0L)
    val hours = safe / 3600L
    val minutes = (safe % 3600L) / 60L
    val seconds = safe % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

/** 경과 시간 표시용 (내림) */
fun formatElapsed(ms: Long): String = formatSeconds(ms.coerceAtLeast(0L) / 1000L)

/** 카운트다운 표시용 (올림) */
fun formatCountdown(remainingMs: Long): String {
    val sec = (remainingMs.coerceAtLeast(0L) + 999L) / 1000L
    return formatSeconds(sec)
}
