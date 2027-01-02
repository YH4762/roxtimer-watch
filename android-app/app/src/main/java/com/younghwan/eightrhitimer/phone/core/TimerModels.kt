package com.younghwan.eightrhitimer.phone.core

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

enum class TimerPhase {
    IDLE,
    COUNTDOWN,
    RUNNING,
    PAUSED,
    FINISH
}

enum class RaceMode(val label: String, val shortLabel: String, val stations: List<String>) {
    FULL16("RACE 16", "16-STAGE", RACE_STAGES),
    STRENGTH8("RACE 8", "8-STATION", STRENGTH_STATIONS)
}

enum class GuardMode(val label: String, val hint: String) {
    SLIDE_ALL("전부 밀기", "오른쪽으로 밀어서 실행"),
    DOUBLE_TAP("두 번 탭", "두 번 탭해야 실행 (x2)"),
    SINGLE_TAP("한 번 탭", "한 번 탭하면 바로 실행")
}

data class RaceStage(
    val number: Int,
    val name: String,
    val isRun: Boolean = name.startsWith("RUN")
)

data class RaceSettings(
    val mode: RaceMode = RaceMode.FULL16,
    val startStation: Int = 1,
    val runDistanceM: Int = RaceLimits.DEFAULT_RUN_DISTANCE_M,
    val countdownEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true,
    val enabledStations: List<Boolean> = List(RaceLimits.FULL_STAGE_COUNT) { true },
    val guardMode: GuardMode = GuardMode.SLIDE_ALL
) {
    val modeIndices: List<Int>
        get() = when (mode) {
            RaceMode.FULL16 -> (0 until RaceLimits.FULL_STAGE_COUNT).toList()
            RaceMode.STRENGTH8 -> (0 until RaceLimits.FULL_STAGE_COUNT).filter { it % 2 == 1 }
        }

    fun isStageEnabled(index: Int): Boolean = enabledStations.getOrElse(index) { true }

    val enabledModeIndices: List<Int>
        get() = modeIndices.filter { isStageEnabled(it) }

    val maxStation: Int
        get() = enabledModeIndices.size

    fun stageLabel(index: Int): String {
        val raw = RACE_STAGES.getOrElse(index) { "" }
        return if (raw.startsWith("RUN")) "$raw · ${runDistanceM}m" else raw
    }

    val startStationName: String
        get() {
            val s = startStation.coerceIn(1, maxStation.coerceAtLeast(1))
            val idx = enabledModeIndices.getOrNull(s - 1) ?: return ""
            return stageLabel(idx)
        }

    val activeStageItems: List<RaceStage>
        get() {
            val s = startStation.coerceIn(1, maxStation.coerceAtLeast(1))
            return enabledModeIndices.drop(s - 1).mapIndexed { i, idx ->
                val raw = RACE_STAGES.getOrElse(idx) { "" }
                RaceStage(
                    number = s + i,
                    name = stageLabel(idx),
                    isRun = raw.startsWith("RUN")
                )
            }
        }

    /** Keeps at least 1 station enabled inside the current mode. */
    fun toggleStation(index: Int): RaceSettings {
        if (index !in 0 until RaceLimits.FULL_STAGE_COUNT) return this
        val cur = normalized()
        val list = cur.enabledStations.toMutableList()
        if (list[index]) {
            val enabledCount = cur.modeIndices.count { list[it] }
            if (enabledCount <= 1) return cur
            list[index] = false
        } else {
            list[index] = true
        }
        return cur.copy(enabledStations = list).normalized()
    }

    fun normalized(): RaceSettings {
        val fixed = List(RaceLimits.FULL_STAGE_COUNT) { i -> enabledStations.getOrElse(i) { true } }
        val modeIdx = when (mode) {
            RaceMode.FULL16 -> (0 until RaceLimits.FULL_STAGE_COUNT).toList()
            RaceMode.STRENGTH8 -> (0 until RaceLimits.FULL_STAGE_COUNT).filter { it % 2 == 1 }
        }
        val safeEnabled = if (modeIdx.none { fixed[it] }) {
            fixed.toMutableList().also { m -> m[modeIdx.first()] = true }
        } else {
            fixed
        }
        val max = modeIdx.count { safeEnabled[it] }.coerceAtLeast(1)
        val safeStart = startStation.coerceIn(1, max)
        val safeDistance = if (runDistanceM in RaceLimits.RUN_DISTANCE_OPTIONS) {
            runDistanceM
        } else {
            RaceLimits.DEFAULT_RUN_DISTANCE_M
        }
        return copy(
            startStation = safeStart,
            runDistanceM = safeDistance,
            enabledStations = safeEnabled
        )
    }

    fun toEnabledMask(): Int {
        var mask = 0
        normalized().enabledStations.forEachIndexed { i, on ->
            if (on) mask = mask or (1 shl i)
        }
        return mask
    }

    fun homeRaceLabel(): String {
        val s = normalized()
        return if (s.startStation > 1) {
            "${s.maxStation}-STAGE · FROM #${s.startStation}"
        } else {
            "${s.maxStation}-STAGE · ${s.runDistanceM}m"
        }
    }

    companion object {
        const val FULL_MASK = 0xFFFF

        fun enabledListFromMask(mask: Int): List<Boolean> =
            List(RaceLimits.FULL_STAGE_COUNT) { i -> ((mask shr i) and 1) == 1 }
    }
}

private fun snapToStep(value: Int, step: Int, min: Int, max: Int): Int {
    val clamped = value.coerceIn(min, max)
    val snapped = min + (((clamped - min).toFloat() / step).roundToInt()) * step
    return snapped.coerceIn(min, max)
}

data class HiitSettings(
    val rounds: Int = HiitLimits.DEFAULT_ROUNDS,
    val workSec: Int = HiitLimits.DEFAULT_WORK_SEC,
    val restSec: Int = HiitLimits.DEFAULT_REST_SEC,
    val countdownEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true
) {
    fun normalized(): HiitSettings = copy(
        rounds = rounds.coerceIn(HiitLimits.ROUNDS_MIN, HiitLimits.ROUNDS_MAX),
        workSec = snapToStep(workSec, HiitLimits.WORK_STEP, HiitLimits.WORK_MIN, HiitLimits.WORK_MAX),
        restSec = snapToStep(restSec, HiitLimits.REST_STEP, HiitLimits.REST_MIN, HiitLimits.REST_MAX)
    )

    fun shortLabel(): String = "${rounds}×${workSec}s/${restSec}s"

    fun recordDetail(): String = "${rounds}R · ${workSec}s/${restSec}s"

    val estimatedTotalMs: Long
        get() {
            val s = normalized()
            return s.rounds * s.workSec * 1000L + (s.rounds - 1).coerceAtLeast(0) * s.restSec * 1000L
        }
}

data class AppSettings(
    val soundEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true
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
    val laps: List<Lap> = emptyList(),
    val modeLabel: String = if (kind == SummaryKind.RACE) "RACE 16" else "HIIT",
    val detail: String = "",
    val id: Long = System.currentTimeMillis()
)

enum class PhaseKind { WORK, REST }

data class HiitPhase(
    val kind: PhaseKind,
    val round: Int,
    val durationMs: Long
)

data class WorkoutLap(
    val name: String,
    val lapMs: Long
)

data class WorkoutRecord(
    val id: Long,
    val dateKey: String,
    val timeLabel: String,
    val mode: String,
    val totalMs: Long,
    val detail: String,
    val laps: List<WorkoutLap> = emptyList()
)

private val RECORD_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
private val RECORD_TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

fun recordFromSummary(
    data: SummaryData,
    zoneId: ZoneId = ZoneId.systemDefault()
): WorkoutRecord {
    val zdt = Instant.ofEpochMilli(data.id).atZone(zoneId)
    return WorkoutRecord(
        id = data.id,
        dateKey = zdt.format(RECORD_DATE_FMT),
        timeLabel = zdt.format(RECORD_TIME_FMT),
        mode = data.modeLabel,
        totalMs = data.totalMs,
        detail = data.detail,
        laps = data.laps.map { WorkoutLap(name = it.name, lapMs = it.lapMs) }
    )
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

/** Elapsed clock (floor to whole seconds). */
fun formatElapsed(ms: Long): String = formatSeconds(ms.coerceAtLeast(0L) / 1000L)

/** Countdown clock (ceil to whole seconds). */
fun formatCountdown(remainingMs: Long): String {
    val sec = (remainingMs.coerceAtLeast(0L) + 999L) / 1000L
    return formatSeconds(sec)
}
