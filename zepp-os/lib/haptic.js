// 8R Hi Timer — vibration feedback (design §6.2)
// @zos/sensor Vibrator, API_LEVEL 2.0 scene constants.
// Fix vs design draft: VIBRATOR_SCENE_SHORT_LIGHT is imported explicitly (the draft used it
// without importing it) and start() always receives an { mode } object.

import {
  Vibrator,
  VIBRATOR_SCENE_DURATION,
  VIBRATOR_SCENE_SHORT_LIGHT,
  VIBRATOR_SCENE_SHORT_STRONG,
  VIBRATOR_SCENE_STRONG_REMINDER,
} from '@zos/sensor'

const vibrator = new Vibrator()
let enabled = true

export function setHapticEnabled(on) {
  enabled = !!on
  if (!enabled) vibrator.stop()
}

export const haptic = {
  // countdown 3 - 2 - 1
  tick() {
    if (!enabled) return
    vibrator.stop()
    vibrator.start({ mode: VIBRATOR_SCENE_SHORT_LIGHT })
  },
  // GO! — 600 ms strong pulse
  go() {
    if (!enabled) return
    vibrator.stop()
    vibrator.start({ mode: VIBRATOR_SCENE_DURATION })
  },
  // stage / interval switch
  lap() {
    if (!enabled) return
    vibrator.stop()
    vibrator.start({ mode: VIBRATOR_SCENE_SHORT_STRONG })
  },
  // workout finished — four pulses in 1200 ms
  finish() {
    if (!enabled) return
    vibrator.stop()
    vibrator.start({ mode: VIBRATOR_SCENE_STRONG_REMINDER })
  },
  stopAll() {
    vibrator.stop()
  },
}
