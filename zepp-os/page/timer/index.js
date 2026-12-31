// 8R Hi Timer — shared countdown + timer page (design §5 key map, §6.3 power handling)
import { createWidget, widget, align, text_style, prop, event } from '@zos/ui'
import { back } from '@zos/router'
import {
  onKey,
  offKey,
  KEY_UP,
  KEY_DOWN,
  KEY_SELECT,
  KEY_BACK,
  KEY_EVENT_CLICK,
} from '@zos/interaction'
import {
  setPageBrightTime,
  resetPageBrightTime,
  pauseDropWristScreenOff,
  resetDropWristScreenOff,
} from '@zos/display'
import { px } from '@zos/utils'
import { COLORS, STAGE } from '../../lib/constants'
import {
  PHASE,
  TimerEngine,
  buildHiitConfig,
  buildRaceConfig,
  formatClock,
} from '../../lib/engine'
import { loadSettings, saveRecord } from '../../lib/storage'
import { haptic, setHapticEnabled } from '../../lib/haptic'
import { t } from '../../lib/i18n'

const TICK_MS = 100
const DOUBLE_TAP_MS = 500
const BACK_GUARD_MS = 1500
const BRIGHT_TIME_MS = 60000
const BRIGHT_RENEW_MS = 30000

Page({
  state: {
    engine: null,
    timerId: 0,
    saved: false,
    keepAwake: false,
    lastBrightRenewMs: 0,
    lastSelectTapMs: 0,
    lastScreenTapMs: 0,
    lastBackTapMs: 0,
    ui: {},
    cache: {},
  },
  onInit(params) {
    let mode = 'RACE'
    try {
      const parsed = typeof params === 'string' && params ? JSON.parse(params) : params || {}
      if (parsed && parsed.mode === 'HIIT') mode = 'HIIT'
    } catch (e) {
      mode = 'RACE'
    }
    const settings = loadSettings()
    setHapticEnabled(settings.vibrationOn)
    const config = mode === 'HIIT' ? buildHiitConfig(settings) : buildRaceConfig(settings)
    this.state.engine = new TimerEngine(config)
    this.state.timerId = 0
    this.state.saved = false
    this.state.keepAwake = false
    this.state.lastBrightRenewMs = 0
    this.state.lastSelectTapMs = 0
    this.state.lastScreenTapMs = 0
    this.state.lastBackTapMs = 0
    this.state.ui = {}
    this.state.cache = {}
  },
  build() {
    const screen = createWidget(widget.FILL_RECT, {
      x: 0,
      y: 0,
      w: px(466),
      h: px(466),
      color: COLORS.BG,
    })
    screen.addEventListener(event.CLICK_UP, () => this.handleScreenTap())

    const header = createWidget(widget.TEXT, {
      x: px(83),
      y: px(50),
      w: px(300),
      h: px(30),
      color: COLORS.ACCENT,
      text_size: px(20),
      align_h: align.CENTER_H,
      align_v: align.CENTER_V,
      text_style: text_style.NONE,
      text: '',
    })
    header.setEnable(false)

    const stage = createWidget(widget.TEXT, {
      x: px(73),
      y: px(86),
      w: px(320),
      h: px(40),
      color: COLORS.SOFT,
      text_size: px(24),
      align_h: align.CENTER_H,
      align_v: align.CENTER_V,
      text_style: text_style.ELLIPSIS,
      text: '',
    })
    stage.setEnable(false)

    const main = createWidget(widget.TEXT, {
      x: px(73),
      y: px(128),
      w: px(320),
      h: px(104),
      color: COLORS.TEXT,
      text_size: px(76),
      align_h: align.CENTER_H,
      align_v: align.CENTER_V,
      text_style: text_style.NONE,
      text: '',
    })
    main.setEnable(false)

    const sub = createWidget(widget.TEXT, {
      x: px(73),
      y: px(236),
      w: px(320),
      h: px(30),
      color: COLORS.MUTED,
      text_size: px(17),
      align_h: align.CENTER_H,
      align_v: align.CENTER_V,
      text_style: text_style.ELLIPSIS,
      text: '',
    })
    sub.setEnable(false)

    const info = createWidget(widget.TEXT, {
      x: px(73),
      y: px(270),
      w: px(320),
      h: px(30),
      color: COLORS.SOFT,
      text_size: px(17),
      align_h: align.CENTER_H,
      align_v: align.CENTER_V,
      text_style: text_style.NONE,
      text: '',
    })
    info.setEnable(false)

    const hint = createWidget(widget.TEXT, {
      x: px(73),
      y: px(312),
      w: px(320),
      h: px(48),
      color: COLORS.MUTED,
      text_size: px(14),
      align_h: align.CENTER_H,
      align_v: align.CENTER_V,
      text_style: text_style.WRAP,
      text: '',
    })
    hint.setEnable(false)

    this.state.ui = {
      header: header,
      stage: stage,
      main: main,
      sub: sub,
      info: info,
      hint: hint,
    }

    onKey({
      callback: (key, keyEvent) => this.handleKey(key, keyEvent),
    })

    this.setKeepAwake(true)
    this.processEvents(this.state.engine.start())
    this.render()
    this.state.timerId = setInterval(() => this.tick(), TICK_MS)
  },
  // ---------- power ----------
  setKeepAwake(on) {
    this.state.keepAwake = on
    try {
      if (on) {
        setPageBrightTime({ brightTime: BRIGHT_TIME_MS })
        pauseDropWristScreenOff({ duration: 0 })
        this.state.lastBrightRenewMs = Date.now()
      } else {
        resetDropWristScreenOff()
        resetPageBrightTime()
      }
    } catch (e) {
      // display APIs are best-effort; the timer keeps running without them
    }
  },
  // ---------- loop ----------
  tick() {
    const eng = this.state.engine
    if (!eng) return
    this.processEvents(eng.update())
    if (eng.phase === PHASE.RUNNING && this.state.keepAwake) {
      const now = Date.now()
      if (now - this.state.lastBrightRenewMs >= BRIGHT_RENEW_MS) {
        this.state.lastBrightRenewMs = now
        try {
          setPageBrightTime({ brightTime: BRIGHT_TIME_MS })
        } catch (e) {
          // ignore
        }
      }
    }
    this.render()
  },
  processEvents(events) {
    if (!events || !events.length) return
    for (let i = 0; i < events.length; i++) {
      const e = events[i]
      if (e.type === 'tick') {
        haptic.tick()
      } else if (e.type === 'go') {
        haptic.go()
      } else if (e.type === 'lap') {
        haptic.lap()
      } else if (e.type === 'finish') {
        haptic.finish()
        this.saveOnce()
      }
    }
  },
  saveOnce() {
    if (this.state.saved) return
    this.state.saved = true
    try {
      saveRecord(this.state.engine.buildRecord())
    } catch (e) {
      // ignore storage failure so the finish screen still shows
    }
    this.setKeepAwake(false)
  },
  // ---------- rendering ----------
  setText(name, widget, text, color) {
    const key = text + '|' + (color == null ? '' : color)
    if (this.state.cache[name] === key) return
    this.state.cache[name] = key
    if (color == null) {
      widget.setProperty(prop.MORE, { text: text })
    } else {
      widget.setProperty(prop.MORE, { text: text, color: color })
    }
  },
  render() {
    const eng = this.state.engine
    if (!eng || !this.state.ui.main) return
    const snap = eng.snapshot()
    const ui = this.state.ui

    const shownIndex = Math.min(snap.index + 1, snap.totalStages)
    let headerText = snap.mode + '  ' + shownIndex + '/' + snap.totalStages
    let stageText = snap.stageLabel
    let mainText = '--:--'
    let mainColor = COLORS.TEXT
    let subText = ''
    let infoText = ''
    let hintText = ''

    if (snap.phase === PHASE.COUNTDOWN) {
      mainText = snap.showGo ? t('go') : '' + snap.countdownSec
      mainColor = COLORS.GO
      subText = t('countdownHint')
      infoText = snap.summary
    } else if (snap.phase === PHASE.RUNNING) {
      const timed = snap.stageRemainingMs != null
      mainText = formatClock(timed ? snap.stageRemainingMs : snap.stageElapsedMs)
      if (snap.stageType === STAGE.REST) mainColor = COLORS.GO
      else if (snap.stageType === STAGE.WORK) mainColor = COLORS.ACCENT
      else mainColor = COLORS.TEXT
      subText = snap.nextLabel ? t('nextPrefix') + snap.nextLabel : t('lastStage')
      infoText = t('totalPrefix') + formatClock(snap.totalElapsedMs)
      hintText = t('timerHint')
    } else if (snap.phase === PHASE.PAUSED) {
      const timed = snap.stageRemainingMs != null
      mainText = formatClock(timed ? snap.stageRemainingMs : snap.stageElapsedMs)
      mainColor = COLORS.MUTED
      stageText = t('paused')
      subText = t('pausedHint')
      infoText = t('totalPrefix') + formatClock(snap.totalElapsedMs)
    } else if (snap.phase === PHASE.FINISH) {
      headerText = snap.mode + '  ' + t('finish')
      stageText = t('finish')
      mainText = formatClock(snap.totalElapsedMs)
      mainColor = COLORS.GO
      subText = t('finishHint')
      infoText = t('savedLabel')
    }

    this.setText('header', ui.header, headerText)
    this.setText('stage', ui.stage, stageText)
    this.setText('main', ui.main, mainText, mainColor)
    this.setText('sub', ui.sub, subText)
    this.setText('info', ui.info, infoText)
    this.setText('hint', ui.hint, hintText)
  },
  // ---------- input ----------
  handleScreenTap() {
    const eng = this.state.engine
    if (!eng) return
    const now = Date.now()
    const delta = now - this.state.lastScreenTapMs
    this.state.lastScreenTapMs = now
    if (eng.phase === PHASE.COUNTDOWN && delta <= DOUBLE_TAP_MS) {
      this.processEvents(eng.skipCountdown())
      this.tick()
    }
  },
  goHome() {
    haptic.stopAll()
    this.setKeepAwake(false)
    back()
  },
  handleKey(key, keyEvent) {
    const eng = this.state.engine
    if (!eng) return false
    if (keyEvent !== KEY_EVENT_CLICK) return false

    if (key === KEY_BACK) {
      if (eng.phase === PHASE.COUNTDOWN) {
        this.goHome()
        return true
      }
      if (eng.phase === PHASE.RUNNING) {
        // anti-mistouch: the first BACK tap only arms pause, a second tap within 1.5 s pauses
        const now = Date.now()
        const delta = now - this.state.lastBackTapMs
        this.state.lastBackTapMs = now
        if (delta <= BACK_GUARD_MS) {
          this.state.lastBackTapMs = 0
          this.processEvents(eng.togglePause())
          this.tick()
        }
        return true
      }
      if (eng.phase === PHASE.PAUSED || eng.phase === PHASE.FINISH) {
        this.goHome()
        return true
      }
      this.goHome()
      return true
    }

    if (eng.phase === PHASE.COUNTDOWN) {
      if (key === KEY_SELECT) {
        const now = Date.now()
        const delta = now - this.state.lastSelectTapMs
        this.state.lastSelectTapMs = now
        if (delta <= DOUBLE_TAP_MS) {
          this.state.lastSelectTapMs = 0
          this.processEvents(eng.skipCountdown())
          this.tick()
        }
        return true
      }
      return true
    }

    if (eng.phase === PHASE.RUNNING) {
      if (key === KEY_DOWN) {
        this.processEvents(eng.nextStage())
        this.tick()
        return true
      }
      if (key === KEY_SELECT) {
        this.processEvents(eng.togglePause())
        this.tick()
        return true
      }
      if (key === KEY_UP) {
        // design §5: UP during a run either goes back a stage after confirm or switches the view;
        // the skeleton uses UP to toggle the always-on screen for sweaty / gloved use.
        this.setKeepAwake(!this.state.keepAwake)
        return true
      }
      return true
    }

    if (eng.phase === PHASE.PAUSED) {
      if (key === KEY_UP || key === KEY_SELECT) {
        this.processEvents(eng.togglePause())
        this.tick()
        return true
      }
      if (key === KEY_DOWN) {
        this.processEvents(eng.finishNow())
        this.tick()
        return true
      }
      return true
    }

    if (eng.phase === PHASE.FINISH) {
      if (key === KEY_SELECT || key === KEY_UP || key === KEY_DOWN) {
        this.goHome()
        return true
      }
      return true
    }

    return false
  },
  onDestroy() {
    if (this.state.timerId) {
      clearInterval(this.state.timerId)
      this.state.timerId = 0
    }
    offKey()
    haptic.stopAll()
    this.setKeepAwake(false)
  },
})
