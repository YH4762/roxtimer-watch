// 8R Hi Timer — Home (design §4 layout, §5 key map)
import { createWidget, widget, align, text_style, prop, event } from '@zos/ui'
import { push } from '@zos/router'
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
import { t } from '../../lib/i18n'

const CARD_X = 58
const CARD_W = 350
const CARD_H = 96
const RACE_Y = 104
const HIIT_Y = 212

Page({
  state: {
    focus: 0,
    cards: [],
    subTexts: [],
  },
  onInit() {
    this.state.focus = 0
    this.state.cards = []
    this.state.subTexts = []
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
      text: t('appTitle'),
    })
    title.setEnable(false)

    const raceCard = createWidget(widget.FILL_RECT, {
      x: px(CARD_X),
      y: px(RACE_Y),
      w: px(CARD_W),
      h: px(CARD_H),
      radius: px(24),
      color: COLORS.CARD,
    })
    const raceLabel = createWidget(widget.TEXT, {
      x: px(CARD_X),
      y: px(RACE_Y + 10),
      w: px(CARD_W),
      h: px(44),
      color: COLORS.TEXT,
      text_size: px(34),
      align_h: align.CENTER_H,
      align_v: align.CENTER_V,
      text_style: text_style.NONE,
      text: t('race'),
    })
    raceLabel.setEnable(false)
    const raceSub = createWidget(widget.TEXT, {
      x: px(CARD_X),
      y: px(RACE_Y + 56),
      w: px(CARD_W),
      h: px(26),
      color: COLORS.MUTED,
      text_size: px(15),
      align_h: align.CENTER_H,
      align_v: align.CENTER_V,
      text_style: text_style.NONE,
      text: t('raceSub'),
    })
    raceSub.setEnable(false)
    this.state.subTexts.push(raceSub)
    raceCard.addEventListener(event.CLICK_UP, () => this.startMode('RACE'))

    const hiitCard = createWidget(widget.FILL_RECT, {
      x: px(CARD_X),
      y: px(HIIT_Y),
      w: px(CARD_W),
      h: px(CARD_H),
      radius: px(24),
      color: COLORS.CARD,
    })
    const hiitLabel = createWidget(widget.TEXT, {
      x: px(CARD_X),
      y: px(HIIT_Y + 10),
      w: px(CARD_W),
      h: px(44),
      color: COLORS.TEXT,
      text_size: px(34),
      align_h: align.CENTER_H,
      align_v: align.CENTER_V,
      text_style: text_style.NONE,
      text: t('hiit'),
    })
    hiitLabel.setEnable(false)
    const hiitSub = createWidget(widget.TEXT, {
      x: px(CARD_X),
      y: px(HIIT_Y + 56),
      w: px(CARD_W),
      h: px(26),
      color: COLORS.MUTED,
      text_size: px(15),
      align_h: align.CENTER_H,
      align_v: align.CENTER_V,
      text_style: text_style.NONE,
      text: t('hiitSub'),
    })
    hiitSub.setEnable(false)
    this.state.subTexts.push(hiitSub)
    hiitCard.addEventListener(event.CLICK_UP, () => this.startMode('HIIT'))

    this.state.cards = [raceCard, hiitCard]

    createWidget(widget.BUTTON, {
      x: px(76),
      y: px(352),
      w: px(108),
      h: px(52),
      radius: px(16),
      normal_color: COLORS.CARD,
      press_color: COLORS.ACCENT,
      text: t('setupRace'),
      text_size: px(15),
      color: COLORS.SOFT,
      click_func: () => push({ url: 'page/race_setup/index' }),
    })
    createWidget(widget.BUTTON, {
      x: px(186),
      y: px(352),
      w: px(94),
      h: px(52),
      radius: px(16),
      normal_color: COLORS.CARD,
      press_color: COLORS.ACCENT,
      text: t('history'),
      text_size: px(15),
      color: COLORS.SOFT,
      click_func: () => push({ url: 'page/history/index' }),
    })
    createWidget(widget.BUTTON, {
      x: px(282),
      y: px(352),
      w: px(108),
      h: px(52),
      radius: px(16),
      normal_color: COLORS.CARD,
      press_color: COLORS.ACCENT,
      text: t('setupHiit'),
      text_size: px(15),
      color: COLORS.SOFT,
      click_func: () => push({ url: 'page/hiit_setup/index' }),
    })

    this.refreshFocus()

    onKey({
      callback: (key, keyEvent) => this.handleKey(key, keyEvent),
    })
  },
  refreshFocus() {
    for (let i = 0; i < this.state.cards.length; i++) {
      const card = this.state.cards[i]
      if (!card) continue
      const color = i === this.state.focus ? COLORS.ACCENT : COLORS.CARD
      card.setProperty(prop.MORE, {
        x: px(CARD_X),
        y: px(i === 0 ? RACE_Y : HIIT_Y),
        w: px(CARD_W),
        h: px(CARD_H),
        color: color,
      })
      // sub label: white on the orange focused card, neutral grey otherwise
      const sub = this.state.subTexts[i]
      if (sub) {
        sub.setProperty(prop.MORE, {
          color: i === this.state.focus ? COLORS.TEXT : COLORS.MUTED,
        })
      }
    }
  },
  startMode(mode) {
    push({ url: 'page/timer/index', params: { mode: mode } })
  },
  handleKey(key, keyEvent) {
    if (keyEvent !== KEY_EVENT_CLICK) return false
    if (key === KEY_UP || key === KEY_DOWN) {
      this.state.focus = this.state.focus === 0 ? 1 : 0
      this.refreshFocus()
      return true
    }
    if (key === KEY_SELECT) {
      this.startMode(this.state.focus === 0 ? 'RACE' : 'HIIT')
      return true
    }
    if (key === KEY_BACK) {
      // let the system perform the default BACK action (exit the Mini Program)
      return false
    }
    return false
  },
  onDestroy() {
    offKey()
  },
})
