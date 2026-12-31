// 8R Hi Timer — Zepp OS constants
// Palette (§4) and the 16-stage base list (§6.1) follow
// 2026-12-31_제미니_ZeppOS_이식설계.md. Everything else is the verification skeleton.

// RGB565-safe palette: neutrals keep R = G = B (design §4)
export const COLORS = {
  BG: 0x000000,
  ACCENT: 0xFF6B00,
  GO: 0xFFD600,
  CARD: 0x181818,
  LINE: 0x2A2A2A,
  MUTED: 0x8A8A8A,
  SOFT: 0xB0B0B0,
  TEXT: 0xFFFFFF,
}

export const STAGE = {
  RUN: 'RUN',
  WORK: 'WORK',
  REST: 'REST',
}

export const RACE_LIMITS = {
  RUNS: 8,
  STATIONS: 8,
  DISTANCE_MIN: 500,
  DISTANCE_MAX: 1200,
  DISTANCE_STEP: 100,
  DEFAULT_DISTANCE: 1000,
}

export const HIIT_LIMITS = {
  ROUNDS_MIN: 1,
  ROUNDS_MAX: 30,
  WORK_MIN: 5,
  WORK_MAX: 600,
  WORK_STEP: 5,
  REST_MIN: 0,
  REST_MAX: 600,
  REST_STEP: 5,
  DEFAULT_ROUNDS: 8,
  DEFAULT_WORK_S: 40,
  DEFAULT_REST_S: 20,
}

// Countdown 3 → 2 → 1 → GO! (GO! stays 420 ms, design §6.1)
export const COUNTDOWN = {
  SECONDS: 3,
  GO_FLASH_MS: 420,
}

export const STORAGE_KEYS = {
  SETTINGS: 'settings_v1',
  RECORDS: 'records_v1',
}

export const MAX_RECORDS = 100

// Race default 16 stages — Run 1..8 alternating with Station 1..8 (design §6.1, no third-party marks)
export const DEFAULT_RACE_STATIONS = [
  { id: 1, type: STAGE.RUN, label: 'Run 1', distanceM: 1000, enabled: true },
  { id: 2, type: STAGE.WORK, label: 'Station 1', enabled: true },
  { id: 3, type: STAGE.RUN, label: 'Run 2', distanceM: 1000, enabled: true },
  { id: 4, type: STAGE.WORK, label: 'Station 2', enabled: true },
  { id: 5, type: STAGE.RUN, label: 'Run 3', distanceM: 1000, enabled: true },
  { id: 6, type: STAGE.WORK, label: 'Station 3', enabled: true },
  { id: 7, type: STAGE.RUN, label: 'Run 4', distanceM: 1000, enabled: true },
  { id: 8, type: STAGE.WORK, label: 'Station 4', enabled: true },
  { id: 9, type: STAGE.RUN, label: 'Run 5', distanceM: 1000, enabled: true },
  { id: 10, type: STAGE.WORK, label: 'Station 5', enabled: true },
  { id: 11, type: STAGE.RUN, label: 'Run 6', distanceM: 1000, enabled: true },
  { id: 12, type: STAGE.WORK, label: 'Station 6', enabled: true },
  { id: 13, type: STAGE.RUN, label: 'Run 7', distanceM: 1000, enabled: true },
  { id: 14, type: STAGE.WORK, label: 'Station 7', enabled: true },
  { id: 15, type: STAGE.RUN, label: 'Run 8', distanceM: 1000, enabled: true },
  { id: 16, type: STAGE.WORK, label: 'Station 8', enabled: true },
]
