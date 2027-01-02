package com.younghwan.eightrhitimer.phone.core

/** Events emitted by timer engines for UI/sound/haptic feedback. */
sealed interface TimerEvent {
    data object CountdownStarted : TimerEvent
    data class CountdownTick(val secondsLeft: Int) : TimerEvent
    data object Go : TimerEvent
    data class StageChanged(val stageIndex: Int, val stageName: String) : TimerEvent
    data class PhaseChanged(val phaseIndex: Int, val kind: PhaseKind, val round: Int) : TimerEvent
    data object Paused : TimerEvent
    data object Resumed : TimerEvent
    data object Finished : TimerEvent
}

data class RaceSnapshot(
    val phase: TimerPhase,
    val stageIndex: Int,
    val totalStages: Int,
    val currentStage: RaceStage,
    val nextStageName: String,
    val isLastStage: Boolean,
    val stageElapsedMs: Long,
    val totalElapsedMs: Long,
    val lastLapMs: Long,
    val countdownSec: Int,
    val showGo: Boolean,
    val laps: List<Lap>
)

/**
 * Pure Kotlin timestamp-delta RACE timer engine.
 *
 * Elapsed values are always derived from monotonic clock deltas (never summed from ticks).
 * Pauses shift the start anchors forward so screen-off or background delays cannot cause drift.
 */
class RaceTimerEngine(
    stages: List<RaceStage>,
    private val countdownEnabled: Boolean = true,
    private val countdownMs: Long = CountdownDefaults.DURATION_MS,
    private val goFlashMs: Long = CountdownDefaults.GO_FLASH_MS
) {
    val stages: List<RaceStage> = stages.ifEmpty {
        listOf(RaceStage(number = 1, name = RACE_STAGES.first()))
    }

    var phase: TimerPhase = TimerPhase.IDLE
        private set

    var stageIndex: Int = 0
        private set

    private var countdownStartedAtMs: Long = 0L
    private var sessionStartedAtMs: Long = 0L
    private var stageStartedAtMs: Long = 0L
    private var pausedAtMs: Long = 0L
    private var finishedAtMs: Long = 0L
    private var finishedEarly: Boolean = false
    private var lastCountdownSecond: Int? = null
    private var goSignaled: Boolean = false

    private val _laps = mutableListOf<Lap>()
    val laps: List<Lap> get() = _laps.toList()

    private fun refNow(nowMs: Long): Long = when (phase) {
        TimerPhase.PAUSED -> pausedAtMs
        TimerPhase.FINISH -> finishedAtMs
        else -> nowMs
    }

    fun elapsedMs(nowMs: Long): Long {
        if (phase == TimerPhase.IDLE || phase == TimerPhase.COUNTDOWN) return 0L
        return (refNow(nowMs) - sessionStartedAtMs).coerceAtLeast(0L)
    }

    fun stageElapsedMs(nowMs: Long): Long {
        if (phase == TimerPhase.IDLE || phase == TimerPhase.COUNTDOWN) return 0L
        return (refNow(nowMs) - stageStartedAtMs).coerceAtLeast(0L)
    }

    private fun enterRunning(atMs: Long) {
        phase = TimerPhase.RUNNING
        stageIndex = 0
        _laps.clear()
        sessionStartedAtMs = atMs
        stageStartedAtMs = atMs
        pausedAtMs = 0L
        finishedAtMs = 0L
        finishedEarly = false
    }

    fun start(nowMs: Long): List<TimerEvent> {
        if (phase != TimerPhase.IDLE) return emptyList()
        return if (countdownEnabled && countdownMs > 0L) {
            phase = TimerPhase.COUNTDOWN
            countdownStartedAtMs = nowMs
            lastCountdownSecond = null
            goSignaled = false
            listOf(TimerEvent.CountdownStarted)
        } else {
            enterRunning(nowMs)
            goSignaled = true
            listOf(TimerEvent.Go)
        }
    }

    fun skipCountdown(nowMs: Long): List<TimerEvent> {
        if (phase != TimerPhase.COUNTDOWN) return emptyList()
        enterRunning(nowMs)
        goSignaled = true
        return listOf(TimerEvent.Go)
    }

    fun update(nowMs: Long): List<TimerEvent> {
        if (phase != TimerPhase.COUNTDOWN) return emptyList()
        val events = mutableListOf<TimerEvent>()
        val elapsed = (nowMs - countdownStartedAtMs).coerceAtLeast(0L)
        if (elapsed < countdownMs) {
            val secLeft = (((countdownMs - elapsed) + 999L) / 1000L).toInt()
            if (secLeft != lastCountdownSecond) {
                lastCountdownSecond = secLeft
                events.add(TimerEvent.CountdownTick(secLeft))
            }
            return events
        }
        if (!goSignaled) {
            goSignaled = true
            events.add(TimerEvent.Go)
        }
        if (elapsed >= countdownMs + goFlashMs) {
            val boundary = countdownStartedAtMs + countdownMs + goFlashMs
            enterRunning(boundary)
        }
        return events
    }

    fun pause(nowMs: Long): List<TimerEvent> {
        if (phase != TimerPhase.RUNNING) return emptyList()
        pausedAtMs = nowMs
        phase = TimerPhase.PAUSED
        return listOf(TimerEvent.Paused)
    }

    fun resume(nowMs: Long): List<TimerEvent> {
        if (phase != TimerPhase.PAUSED) return emptyList()
        val pauseDelta = (nowMs - pausedAtMs).coerceAtLeast(0L)
        sessionStartedAtMs += pauseDelta
        stageStartedAtMs += pauseDelta
        pausedAtMs = 0L
        phase = TimerPhase.RUNNING
        return listOf(TimerEvent.Resumed)
    }

    fun togglePause(nowMs: Long): List<TimerEvent> = when (phase) {
        TimerPhase.RUNNING -> pause(nowMs)
        TimerPhase.PAUSED -> resume(nowMs)
        else -> emptyList()
    }

    /** Records current stage lap and moves to next stage, or finishes on the last stage. */
    fun nextStage(nowMs: Long): List<TimerEvent> {
        if (phase != TimerPhase.RUNNING) return emptyList()
        val total = (nowMs - sessionStartedAtMs).coerceAtLeast(0L)
        val lap = (nowMs - stageStartedAtMs).coerceAtLeast(0L)
        val current = stages[stageIndex]
        _laps.add(
            Lap(
                stage = current.number,
                name = current.name,
                lapMs = lap,
                totalMs = total
            )
        )
        return if (stageIndex < stages.lastIndex) {
            stageIndex += 1
            stageStartedAtMs = nowMs
            listOf(TimerEvent.StageChanged(stageIndex, stages[stageIndex].name))
        } else {
            phase = TimerPhase.FINISH
            finishedAtMs = nowMs
            pausedAtMs = 0L
            finishedEarly = false
            listOf(TimerEvent.Finished)
        }
    }

    /** Early finish from RUNNING or PAUSED; records the active partial stage as the final lap. */
    fun finishNow(nowMs: Long): List<TimerEvent> {
        if (phase != TimerPhase.RUNNING && phase != TimerPhase.PAUSED) return emptyList()
        val at = if (phase == TimerPhase.PAUSED) pausedAtMs else nowMs
        val total = (at - sessionStartedAtMs).coerceAtLeast(0L)
        val lap = (at - stageStartedAtMs).coerceAtLeast(0L)
        val current = stages[stageIndex.coerceIn(0, stages.lastIndex)]
        _laps.add(
            Lap(
                stage = current.number,
                name = current.name,
                lapMs = lap,
                totalMs = total
            )
        )
        phase = TimerPhase.FINISH
        finishedAtMs = at
        pausedAtMs = 0L
        finishedEarly = true
        return listOf(TimerEvent.Finished)
    }

    fun snapshot(nowMs: Long): RaceSnapshot {
        val safeIdx = stageIndex.coerceIn(0, stages.lastIndex)
        val current = stages[safeIdx]
        val next = stages.getOrNull(safeIdx + 1)
        var countdownSec = 0
        var showGo = false
        if (phase == TimerPhase.COUNTDOWN) {
            val elapsed = (nowMs - countdownStartedAtMs).coerceAtLeast(0L)
            if (elapsed < countdownMs) {
                countdownSec = (((countdownMs - elapsed) + 999L) / 1000L).toInt()
            } else {
                showGo = true
            }
        }
        return RaceSnapshot(
            phase = phase,
            stageIndex = safeIdx,
            totalStages = stages.size,
            currentStage = current,
            nextStageName = next?.name.orEmpty(),
            isLastStage = safeIdx == stages.lastIndex,
            stageElapsedMs = stageElapsedMs(nowMs),
            totalElapsedMs = elapsedMs(nowMs),
            lastLapMs = _laps.lastOrNull()?.lapMs ?: 0L,
            countdownSec = countdownSec,
            showGo = showGo,
            laps = _laps.toList()
        )
    }

    fun toSummary(
        modeLabel: String,
        detail: String,
        finishedEpochMs: Long = System.currentTimeMillis()
    ): SummaryData {
        val total = if (phase == TimerPhase.FINISH) {
            (finishedAtMs - sessionStartedAtMs).coerceAtLeast(0L)
        } else {
            _laps.lastOrNull()?.totalMs ?: 0L
        }
        val isCompleted = !finishedEarly && _laps.size >= stages.size
        return SummaryData(
            kind = SummaryKind.RACE,
            totalMs = total,
            title = if (isCompleted) "RACE COMPLETE" else "RACE STOPPED",
            subtitle = "${_laps.size} / ${stages.size} STAGES",
            laps = _laps.toList(),
            modeLabel = modeLabel,
            detail = detail,
            completed = isCompleted,
            id = finishedEpochMs
        )
    }
}

data class HiitSnapshot(
    val phase: TimerPhase,
    val phaseIndex: Int,
    val totalPhases: Int,
    val currentPhase: HiitPhase,
    val totalRounds: Int,
    val nextPhaseLabel: String,
    val phaseElapsedMs: Long,
    val phaseRemainingMs: Long,
    val totalElapsedMs: Long,
    val estimatedTotalMs: Long,
    val countdownSec: Int,
    val showGo: Boolean,
    val laps: List<Lap>
)

/**
 * Pure Kotlin timestamp-delta HIIT interval timer engine.
 *
 * Uses exact phase boundary advancement so delayed ticks or background resume
 * stay completely accurate across WORK/REST transitions and round counts.
 */
class HiitTimerEngine(
    rawSettings: HiitSettings,
    private val countdownEnabled: Boolean = rawSettings.countdownEnabled,
    private val countdownMs: Long = CountdownDefaults.DURATION_MS,
    private val goFlashMs: Long = CountdownDefaults.GO_FLASH_MS
) {
    val settings: HiitSettings = rawSettings.normalized()

    val phases: List<HiitPhase> = buildList {
        for (round in 1..settings.rounds) {
            add(HiitPhase(PhaseKind.WORK, round, settings.workSec * 1000L))
            if (round < settings.rounds && settings.restSec > 0) {
                add(HiitPhase(PhaseKind.REST, round, settings.restSec * 1000L))
            }
        }
    }

    var phase: TimerPhase = TimerPhase.IDLE
        private set

    var phaseIndex: Int = 0
        private set

    private var countdownStartedAtMs: Long = 0L
    private var sessionStartedAtMs: Long = 0L
    private var phaseStartedAtMs: Long = 0L
    private var pausedAtMs: Long = 0L
    private var finishedAtMs: Long = 0L
    private var finishedEarly: Boolean = false
    private var lastCountdownSecond: Int? = null
    private var goSignaled: Boolean = false

    private val _laps = mutableListOf<Lap>()
    val laps: List<Lap> get() = _laps.toList()

    private fun refNow(nowMs: Long): Long = when (phase) {
        TimerPhase.PAUSED -> pausedAtMs
        TimerPhase.FINISH -> finishedAtMs
        else -> nowMs
    }

    private fun phaseLabel(index: Int): String {
        val p = phases.getOrNull(index) ?: return ""
        return "R${p.round} ${p.kind.name}"
    }

    fun elapsedMs(nowMs: Long): Long {
        if (phase == TimerPhase.IDLE || phase == TimerPhase.COUNTDOWN) return 0L
        return (refNow(nowMs) - sessionStartedAtMs).coerceAtLeast(0L)
    }

    fun phaseElapsedMs(nowMs: Long): Long {
        if (phase == TimerPhase.IDLE || phase == TimerPhase.COUNTDOWN) return 0L
        val current = phases.getOrNull(phaseIndex.coerceIn(0, phases.lastIndex)) ?: return 0L
        return (refNow(nowMs) - phaseStartedAtMs).coerceIn(0L, current.durationMs)
    }

    private fun enterRunning(atMs: Long) {
        phase = TimerPhase.RUNNING
        phaseIndex = 0
        _laps.clear()
        sessionStartedAtMs = atMs
        phaseStartedAtMs = atMs
        pausedAtMs = 0L
        finishedAtMs = 0L
        finishedEarly = false
    }

    fun start(nowMs: Long): List<TimerEvent> {
        if (phase != TimerPhase.IDLE) return emptyList()
        return if (countdownEnabled && countdownMs > 0L) {
            phase = TimerPhase.COUNTDOWN
            countdownStartedAtMs = nowMs
            lastCountdownSecond = null
            goSignaled = false
            listOf(TimerEvent.CountdownStarted)
        } else {
            enterRunning(nowMs)
            goSignaled = true
            listOf(TimerEvent.Go)
        }
    }

    fun skipCountdown(nowMs: Long): List<TimerEvent> {
        if (phase != TimerPhase.COUNTDOWN) return emptyList()
        enterRunning(nowMs)
        goSignaled = true
        return listOf(TimerEvent.Go)
    }

    fun update(nowMs: Long): List<TimerEvent> {
        val events = mutableListOf<TimerEvent>()

        if (phase == TimerPhase.COUNTDOWN) {
            val elapsed = (nowMs - countdownStartedAtMs).coerceAtLeast(0L)
            if (elapsed < countdownMs) {
                val secLeft = (((countdownMs - elapsed) + 999L) / 1000L).toInt()
                if (secLeft != lastCountdownSecond) {
                    lastCountdownSecond = secLeft
                    events.add(TimerEvent.CountdownTick(secLeft))
                }
                return events
            }
            if (!goSignaled) {
                goSignaled = true
                events.add(TimerEvent.Go)
            }
            if (elapsed >= countdownMs + goFlashMs) {
                val boundary = countdownStartedAtMs + countdownMs + goFlashMs
                enterRunning(boundary)
            }
            return events
        }

        if (phase == TimerPhase.RUNNING) {
            while (phaseIndex < phases.size) {
                val current = phases[phaseIndex]
                val elapsed = (nowMs - phaseStartedAtMs).coerceAtLeast(0L)
                if (elapsed < current.durationMs) break
                val boundary = phaseStartedAtMs + current.durationMs
                val totalAtBoundary = (boundary - sessionStartedAtMs).coerceAtLeast(0L)
                _laps.add(
                    Lap(
                        stage = current.round,
                        name = phaseLabel(phaseIndex),
                        lapMs = current.durationMs,
                        totalMs = totalAtBoundary
                    )
                )
                phaseStartedAtMs = boundary
                phaseIndex += 1
                if (phaseIndex >= phases.size) {
                    phase = TimerPhase.FINISH
                    finishedAtMs = boundary
                    pausedAtMs = 0L
                    finishedEarly = false
                    events.add(TimerEvent.Finished)
                    break
                } else {
                    val next = phases[phaseIndex]
                    events.add(TimerEvent.PhaseChanged(phaseIndex, next.kind, next.round))
                }
            }
        }

        return events
    }

    fun pause(nowMs: Long): List<TimerEvent> {
        if (phase != TimerPhase.RUNNING) return emptyList()
        pausedAtMs = nowMs
        phase = TimerPhase.PAUSED
        return listOf(TimerEvent.Paused)
    }

    fun resume(nowMs: Long): List<TimerEvent> {
        if (phase != TimerPhase.PAUSED) return emptyList()
        val pauseDelta = (nowMs - pausedAtMs).coerceAtLeast(0L)
        sessionStartedAtMs += pauseDelta
        phaseStartedAtMs += pauseDelta
        pausedAtMs = 0L
        phase = TimerPhase.RUNNING
        return listOf(TimerEvent.Resumed)
    }

    fun togglePause(nowMs: Long): List<TimerEvent> = when (phase) {
        TimerPhase.RUNNING -> pause(nowMs)
        TimerPhase.PAUSED -> resume(nowMs)
        else -> emptyList()
    }

    /** Manually skips the current interval. */
    fun nextPhase(nowMs: Long): List<TimerEvent> {
        if (phase != TimerPhase.RUNNING) return emptyList()
        val current = phases[phaseIndex.coerceIn(0, phases.lastIndex)]
        val elapsed = (nowMs - phaseStartedAtMs).coerceIn(0L, current.durationMs)
        val total = (nowMs - sessionStartedAtMs).coerceAtLeast(0L)
        _laps.add(
            Lap(
                stage = current.round,
                name = phaseLabel(phaseIndex),
                lapMs = elapsed,
                totalMs = total
            )
        )
        phaseIndex += 1
        return if (phaseIndex >= phases.size) {
            phase = TimerPhase.FINISH
            finishedAtMs = nowMs
            pausedAtMs = 0L
            finishedEarly = false
            listOf(TimerEvent.Finished)
        } else {
            phaseStartedAtMs = nowMs
            val next = phases[phaseIndex]
            listOf(TimerEvent.PhaseChanged(phaseIndex, next.kind, next.round))
        }
    }

    /** Early finish from RUNNING or PAUSED. */
    fun finishNow(nowMs: Long): List<TimerEvent> {
        if (phase != TimerPhase.RUNNING && phase != TimerPhase.PAUSED) return emptyList()
        val at = if (phase == TimerPhase.PAUSED) pausedAtMs else nowMs
        val current = phases[phaseIndex.coerceIn(0, phases.lastIndex)]
        val elapsed = (at - phaseStartedAtMs).coerceIn(0L, current.durationMs)
        val total = (at - sessionStartedAtMs).coerceAtLeast(0L)
        _laps.add(
            Lap(
                stage = current.round,
                name = phaseLabel(phaseIndex),
                lapMs = elapsed,
                totalMs = total
            )
        )
        phase = TimerPhase.FINISH
        finishedAtMs = at
        pausedAtMs = 0L
        finishedEarly = true
        return listOf(TimerEvent.Finished)
    }

    fun snapshot(nowMs: Long): HiitSnapshot {
        val safeIdx = phaseIndex.coerceIn(0, phases.lastIndex)
        val current = phases[safeIdx]
        val next = phases.getOrNull(safeIdx + 1)
        var countdownSec = 0
        var showGo = false
        if (phase == TimerPhase.COUNTDOWN) {
            val elapsed = (nowMs - countdownStartedAtMs).coerceAtLeast(0L)
            if (elapsed < countdownMs) {
                countdownSec = (((countdownMs - elapsed) + 999L) / 1000L).toInt()
            } else {
                showGo = true
            }
        }
        val pElapsed = if (phase == TimerPhase.IDLE || phase == TimerPhase.COUNTDOWN) {
            0L
        } else {
            (refNow(nowMs) - phaseStartedAtMs).coerceIn(0L, current.durationMs)
        }
        val pRemaining = if (phase == TimerPhase.IDLE || phase == TimerPhase.COUNTDOWN) {
            current.durationMs
        } else {
            (current.durationMs - pElapsed).coerceAtLeast(0L)
        }
        return HiitSnapshot(
            phase = phase,
            phaseIndex = safeIdx,
            totalPhases = phases.size,
            currentPhase = current,
            totalRounds = settings.rounds,
            nextPhaseLabel = if (next != null) "R${next.round} ${next.kind.name}" else "FINISH",
            phaseElapsedMs = pElapsed,
            phaseRemainingMs = pRemaining,
            totalElapsedMs = elapsedMs(nowMs),
            estimatedTotalMs = settings.estimatedTotalMs,
            countdownSec = countdownSec,
            showGo = showGo,
            laps = _laps.toList()
        )
    }

    fun toSummary(finishedEpochMs: Long = System.currentTimeMillis()): SummaryData {
        val total = if (phase == TimerPhase.FINISH) {
            (finishedAtMs - sessionStartedAtMs).coerceAtLeast(0L)
        } else {
            _laps.lastOrNull()?.totalMs ?: 0L
        }
        val isCompleted = !finishedEarly && phaseIndex >= phases.size
        val completedRounds = _laps.count { it.name.endsWith("WORK") }
        return SummaryData(
            kind = SummaryKind.HIIT,
            totalMs = total,
            title = if (isCompleted) "HIIT COMPLETE" else "HIIT STOPPED",
            subtitle = "$completedRounds / ${settings.rounds} ROUNDS",
            laps = _laps.toList(),
            modeLabel = "HIIT",
            detail = settings.recordDetail(),
            completed = isCompleted,
            id = finishedEpochMs
        )
    }
}
