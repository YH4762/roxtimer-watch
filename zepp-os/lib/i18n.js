// 8R Hi Timer — label lookup (ko / en)
// Uses @zos/i18n getText() with the po files under page/i18n/*.po and an English fallback map so a
// missing translation never shows a raw key on the watch.

import { getText } from '@zos/i18n'

export const FALLBACK = {
  appTitle: '8R HI TIMER',
  race: 'RACE',
  raceSub: '16-STAGE HYBRID RACE',
  hiit: 'HIIT',
  hiitSub: '8 ROUNDS INTERVAL',
  setupRace: 'RACE SET',
  history: 'HISTORY',
  setupHiit: 'HIIT SET',

  raceSetupTitle: 'RACE SETUP',
  hiitSetupTitle: 'HIIT SETUP',
  rowMode: 'Mode',
  rowDistance: 'Run distance',
  rowStart: 'Start stage',
  rowCountdown: '3-2-1 countdown',
  rowRounds: 'Rounds',
  rowWork: 'Work (sec)',
  rowRest: 'Rest (sec)',
  valFull: '16 stages',
  valWorkOnly: '8 stations',
  valOn: 'ON',
  valOff: 'OFF',
  setupHint: 'UP/DOWN move · SELECT change · BACK save',

  paused: 'PAUSED',
  finish: 'FINISH',
  go: 'GO!',
  nextPrefix: 'NEXT  ',
  totalPrefix: 'TOTAL  ',
  lastStage: 'LAST STAGE',
  timerHint: 'SELECT pause · DOWN next · BACK home',
  countdownHint: 'SELECT x2 or double tap: GO!',
  pausedHint: 'SELECT resume · DOWN finish · BACK home',
  finishHint: 'Saved · SELECT home',
  savedLabel: 'Saved to history',

  historyTitle: 'HISTORY',
  noRecords: 'No records yet',
  historyHint: 'SELECT select · twice delete · BACK home',
  confirmDelete: 'Again: delete',

  stageRun: 'RUN',
  stageWork: 'WORK',
  stageRest: 'REST',
}

export function t(key) {
  let value = ''
  try {
    value = getText(key)
  } catch (e) {
    value = ''
  }
  if (!value || value === key) return FALLBACK[key] || key
  return value
}
