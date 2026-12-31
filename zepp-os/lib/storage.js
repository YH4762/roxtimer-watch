// 8R Hi Timer — offline local storage (design §6.4)
// @zos/storage LocalStorage (API_LEVEL 3.0+), permission: device:os.local_storage
// Fix vs design draft: `new LocalStorage('8r_hi_timer_store')` passed a bare string as the
// optional storagePath argument. The default Mini Program storage file is used instead.

import { LocalStorage } from '@zos/storage'
import { MAX_RECORDS, STORAGE_KEYS } from './constants'
import { DEFAULT_SETTINGS, normalizeSettings } from './engine'

let store = null

function getStore() {
  if (!store) store = new LocalStorage()
  return store
}

export function loadSettings() {
  let raw = ''
  try {
    raw = getStore().getItem(STORAGE_KEYS.SETTINGS, '')
  } catch (e) {
    raw = ''
  }
  if (!raw) return normalizeSettings(DEFAULT_SETTINGS)
  try {
    return normalizeSettings(JSON.parse(raw))
  } catch (e) {
    return normalizeSettings(DEFAULT_SETTINGS)
  }
}

export function saveSettings(settings) {
  const normalized = normalizeSettings(settings)
  getStore().setItem(STORAGE_KEYS.SETTINGS, JSON.stringify(normalized))
  return normalized
}

export function ensureDefaults() {
  const rawSettings = getStore().getItem(STORAGE_KEYS.SETTINGS, '')
  if (!rawSettings) saveSettings(DEFAULT_SETTINGS)
  const rawRecords = getStore().getItem(STORAGE_KEYS.RECORDS, '')
  if (!rawRecords) getStore().setItem(STORAGE_KEYS.RECORDS, '[]')
}

export function loadRecords() {
  let raw = '[]'
  try {
    raw = getStore().getItem(STORAGE_KEYS.RECORDS, '[]')
  } catch (e) {
    raw = '[]'
  }
  try {
    const list = JSON.parse(raw)
    return Array.isArray(list) ? list : []
  } catch (e) {
    return []
  }
}

export function saveRecord(record) {
  const list = loadRecords()
  list.unshift({
    id: `${Date.now()}`,
    mode: record.mode,
    dateIso: record.dateIso,
    totalMs: record.totalMs,
    splitsMs: record.splitsMs,
    configSummary: record.configSummary,
  })
  const capped = list.slice(0, MAX_RECORDS)
  getStore().setItem(STORAGE_KEYS.RECORDS, JSON.stringify(capped))
  return capped.length
}

export function deleteRecordById(id) {
  const next = loadRecords().filter((r) => r.id !== id)
  getStore().setItem(STORAGE_KEYS.RECORDS, JSON.stringify(next))
  return next.length
}

export function clearRecords() {
  getStore().setItem(STORAGE_KEYS.RECORDS, '[]')
}
