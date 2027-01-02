package com.younghwan.eightrhitimer.phone.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.younghwan.eightrhitimer.phone.core.AppSettings
import com.younghwan.eightrhitimer.phone.core.HiitLimits
import com.younghwan.eightrhitimer.phone.core.HiitSettings
import com.younghwan.eightrhitimer.phone.core.HiitSnapshot
import com.younghwan.eightrhitimer.phone.core.HiitTimerEngine
import com.younghwan.eightrhitimer.phone.core.PhaseKind
import com.younghwan.eightrhitimer.phone.core.RaceSettings
import com.younghwan.eightrhitimer.phone.core.RaceSnapshot
import com.younghwan.eightrhitimer.phone.core.RaceTimerEngine
import com.younghwan.eightrhitimer.phone.core.SummaryData
import com.younghwan.eightrhitimer.phone.core.TimerEvent
import com.younghwan.eightrhitimer.phone.core.TimerPhase
import com.younghwan.eightrhitimer.phone.core.WorkoutRecord
import com.younghwan.eightrhitimer.phone.core.recordFromSummary
import com.younghwan.eightrhitimer.phone.data.AppPrefs
import com.younghwan.eightrhitimer.phone.data.HiitPrefs
import com.younghwan.eightrhitimer.phone.data.RacePrefs
import com.younghwan.eightrhitimer.phone.data.WorkoutRecordStore
import com.younghwan.eightrhitimer.phone.feedback.PhoneFeedback
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface AppScreen {
    data object Home : AppScreen
    data object RaceSetup : AppScreen
    data object RaceTimer : AppScreen
    data object HiitSetup : AppScreen
    data object HiitTimer : AppScreen
    data object Summary : AppScreen
    data object History : AppScreen
    data object Settings : AppScreen
}

data class TimerUiState(
    val screen: AppScreen = AppScreen.Home,
    val raceSettings: RaceSettings = RaceSettings(),
    val hiitSettings: HiitSettings = HiitSettings(),
    val appSettings: AppSettings = AppSettings(),
    val history: List<WorkoutRecord> = emptyList(),
    val raceSnapshot: RaceSnapshot? = null,
    val hiitSnapshot: HiitSnapshot? = null,
    val summary: SummaryData? = null
) {
    val keepScreenOn: Boolean
        get() = when (screen) {
            AppScreen.RaceTimer -> raceSnapshot?.phase in setOf(TimerPhase.COUNTDOWN, TimerPhase.RUNNING)
            AppScreen.HiitTimer -> hiitSnapshot?.phase in setOf(TimerPhase.COUNTDOWN, TimerPhase.RUNNING)
            else -> false
        }
}

class TimerViewModel(application: Application) : AndroidViewModel(application) {

    private val feedback = PhoneFeedback(application)

    private var raceEngine: RaceTimerEngine? = null
    private var hiitEngine: HiitTimerEngine? = null
    private var tickJob: Job? = null

    private val _uiState = MutableStateFlow(
        TimerUiState(
            raceSettings = RacePrefs.load(application),
            hiitSettings = HiitPrefs.load(application),
            appSettings = AppPrefs.load(application),
            history = WorkoutRecordStore.load(application)
        )
    )
    val uiState: StateFlow<TimerUiState> = _uiState.asStateFlow()

    init {
        syncFeedbackPrefs()
    }

    private fun nowElapsed(): Long = SystemClock.elapsedRealtime()

    private fun syncFeedbackPrefs() {
        val state = _uiState.value
        val activeVibrate = when (state.screen) {
            AppScreen.RaceTimer, AppScreen.RaceSetup -> state.raceSettings.vibrateEnabled
            AppScreen.HiitTimer, AppScreen.HiitSetup -> state.hiitSettings.vibrateEnabled
            else -> true
        }
        feedback.soundEnabled = state.appSettings.soundEnabled
        feedback.vibrateEnabled = state.appSettings.vibrateEnabled && activeVibrate
    }

    // ---- Navigation ----

    fun navigate(screen: AppScreen) {
        _uiState.update { it.copy(screen = screen) }
        syncFeedbackPrefs()
    }

    fun navigateBack() {
        when (_uiState.value.screen) {
            AppScreen.Home -> Unit
            AppScreen.RaceSetup,
            AppScreen.HiitSetup,
            AppScreen.History,
            AppScreen.Settings,
            AppScreen.Summary -> navigate(AppScreen.Home)
            AppScreen.RaceTimer -> {
                // Prevent accidental back during active workout; user uses double-tap STOP.
            }
            AppScreen.HiitTimer -> {
                // Prevent accidental back during active workout; user uses double-tap STOP.
            }
        }
    }

    // ---- Settings ----

    fun updateRaceSettings(transform: (RaceSettings) -> RaceSettings) {
        val updated = transform(_uiState.value.raceSettings).normalized()
        RacePrefs.save(getApplication(), updated)
        _uiState.update { it.copy(raceSettings = updated) }
        syncFeedbackPrefs()
    }

    fun toggleRaceStation(index: Int) {
        updateRaceSettings { it.toggleStation(index) }
    }

    fun updateHiitSettings(transform: (HiitSettings) -> HiitSettings) {
        val updated = transform(_uiState.value.hiitSettings).normalized()
        HiitPrefs.save(getApplication(), updated)
        _uiState.update { it.copy(hiitSettings = updated) }
        syncFeedbackPrefs()
    }

    fun adjustHiitRounds(delta: Int) {
        updateHiitSettings { it.copy(rounds = (it.rounds + delta).coerceIn(HiitLimits.ROUNDS_MIN, HiitLimits.ROUNDS_MAX)) }
    }

    fun adjustHiitWork(delta: Int) {
        updateHiitSettings { it.copy(workSec = (it.workSec + delta).coerceIn(HiitLimits.WORK_MIN, HiitLimits.WORK_MAX)) }
    }

    fun adjustHiitRest(delta: Int) {
        updateHiitSettings { it.copy(restSec = (it.restSec + delta).coerceIn(HiitLimits.REST_MIN, HiitLimits.REST_MAX)) }
    }

    fun updateAppSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_uiState.value.appSettings)
        AppPrefs.save(getApplication(), updated)
        _uiState.update { it.copy(appSettings = updated) }
        syncFeedbackPrefs()
    }

    fun deleteHistoryRecord(id: Long) {
        val updated = WorkoutRecordStore.delete(getApplication(), id)
        _uiState.update { it.copy(history = updated) }
    }

    // ---- RACE session ----

    fun startRace() {
        stopTicker()
        val settings = _uiState.value.raceSettings.normalized()
        val engine = RaceTimerEngine(
            stages = settings.activeStageItems,
            countdownEnabled = settings.countdownEnabled
        )
        hiitEngine = null
        raceEngine = engine
        val now = nowElapsed()
        val events = engine.start(now)
        _uiState.update {
            it.copy(
                screen = AppScreen.RaceTimer,
                raceSnapshot = engine.snapshot(now),
                hiitSnapshot = null
            )
        }
        syncFeedbackPrefs()
        handleEvents(events)
        startTicker()
    }

    fun skipRaceCountdown() {
        val engine = raceEngine ?: return
        val now = nowElapsed()
        val events = engine.skipCountdown(now)
        _uiState.update { it.copy(raceSnapshot = engine.snapshot(now)) }
        handleEvents(events)
    }

    fun nextRaceStage() {
        val engine = raceEngine ?: return
        val now = nowElapsed()
        val events = engine.nextStage(now)
        if (engine.phase == TimerPhase.FINISH) {
            completeRace(engine)
        } else {
            _uiState.update { it.copy(raceSnapshot = engine.snapshot(now)) }
        }
        handleEvents(events)
    }

    fun toggleRacePause() {
        val engine = raceEngine ?: return
        val now = nowElapsed()
        val events = engine.togglePause(now)
        _uiState.update { it.copy(raceSnapshot = engine.snapshot(now)) }
        handleEvents(events)
    }

    fun stopRaceEarly() {
        val engine = raceEngine ?: return
        val now = nowElapsed()
        val events = engine.finishNow(now)
        completeRace(engine)
        handleEvents(events)
    }

    private fun completeRace(engine: RaceTimerEngine) {
        stopTicker()
        val settings = _uiState.value.raceSettings.normalized()
        val detail = "${engine.laps.size}/${engine.stages.size} · ${settings.runDistanceM}m"
        val summary = engine.toSummary(
            modeLabel = settings.mode.label,
            detail = detail,
            finishedEpochMs = System.currentTimeMillis()
        )
        val record = recordFromSummary(summary)
        val history = WorkoutRecordStore.add(getApplication(), record)
        _uiState.update {
            it.copy(
                screen = AppScreen.Summary,
                summary = summary,
                history = history,
                raceSnapshot = null
            )
        }
        raceEngine = null
    }

    // ---- HIIT session ----

    fun startHiit() {
        stopTicker()
        val settings = _uiState.value.hiitSettings.normalized()
        val engine = HiitTimerEngine(
            rawSettings = settings,
            countdownEnabled = settings.countdownEnabled
        )
        raceEngine = null
        hiitEngine = engine
        val now = nowElapsed()
        val events = engine.start(now)
        _uiState.update {
            it.copy(
                screen = AppScreen.HiitTimer,
                hiitSnapshot = engine.snapshot(now),
                raceSnapshot = null
            )
        }
        syncFeedbackPrefs()
        handleEvents(events)
        startTicker()
    }

    fun skipHiitCountdown() {
        val engine = hiitEngine ?: return
        val now = nowElapsed()
        val events = engine.skipCountdown(now)
        _uiState.update { it.copy(hiitSnapshot = engine.snapshot(now)) }
        handleEvents(events)
    }

    fun skipHiitPhase() {
        val engine = hiitEngine ?: return
        val now = nowElapsed()
        val events = engine.nextPhase(now)
        if (engine.phase == TimerPhase.FINISH) {
            completeHiit(engine)
        } else {
            _uiState.update { it.copy(hiitSnapshot = engine.snapshot(now)) }
        }
        handleEvents(events)
    }

    fun toggleHiitPause() {
        val engine = hiitEngine ?: return
        val now = nowElapsed()
        val events = engine.togglePause(now)
        _uiState.update { it.copy(hiitSnapshot = engine.snapshot(now)) }
        handleEvents(events)
    }

    fun stopHiitEarly() {
        val engine = hiitEngine ?: return
        val now = nowElapsed()
        val events = engine.finishNow(now)
        completeHiit(engine)
        handleEvents(events)
    }

    private fun completeHiit(engine: HiitTimerEngine) {
        stopTicker()
        val summary = engine.toSummary(finishedEpochMs = System.currentTimeMillis())
        val record = recordFromSummary(summary)
        val history = WorkoutRecordStore.add(getApplication(), record)
        _uiState.update {
            it.copy(
                screen = AppScreen.Summary,
                summary = summary,
                history = history,
                hiitSnapshot = null
            )
        }
        hiitEngine = null
    }

    // ---- Ticker & Feedback ----

    private fun startTicker() {
        tickJob?.cancel()
        tickJob = viewModelScope.launch {
            while (true) {
                val now = nowElapsed()
                val rEngine = raceEngine
                val hEngine = hiitEngine
                if (rEngine != null) {
                    val events = rEngine.update(now)
                    _uiState.update { it.copy(raceSnapshot = rEngine.snapshot(now)) }
                    handleEvents(events)
                    if (rEngine.phase == TimerPhase.FINISH) {
                        completeRace(rEngine)
                        break
                    }
                } else if (hEngine != null) {
                    val events = hEngine.update(now)
                    handleEvents(events)
                    if (hEngine.phase == TimerPhase.FINISH) {
                        completeHiit(hEngine)
                        break
                    }
                    _uiState.update { it.copy(hiitSnapshot = hEngine.snapshot(now)) }
                } else {
                    break
                }
                delay(50L)
            }
        }
    }

    private fun stopTicker() {
        tickJob?.cancel()
        tickJob = null
    }

    private fun handleEvents(events: List<TimerEvent>) {
        if (events.isEmpty()) return
        for (event in events) {
            when (event) {
                TimerEvent.CountdownStarted -> Unit
                is TimerEvent.CountdownTick -> {
                    feedback.beep("countdown")
                    feedback.vibrate(70L)
                }
                TimerEvent.Go -> {
                    feedback.beep("go")
                    feedback.vibrate(180L)
                }
                is TimerEvent.StageChanged -> {
                    feedback.beep("step")
                    feedback.vibrate(140L)
                }
                is TimerEvent.PhaseChanged -> {
                    feedback.beep(if (event.kind == PhaseKind.WORK) "work" else "rest")
                    feedback.vibrate(if (event.kind == PhaseKind.WORK) 180L else 120L)
                }
                TimerEvent.Paused -> {
                    feedback.beep("pause")
                    feedback.vibrate(80L)
                }
                TimerEvent.Resumed -> {
                    feedback.beep("step")
                    feedback.vibrate(90L)
                }
                TimerEvent.Finished -> {
                    feedback.beep("finish")
                    feedback.vibrateFinish()
                }
            }
        }
    }

    override fun onCleared() {
        stopTicker()
        feedback.release()
        super.onCleared()
    }
}
