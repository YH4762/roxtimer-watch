# 8R Hi Timer — Zepp OS (Amazfit T-Rex 3 Pro 44mm)

Offline 16-stage hybrid race & HIIT timer for **Amazfit T-Rex 3 Pro (44mm)**
· system `6.6.23.3` · Zepp OS 5.0 · round `466 × 466` · 4 physical keys (`UP` / `DOWN` / `SELECT` / `BACK`)
· `deviceSource` `10682625`, `10682627` (China variant `10682624` deliberately not declared — owner decision).

This folder is the **Zepp OS port** of the Wear OS app in this repository (`app/`, Gradle files — untouched).
It started from the Gemini design doc `2026-12-31_제미니_ZeppOS_이식설계.md` (Drive `01_SecondBrain/ai`) and was
verified/finished by Pickle on 2027-01-01.

## What comes from where

| File | Origin |
| --- | --- |
| `lib/constants.js` — palette, `DEFAULT_RACE_STATIONS` | design doc §4 / §6.1 |
| `lib/engine.js` — countdown/GO, RACE/HIIT state machine, `Date.now()` delta timing, record shape | design doc §6.1 (formula) + full implementation filled in during verification |
| `lib/haptic.js` — Vibrator wrapper (tick / go / lap / finish) | design doc §6.2 (fixed import of `VIBRATOR_SCENE_SHORT_LIGHT`) |
| `lib/storage.js` — LocalStorage settings + records (max 100) | design doc §6.4 (uses `new LocalStorage()` default file) |
| `app.json` — manifest | design doc §3 draft, **corrected** (see CHECKLIST.md) |
| `page/home`, `page/race_setup`, `page/hiit_setup`, `page/timer`, `page/history` | design doc §2/§4/§5 page list + layout; screen code filled in as a runnable skeleton |
| `lib/i18n.js`, `page/i18n/*.po` | design doc §2 `lib/i18n.js` + filled in (en / ko) |
| `assets/trex3pro-44/icon.png` | new `8R` typographic icon (orange gradient disc, 124×124 RGBA, drawn by Pickle on 2027-01-01) |
| `assets/trex3pro-44/mascot_sprint.png` | copied from the Wear OS v3 assets (`ic_launcher_foreground.png`) — kept as-is |
| `STORE_COPY.md`, `CHECKLIST.md` | Pickle verification output (trademark-cleaned store copy from Muse doc, release checklist) |

## Structure

```
app.json                 manifest (configVersion v3, designWidth 466, deviceSource 10682625/10682627)
app.js                   App() entry — initialises default settings/records
package.json             zeus scripts + @zeppos/device-types dev dependency
jsconfig.json / global.d.ts
lib/
  constants.js           palette (RGB565-safe) + 16-stage base list + limits
  engine.js              pure-JS timer engine (no @zos imports → unit-testable)
  haptic.js              @zos/sensor Vibrator wrapper
  storage.js             @zos/storage LocalStorage (permission device:os.local_storage)
  i18n.js                getText() with English fallback map
page/
  home/index.js          RACE / HIIT cards + RACE SET / HISTORY / HIIT SET buttons
  race_setup/index.js    16 stages | 8 stations, run distance 500–1200 m, start stage, countdown ON/OFF
  hiit_setup/index.js    rounds 1–30, work 5–600 s, rest 0–600 s, countdown ON/OFF
  timer/index.js         shared countdown 3-2-1 → GO! (420 ms), RACE/HIIT run, pause, finish, save
  history/index.js       latest 5 of up to 100 records, two-tap delete
  i18n/en-US.po, ko-KR.po
assets/trex3pro-44/
  icon.png               app icon, 124×124 RGBA (new 8R typographic icon; zeus build keeps it as-is)
  mascot_sprint.png      sprint mascot (Wear OS v3 asset, not yet drawn in UI)
store-icon-240.png       console store icon, 240×240 RGBA (same 8R icon)
```

## Build & test

Requirements: Node.js ≥ 18 (`zeus create` additionally recommends LTS), `npm i -g @zeppos/zeus-cli`.

```sh
npm i -g @zeppos/zeus-cli
npm install            # optional — type definitions only

zeus build             # → dist/<appId>-8R_Hi_Timer-1.0.0-<timestamp>.zab
zeus dev               # desktop simulator (Device Simulator → Download device image)
zeus login             # Zepp developer account (needed for preview)
zeus preview           # QR code → Zepp App → Profile → bound device → Developer Mode → scan
```

`appId` in `app.json` is **`1145690`** — the id issued by Zepp Developer Console for `8R Hi Timer`
(2027-01-01, status `Ready for Submission`). `deviceSource` covers only the global T-Rex 3 Pro (44mm)
variants `10682625` / `10682627` (China variant `10682624` excluded).

### Logic tests (no simulator needed)

The engine is dependency-free, so the harness runs with plain Node from the project root:

```sh
node tests/check-and-test.mjs
```

Checks: 11 files pass `node --check` (ESM) and 79 engine assertions (countdown, GO!, delta timing, pause
exclusion, HIIT auto-advance, catch-up after a long gap, skip, finishNow, settings clamps).
The harness is kept out of the `.zab` (only `app.json`, pages, assets and locale files are packed).

## Physical key map (T-Rex 3 Pro = native 4-key `sport_40`)

| Key | home | race_setup / hiit_setup | timer COUNTDOWN | timer RUNNING | timer PAUSED | timer FINISH |
| --- | --- | --- | --- | --- | --- | --- |
| UP | focus card | previous row | — | toggle always-on screen | resume | home |
| DOWN | focus card | next row | — | next stage / skip interval | finish & save | home |
| SELECT | start focused mode | change value | double click → GO! | pause | resume | home |
| BACK | system default (exit) | save + home | cancel → home | first tap arms, second within 1.5 s pauses | home | home |

Screen: double tap during countdown also jumps straight to GO! (design §6.1).

## Owner decisions

Resolved (2027-01-01):
1. **appId** — `1145690` applied in `app.json`, rebuilt (`dist/1145690-8R_Hi_Timer-1.0.0-*.zab`) and uploaded to Drive.
2. **10682624 (Mainland China variant)** — excluded; only the global `10682625` / `10682627` entries are declared.
3. **Icon** — replaced the black-disc mascot icon with the new `8R` typographic icon (electric orange `#FF6B00`
   → deep burnt orange `#B83800` gradient disc, white bold `8R`, stopwatch ring + crown, transparent outside the circle).

Still pending:
4. **Store copy approval** — `STORE_COPY.md` (also needs a support e-mail address and 3+ screenshots 360×360).
5. **Paid or free** — the official Zepp paid channel currently requires a certified corporate developer;
   individual developers publish free Mini Programs (in-app unlock e.g. KiezelPay needs disclosure).

See `CHECKLIST.md` for the full verification result and release checklist.
