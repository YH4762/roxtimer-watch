// 8R Hi Timer — History (design §2 history: date-grouped records, two-tap delete)
// Skeleton shows the latest 5 of up to MAX_RECORDS (100) saved records.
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
import { COLORS } from '../../lib/constants'
import { formatClock } from '../../lib/engine'
import { deleteRecordById, loadRecords } from '../../lib/storage'
import { t } from '../../lib/i18n'

const ROW_X = 58
const ROW_W = 350
const ROW_H = 50
const ROW_GAP = 6
const ROW_TOP = 92
const VISIBLE = 5
const DELETE_CONFIRM_MS = 1500

Page({
  state: {
    records: [],
    focus: 0,
    pendingDeleteId: '',
    pendingAtMs: 0,
    rowBg: [],
    rowText: [],
    emptyText: null,
    hintText: null,
  },
  onInit() {
    this.state.records = []
    this.state.focus = 0
    this.state.pendingDeleteId = ''
    this.state.pendingAtMs = 0
    this.state.rowBg = []
    this.state.rowText = []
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
      text: t('historyTitle'),
    })
    title.setEnable(false)

    this.state.emptyText = createWidget(widget.TEXT, {
      x: px(83),
      y: px(190),
      w: px(300),
      h: px(40),
      color: COLORS.MUTED,
      text_size: px(20),
      align_h: align.CENTER_H,
      align_v: align.CENTER_V,
      text_style: text_style.NONE,
      text: t('noRecords'),
    })
    this.state.emptyText.setEnable(false)

    for (let i = 0; i < VISIBLE; i++) {
      const y = ROW_TOP + i * (ROW_H + ROW_GAP)
      const bg = createWidget(widget.FILL_RECT, {
        x: px(ROW_X),
        y: px(y),
        w: px(ROW_W),
        h: px(ROW_H),
        radius: px(14),
        color: COLORS.CARD,
      })
      const label = createWidget(widget.TEXT, {
        x: px(ROW_X + 8),
        y: px(y + 6),
        w: px(ROW_W - 16),
        h: px(ROW_H - 12),
        color: COLORS.TEXT,
        text_size: px(16),
        align_h: align.CENTER_H,
        align_v: align.CENTER_V,
        text_style: text_style.ELLIPSIS,
        text: '',
      })
      label.setEnable(false)
      const rowIndex = i
      bg.addEventListener(event.CLICK_UP, () => this.activateRow(rowIndex))
      this.state.rowBg.push(bg)
      this.state.rowText.push(label)
    }

    this.state.hintText = createWidget(widget.TEXT, {
      x: px(63),
      y: px(352),
      w: px(340),
      h: px(44),
      color: COLORS.MUTED,
      text_size: px(13),
      align_h: align.CENTER_H,
      align_v: align.CENTER_V,
      text_style: text_style.WRAP,
      text: t('historyHint'),
    })
    this.state.hintText.setEnable(false)

    this.state.records = loadRecords()
    this.refresh()

    onKey({
      callback: (key, keyEvent) => this.handleKey(key, keyEvent),
    })
  },
  visibleRecords() {
    return this.state.records.slice(0, VISIBLE)
  },
  rowLabel(record, focused) {
    const date = (record.dateIso || '').slice(5)
    const base = date + '  ' + (record.mode || '') + '  ' + formatClock(record.totalMs || 0)
    if (focused && this.state.pendingDeleteId === record.id) {
      return t('confirmDelete')
    }
    return base
  },
  refresh() {
    const list = this.visibleRecords()
    if (this.state.focus >= list.length) this.state.focus = Math.max(0, list.length - 1)
    this.state.emptyText.setProperty(prop.MORE, {
      text: list.length === 0 ? t('noRecords') : '',
    })
    for (let i = 0; i < VISIBLE; i++) {
      const y = ROW_TOP + i * (ROW_H + ROW_GAP)
      const bg = this.state.rowBg[i]
      const record = list[i]
      const visible = !!record
      bg.setProperty(prop.MORE, {
        x: px(ROW_X),
        y: px(y),
        w: px(ROW_W),
        h: px(ROW_H),
        color: !visible ? COLORS.BG : i === this.state.focus ? COLORS.ACCENT : COLORS.CARD,
      })
      this.state.rowText[i].setProperty(prop.MORE, {
        text: visible ? this.rowLabel(record, i === this.state.focus) : '',
      })
    }
  },
  activateRow(index) {
    const list = this.visibleRecords()
    const record = list[index]
    if (!record) return
    this.state.focus = index
    const now = Date.now()
    if (this.state.pendingDeleteId === record.id && now - this.state.pendingAtMs <= DELETE_CONFIRM_MS) {
      this.state.pendingDeleteId = ''
      this.state.pendingAtMs = 0
      deleteRecordById(record.id)
      this.state.records = loadRecords()
    } else {
      this.state.pendingDeleteId = record.id
      this.state.pendingAtMs = now
    }
    this.refresh()
  },
  handleKey(key, keyEvent) {
    if (keyEvent !== KEY_EVENT_CLICK) return false
    const list = this.visibleRecords()
    if (key === KEY_UP) {
      if (list.length > 0) {
        this.state.focus = (this.state.focus + list.length - 1) % list.length
      }
      this.refresh()
      return true
    }
    if (key === KEY_DOWN) {
      if (list.length > 0) {
        this.state.focus = (this.state.focus + 1) % list.length
      }
      this.refresh()
      return true
    }
    if (key === KEY_SELECT) {
      this.activateRow(this.state.focus)
      return true
    }
    if (key === KEY_BACK) {
      back()
      return true
    }
    return false
  },
  onDestroy() {
    offKey()
  },
})
