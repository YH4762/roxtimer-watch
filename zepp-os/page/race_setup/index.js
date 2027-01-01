// 8R Hi Timer — RACE setup (design §2 race_setup, §5 key map)
// Skeleton controls: mode (16 stages / 8 stations), run distance, start stage, countdown ON/OFF.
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
import { px } from '@zos/utils'
import { COLORS, DEFAULT_RACE_STATIONS, RACE_LIMITS, STAGE } from '../../lib/constants'
import { normalizeSettings } from '../../lib/engine'
import { loadSettings, saveSettings } from '../../lib/storage'
import { t } from '../../lib/i18n'

const ROW_X = 56
const ROW_W = 354
const ROW_H = 54
const ROW_GAP = 8
const ROW_TOP = 92

Page({
  state: {
    focus: 0,
    draft: null,
    rowBg: [],
    rowValue: [],
    rowLabel: [],
  },
  onInit() {
    this.state.focus = 0
    this.state.draft = loadSettings()
    this.state.rowBg = []
    this.state.rowValue = []
    this.state.rowLabel = []
  },
  build() {
    createWidget(widget.FILL_RECT, { x: 0, y: 0, w: px(466), h: px(466), color: COLORS.BG })

    const title = createWidget(widget.TEXT, {
      x: px(83),
      y: px(46),
      w: px(300),
      h: px(34),
      color: COLORS.ACCENT,
      text_size: px(22),
      align_h: align.CENTER_H,
      align_v: align.CENTER_V,
      text_style: text_style.NONE,
      text: t('raceSetupTitle'),
    })
    title.setEnable(false)

    const labels = [t('rowMode'), t('rowDistance'), t('rowStart'), t('rowCountdown')]
    for (let i = 0; i < labels.length; i++) {
      const y = ROW_TOP + i * (ROW_H + ROW_GAP)
      const bg = createWidget(widget.FILL_RECT, {
        x: px(ROW_X),
        y: px(y),
        w: px(ROW_W),
        h: px(ROW_H),
        radius: px(16),
        color: COLORS.CARD,
      })
      const label = createWidget(widget.TEXT, {
        x: px(ROW_X + 16),
        y: px(y + 8),
        w: px(150),
        h: px(38),
        color: COLORS.SOFT,
        text_size: px(17),
        align_h: align.LEFT,
        align_v: align.CENTER_V,
        text_style: text_style.NONE,
        text: labels[i],
      })
      label.setEnable(false)
      this.state.rowLabel.push(label)
      const value = createWidget(widget.TEXT, {
        x: px(ROW_X + 160),
        y: px(y + 8),
        w: px(ROW_W - 176),
        h: px(38),
        color: COLORS.TEXT,
        text_size: px(18),
        align_h: align.RIGHT,
        align_v: align.CENTER_V,
        text_style: text_style.NONE,
        text: '',
      })
      value.setEnable(false)
      const rowIndex = i
      bg.addEventListener(event.CLICK_UP, () => {
        this.state.focus = rowIndex
        this.changeValue(rowIndex)
        this.refresh()
      })
      this.state.rowBg.push(bg)
      this.state.rowValue.push(value)
    }

    const hint = createWidget(widget.TEXT, {
      x: px(63),
      y: px(350),
      w: px(340),
      h: px(44),
      color: COLORS.MUTED,
      text_size: px(14),
      align_h: align.CENTER_H,
      align_v: align.CENTER_V,
      text_style: text_style.WRAP,
      text: t('setupHint'),
    })
    hint.setEnable(false)

    this.refresh()

    onKey({
      callback: (key, keyEvent) => this.handleKey(key, keyEvent),
    })
  },
  maxStart() {
    return this.state.draft.raceMode === 'WORK' ? RACE_LIMITS.STATIONS : RACE_LIMITS.RUNS * 2
  },
  stageLabel(index) {
    const source =
      this.state.draft.raceMode === 'WORK'
        ? DEFAULT_RACE_STATIONS.filter((st) => st.type === STAGE.WORK)
        : DEFAULT_RACE_STATIONS
    const stage = source[index] || source[0]
    return stage.label
  },
  valueText(i) {
    const s = this.state.draft
    if (i === 0) return s.raceMode === 'WORK' ? t('valWorkOnly') : t('valFull')
    if (i === 1) return s.distanceM + ' m'
    if (i === 2) return this.stageLabel(s.startIndex)
    return s.countdownOn ? t('valOn') : t('valOff')
  },
  changeValue(i) {
    const d = this.state.draft
    if (i === 0) {
      d.raceMode = d.raceMode === 'WORK' ? 'FULL' : 'WORK'
      const max = this.maxStart()
      if (d.startIndex >= max) d.startIndex = 0
    } else if (i === 1) {
      const next = d.distanceM + RACE_LIMITS.DISTANCE_STEP
      d.distanceM = next > RACE_LIMITS.DISTANCE_MAX ? RACE_LIMITS.DISTANCE_MIN : next
    } else if (i === 2) {
      const max = this.maxStart()
      d.startIndex = (d.startIndex + 1) % max
    } else if (i === 3) {
      d.countdownOn = !d.countdownOn
    }
    this.state.draft = normalizeSettings(d)
    this.state.draft.startIndex = Math.min(this.state.draft.startIndex, this.maxStart() - 1)
  },
  refresh() {
    for (let i = 0; i < this.state.rowBg.length; i++) {
      const y = ROW_TOP + i * (ROW_H + ROW_GAP)
      const bg = this.state.rowBg[i]
      bg.setProperty(prop.MORE, {
        x: px(ROW_X),
        y: px(y),
        w: px(ROW_W),
        h: px(ROW_H),
        color: i === this.state.focus ? COLORS.ACCENT : COLORS.CARD,
      })
      this.state.rowLabel[i].setProperty(prop.MORE, {
        color: i === this.state.focus ? COLORS.TEXT : COLORS.SOFT,
      })
      this.state.rowValue[i].setProperty(prop.MORE, { text: this.valueText(i) })
    }
  },
  handleKey(key, keyEvent) {
    if (keyEvent !== KEY_EVENT_CLICK) return false
    if (key === KEY_UP) {
      this.state.focus = (this.state.focus + 3) % 4
      this.refresh()
      return true
    }
    if (key === KEY_DOWN) {
      this.state.focus = (this.state.focus + 1) % 4
      this.refresh()
      return true
    }
    if (key === KEY_SELECT) {
      this.changeValue(this.state.focus)
      this.refresh()
      return true
    }
    if (key === KEY_BACK) {
      saveSettings(this.state.draft)
      back()
      return true
    }
    return false
  },
  onDestroy() {
    offKey()
  },
})
