// 8R Hi Timer — timer engine (RACE / HIIT state machine)
// Design §6.1: every elapsed value is derived from Date.now() deltas, never summed from ticks.
//   stageElapsedMs = (Date.now() - stageStartedAtMs) + stageAccumulatedMs
//   totalElapsedMs = (Date.now() - sessionStartedAtMs)  (pause time is excluded by shifting anchors)
// This file has no @zos/* imports so it can be unit-tested with plain Node.js.

import {
  COUNTDOWN,
  DEFAULT_RACE_STATIONS,
  HIIT_LIMITS,
  RACE_LIMITS,
  STAGE,
} from './constants'

export const PHASE = {
  IDLE: 'IDLE',
  COUNTDOWN: 'COUNTDOWN',
  RUNNING: 'RUNNING',
  PAUSED: 'PAUSED',
  FINISH: 'FINISH',
}

export const DEFAULT_SETTINGS = {
  raceMode: 'FULL', // FULL = 16 stages, WORK = 8 strength stations only
  distanceM: RACE_LIMITS.DEFAULT_DISTANCE,
  startIndex: 0,
  countdownOn: true,
  vibrationOn: true,
  hiitRounds: HIIT_LIMITS.DEFAULT_ROUNDS,
  hiitWorkSec: HIIT_LIMITS.DEFAULT_WORK_S,
  hiitRestSec: HIIT_LIMITS.DEFAULT_REST_S,
}

export function clampInt(value, min, max, fallback) {
  const n = Number(value)
  const v = Number.isFinite(n) ? Math.round(n) : fallback
  if (v < min) return min
  if (v > max) return max
  return v
}

function snapToStep(value, step, min, max, fallback) {
  const v = clampInt(value, min, max, fallback)
  const snapped = min + Math.round((v - min) / step) * step
  return Math.min(max, Math.max(min, snapped))
}

export function normalizeSettings(raw) {
  const src = raw && typeof raw === 'object' ? raw : {}
  return {
    raceMode: src.raceMode === 'WORK' ? 'WORK' : 'FULL',
    distanceM: snapToStep(
      src.distanceM,
      RACE_LIMITS.DISTANCE_STEP,
      RACE_LIMITS.DISTANCE_MIN,
      RACE_LIMITS.DISTANCE_MAX,
      DEFAULT_SETTINGS.distanceM
    ),
    startIndex: clampInt(src.startIndex, 0, 15, 0),
    countdownOn: src.countdownOn !== false,
    vibrationOn: src.vibrationOn !== false,
    hiitRounds: clampInt(
      src.hiitRounds,
      HIIT_LIMITS.ROUNDS_MIN,
      HIIT_LIMITS.ROUNDS_MAX,
      DEFAULT_SETTINGS.hiitRounds
    ),
    hiitWorkSec: snapToStep(
      src.hiitWorkSec,
      HIIT_LIMITS.WORK_STEP,
      HIIT_LIMITS.WORK_MIN,
      HIIT_LIMITS.WORK_MAX,
      DEFAULT_SETTINGS.hiitWorkSec
    ),
    hiitRestSec: snapToStep(
      src.hiitRestSec,
      HIIT_LIMITS.REST_STEP,
      HIIT_LIMITS.REST_MIN,
      HIIT_LIMITS.REST_MAX,
      DEFAULT_SETTINGS.hiitRestSec
    ),
  }
}

export function pad2(n) {
  return n < 10 ? '0' + n : '' + n
}

export function formatClock(ms) {
  const total = Math.max(0, Math.floor((ms || 0) / 1000))
  const h = Math.floor(total / 3600)
  const m = Math.floor((total % 3600) / 60)
  const s = total % 60
  if (h > 0) return h + ':' + pad2(m) + ':' + pad2(s)
  return pad2(m) + ':' + pad2(s)
}

export function formatDateIso(ts) {
  const d = new Date(ts)
  return d.getFullYear() + '-' + pad2(d.getMonth() + 1) + '-' + pad2(d.getDate())
}

// ---------- config builders ----------

export function buildRaceConfig(rawSettings) {
  const s = normalizeSettings(rawSettings)
  const source =
    s.raceMode === 'WORK'
      ? DEFAULT_RACE_STATIONS.filter((st) => st.type === STAGE.WORK)
      : DEFAULT_RACE_STATIONS

  const all = source.map((st) => {
    if (st.type === STAGE.RUN) {
      return {
        id: st.id,
        type: st.type,
        label: st.label,
        detail: s.distanceM + ' m',
        distanceM: s.distanceM,
        durationMs: null, // open-ended: the athlete taps DOWN for the next stage
      }
    }
    return {
      id: st.id,
      type: st.type,
      label: st.label,
      detail: 'Workout station',
      durationMs: null,
    }
  })

  const start = clampInt(s.startIndex, 0, all.length - 1, 0)
  const stages = all.slice(start)

  return {
    mode: 'RACE',
    stages,
    countdownOn: s.countdownOn,
    vibrationOn: s.vibrationOn,
    meta: { raceMode: s.raceMode, distanceM: s.distanceM, startIndex: start },
    summary:
      (s.raceMode === 'WORK' ? 'RACE 8 stations' : 'RACE 16 stages') +
      ' / ' +
      s.distanceM +
      'm',
  }
}

export function buildHiitConfig(rawSettings) {
  const s = normalizeSettings(rawSettings)
  const stages = []
  for (let r = 1; r <= s.hiitRounds; r++) {
    stages.push({
      id: stages.length + 1,
      type: STAGE.WORK,
      label: 'Round ' + r + ' / ' + s.hiitRounds + ' Work',
      round: r,
      durationMs: s.hiitWorkSec * 1000,
    })
    if (r < s.hiitRounds && s.hiitRestSec > 0) {
      stages.push({
        id: stages.length + 1,
        type: STAGE.REST,
        label: 'Round ' + r + ' / ' + s.hiitRounds + ' Rest',
        round: r,
        durationMs: s.hiitRestSec * 1000,
      })
    }
  }
  return {
    mode: 'HIIT',
    stages,
    countdownOn: s.countdownOn,
    vibrationOn: s.vibrationOn,
    meta: { rounds: s.hiitRounds, workSec: s.hiitWorkSec, restSec: s.hiitRestSec },
    summary: 'HIIT ' + s.hiitRounds + ' x ' + s.hiitWorkSec + 's / ' + s.hiitRestSec + 's',
  }
}

// ---------- timer engine ----------

export function createEngine(config, nowFn) {
  return new TimerEngine(config, nowFn)
}

export class TimerEngine {
  constructor(config, nowFn) {
    this.config = config
    this.stages = config.stages || []
    this.now = typeof nowFn === 'function' ? nowFn : function () { return Date.now() }
    this.phase = PHASE.IDLE
    this.index = 0
    this.splitsMs = []
    this.countdownMs = config.countdownOn === false ? 0 : COUNTDOWN.SECONDS * 1000
    this.countdownStartedAtMs = 0
    this.sessionStartedAtMs = 0
    this.stageStartedAtMs = 0
    this.stageAccumulatedMs = 0
    this.pausedAtMs = 0
    this.pausedDurationMs = 0
    this.finishedAtMs = 0
    this._lastCountdownSecond = null
    this._goSignaled = false
  }

  // Reference "now" used by the snapshot while the clock is frozen.
  _refNow() {
    if (this.phase === PHASE.PAUSED) return this.pausedAtMs
    if (this.phase === PHASE.FINISH) return this.finishedAtMs
    return this.now()
  }

  stageElapsedMs(atMs) {
    if (this.phase === PHASE.IDLE || this.phase === PHASE.COUNTDOWN) return 0
    if (this.sessionStartedAtMs === 0) return 0
    const ref = atMs == null ? this._refNow() : atMs
    return Math.max(0, ref - this.stageStartedAtMs + this.stageAccumulatedMs)
  }

  totalElapsedMs(atMs) {
    if (this.phase === PHASE.IDLE || this.phase === PHASE.COUNTDOWN) return 0
    if (this.sessionStartedAtMs === 0) return 0
    const ref = atMs == null ? this._refNow() : atMs
    return Math.max(0, ref - this.sessionStartedAtMs)
  }

  _enterRunning(atMs) {
    this.phase = PHASE.RUNNING
    this.index = 0
    this.splitsMs = []
    this.sessionStartedAtMs = atMs
    this.stageStartedAtMs = atMs
    this.stageAccumulatedMs = 0
    this.pausedAtMs = 0
    this.pausedDurationMs = 0
    this.finishedAtMs = 0
  }

  _advanceTo(atMs) {
    this.index += 1
    if (this.index >= this.stages.length) {
      this.phase = PHASE.FINISH
      this.finishedAtMs = atMs
      this.pausedAtMs = 0
      return false
    }
    this.stageStartedAtMs = atMs
    this.stageAccumulatedMs = 0
    return true
  }

  // IDLE → COUNTDOWN (or straight to RUNNING when the countdown is turned off)
  start() {
    if (this.phase !== PHASE.IDLE) return []
    if (this.countdownMs > 0) {
      this.phase = PHASE.COUNTDOWN
      this.countdownStartedAtMs = this.now()
      this._lastCountdownSecond = null
      this._goSignaled = false
      return [{ type: 'countdown' }]
    }
    this._enterRunning(this.now())
    return [{ type: 'go' }]
  }

  // COUNTDOWN → RUNNING immediately (double tap / SELECT twice)
  skipCountdown() {
    if (this.phase !== PHASE.COUNTDOWN) return []
    this._enterRunning(this.now())
    this._goSignaled = true
    return [{ type: 'go' }]
  }

  // Called every tick by the page. Returns a list of events for haptics/UI.
  update() {
    const events = []
    const now = this.now()

    if (this.phase === PHASE.COUNTDOWN) {
      const elapsed = now - this.countdownStartedAtMs
      if (elapsed < this.countdownMs) {
        const secLeft = Math.ceil((this.countdownMs - elapsed) / 1000)
        if (secLeft !== this._lastCountdownSecond) {
          this._lastCountdownSecond = secLeft
          events.push({ type: 'tick', seconds: secLeft })
        }
        return events
      }
      if (!this._goSignaled) {
        this._goSignaled = true
        events.push({ type: 'go' })
      }
      if (elapsed >= this.countdownMs + COUNTDOWN.GO_FLASH_MS) {
        this._enterRunning(this.countdownStartedAtMs + this.countdownMs + COUNTDOWN.GO_FLASH_MS)
      }
      return events
    }

    if (this.phase === PHASE.RUNNING) {
      let guard = 0
      while (guard++ < 1000) {
        const st = this.stages[this.index]
        if (!st || st.durationMs == null) break
        const elapsed = now - this.stageStartedAtMs + this.stageAccumulatedMs
        if (elapsed < st.durationMs) break
        const boundary = this.stageStartedAtMs + (st.durationMs - this.stageAccumulatedMs)
        this.splitsMs.push(st.durationMs)
        const hasNext = this._advanceTo(boundary)
        events.push({ type: hasNext ? 'lap' : 'finish', index: this.index })
        if (!hasNext) break
      }
    }

    return events
  }

  // RACE: next stage (lap) — HIIT: skip current interval
  nextStage() {
    if (this.phase !== PHASE.RUNNING) return []
    const st = this.stages[this.index]
    if (!st) return []
    const at = this.now()
    const elapsed = Math.max(0, at - this.stageStartedAtMs + this.stageAccumulatedMs)
    const split = st.durationMs != null ? Math.min(elapsed, st.durationMs) : elapsed
    this.splitsMs.push(split)
    const hasNext = this._advanceTo(at)
    if (!hasNext) return [{ type: 'finish' }]
    return [{ type: 'lap', index: this.index }]
  }

  togglePause() {
    if (this.phase === PHASE.RUNNING) {
      this.pausedAtMs = this.now()
      this.phase = PHASE.PAUSED
      return [{ type: 'pause' }]
    }
    if (this.phase === PHASE.PAUSED) {
      const delta = Math.max(0, this.now() - this.pausedAtMs)
      // Shift the anchors so the paused span is not counted anywhere.
      this.stageStartedAtMs += delta
      this.sessionStartedAtMs += delta
      this.pausedDurationMs += delta
      this.pausedAtMs = 0
      this.phase = PHASE.RUNNING
      return [{ type: 'resume' }]
    }
    return []
  }

  // Stop early from PAUSED (records the partial stage as the last split).
  finishNow() {
    if (this.phase !== PHASE.RUNNING && this.phase !== PHASE.PAUSED) return []
    const at = this.phase === PHASE.PAUSED ? this.pausedAtMs : this.now()
    const st = this.stages[this.index]
    if (st) {
      const elapsed = Math.max(0, at - this.stageStartedAtMs + this.stageAccumulatedMs)
      this.splitsMs.push(st.durationMs != null ? Math.min(elapsed, st.durationMs) : elapsed)
    }
    this.phase = PHASE.FINISH
    this.finishedAtMs = at
    this.pausedAtMs = 0
    return [{ type: 'finish' }]
  }

  snapshot() {
    const st = this.stages[Math.min(this.index, this.stages.length - 1)]
    let countdownSec = 0
    let showGo = false
    if (this.phase === PHASE.COUNTDOWN) {
      const elapsed = this.now() - this.countdownStartedAtMs
      if (elapsed < this.countdownMs) {
        countdownSec = Math.ceil((this.countdownMs - elapsed) / 1000)
      } else {
        showGo = true
      }
    }
    const stageElapsed = this.stageElapsedMs()
    const stageRemaining = st && st.durationMs != null ? Math.max(0, st.durationMs - stageElapsed) : null
    const next = this.stages[this.index + 1]
    return {
      phase: this.phase,
      mode: this.config.mode,
      summary: this.config.summary || '',
      index: this.index,
      totalStages: this.stages.length,
      stage: st || null,
      stageLabel: st ? st.label : '',
      stageType: st ? st.type : '',
      nextLabel: next ? next.label : '',
      stageElapsedMs: stageElapsed,
      stageRemainingMs: stageRemaining,
      totalElapsedMs: this.totalElapsedMs(),
      countdownSec: countdownSec,
      showGo: showGo,
      splitsCount: this.splitsMs.length,
    }
  }

  buildRecord() {
    const at = this.finishedAtMs || this._refNow()
    return {
      mode: this.config.mode,
      dateIso: formatDateIso(at),
      totalMs: Math.max(0, at - this.sessionStartedAtMs),
      splitsMs: this.splitsMs.slice(),
      configSummary: this.config.summary || this.config.mode,
    }
  }
}
