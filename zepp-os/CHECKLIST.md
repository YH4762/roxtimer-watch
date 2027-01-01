# 8R Hi Timer — Zepp OS verification result & release checklist

Date: 2027-01-01 (KST) · Prepared by Pickle (감귤포메팀 PM) · Target: Amazfit T-Rex 3 Pro (44mm)

---

## 1. Verification result (done on 2027-01-01)

| Check | Result |
| --- | --- |
| Manifest vs official schema `docs.zepp.com/schemas/app.schema.json` | **VALID** (`app.json`) — design-doc draft also passes the schema but carries the non-schema field `dw` and mixed `platforms` entries that break the build (see §2) |
| `zeus build` (Zeus CLI v1.10.3, Node v22.20.0) | **PASS** — produced `dist/1145690-8R_Hi_Timer-1.0.0-20270101100426.zab` (203,128 bytes). Packed `device.zip` → `app.json`: `appId=1145690`, platforms `10682625`/`10682627` only; `assets/icon.png` 124×124 (new 8R icon, transparent outside circle, 0 near-black pixels); 6 JS bundles compiled, 2 PNGs converted |
| Official pre-publish checker (`zepp-health/zeppos-skills` → `pre_publish_check.mjs`) | **release_ready=true**, hard_block=0, policy_block=0, warning=0, manual_review=2 (Console privacy disclosure, Console screenshots/qualification) |
| `node --check` ESM parse of every JS file | **11/11 PASS** (`app.js`, `lib/*` ×5, `page/*/index.js` ×5) |
| Engine unit tests (fake clock, no simulator) | **79/79 PASS** — countdown 3-2-1 → GO! 420 ms, RACE lap & splits, pause exclusion, HIIT auto-advance, long-gap catch-up, skip, finishNow, settings clamps, record shape |
| Trademark scan of the whole project + store copy | **0 hits** |
| Offline / permissions | `permissions: ["device:os.local_storage"]` only; no network permission, no app-side, no SDK |

### Device facts confirmed against official docs (2027-01-01)

- Device list / `devices.json`: Amazfit T-Rex 3 Pro (44mm) — latest **API_LEVEL 5.0**, Zepp OS 5.0,
  `deviceSource` `10682624` (Mainland China, marked `*`), `10682625`, `10682627`, Round **466×466**, **4** physical keys,
  `recommendedMinVersion.standalone = 3.0.0`, watchface preview 314×314.
- The brief said `API_LEVEL 4.2`; the current official table now lists 5.0. The app only uses APIs available since
  API_LEVEL 3.0 (LocalStorage 3.0, Vibrator 2.0, display 2.0/2.1, onKey 2.0), so it runs on 4.2 firmware too.
  `runtime.apiVersion` = `{ compatible: "4.2", target: "5.0", minVersion: "3.0" }`.
- T-Rex 3 Pro 44mm is a native four-key watch (`keyType` `sport_40`): `KEY_UP` / `KEY_DOWN` / `KEY_SELECT` / `KEY_BACK`.
  There is no crown and no System Button Mode; `KEY_SHORTCUT` / `KEY_HOME` are not the keys this model emits.

---

## 2. Issues found in the design doc and how they were fixed

| # | Design doc (§) | Issue | Fix in this repo |
| --- | --- | --- | --- |
| 1 | §3 `app.json` `platforms` | Mixed `{ "st": "r", "dw": 466 }` with device entries. `dw` is not an `app.json` field (designWidth belongs to the target), `sr` is missing. With this draft `zeus build` fails: *"The icon in app.json is empty or the image does not exist"*. | Two entries `{ name, deviceSource, st: "r", sr: "w466" }` for 10682625 / 10682627, `designWidth: 466` at target level. Build passes. |
| 2 | §2 `assets/r466/` + target key `trex3pro-44` | Zeus resolves assets by target key: with `deviceSource` entries the folder must be `assets/<targetKey>/` (with `st`/`sr`-only entries it is `assets/<targetKey>.<st>/`). `assets/r466/` is never found. | Folders renamed to `assets/trex3pro-44/` (`icon.png`, `mascot_sprint.png`). |
| 3 | §2 icon spec "324×324 or 466×466" | Confused with watchface preview (314×314). Official app icon: **124×124** PNG with transparent safe area; `zeus build` auto-resizes `icon.png` to 124. Store icon: **240×240** PNG. | `assets/trex3pro-44/icon.png` (124×124 RGBA, new 8R typographic icon — zeus keeps it as-is) and `store-icon-240.png` (240×240). |
| 4 | §5 `KEY_SHORTCUT` → SELECT | `KEY_SHORTCUT` belongs to 2/3-key devices; T-Rex 3 Pro 44 (sport_40) emits `KEY_SELECT`. Also `offKey()` takes **no arguments**, `onKey` callback must return a boolean. | `page/*/index.js` handle `KEY_UP/DOWN/SELECT/BACK` on `KEY_EVENT_CLICK`, return `true` to consume, call `offKey()` with no args. |
| 5 | §6.2 `haptic.js` | Uses `VIBRATOR_SCENE_SHORT_LIGHT` without importing it; imports `VIBRATOR_SCENE_SHORT_MIDDLE` unused. | Explicit import; `start({ mode })` object kept (required — a bare constant is ignored). |
| 6 | §6.3 power | Only lists `setPageBrightTime` / `pauseDropWristScreenOff`; no reset calls. | `resetDropWristScreenOff()` + `resetPageBrightTime()` on finish and in `onDestroy`; bright time renewed every 30 s while running. |
| 7 | §6.4 `new LocalStorage('8r_hi_timer_store')` | Constructor argument is an optional **storage file path**; a bare label is not a documented path. | `new LocalStorage()` (default Mini Program storage file). `device:os.local_storage` permission kept. |
| 8 | §6.1 code | Only a 2-line `DEFAULT_RACE_STATIONS` snippet and the timing formula were provided; engine, pages, i18n were absent. | Full skeleton filled in: `lib/engine.js` (dependency-free, unit-tested), `lib/i18n.js`, 5 pages, `.po` files. Provenance table in `README.md`. |
| 9 | §6.1 HIIT stage list | Not specified whether the last round ends with a rest. | Rest only between rounds (`rounds + (rounds-1)` intervals when rest > 0), total = rounds×work + (rounds-1)×rest. |
| 10 | §5 UP in RUNNING | "previous stage after confirm **or** view/brightness switch" — ambiguous. | Skeleton maps UP in RUNNING to toggling the always-on screen; documented in README. |
| 11 | §3 `apiVersion` 4.2/4.2 | Device API_LEVEL is 5.0 in the current table; `minVersion: "3.0"` used. | `compatible "4.2"`, `target "5.0"`, `minVersion "3.0"`. |
| 12 | appId `1000001` | Placeholder; Console issues the real id and the package must carry it. | Replaced with the Console-issued **`appId 1145690`** (2027-01-01); rebuilt and verified inside the `.zab`. |

Trademark scan: the design doc had **0** forbidden marks. The Muse store copy had them in 3 places (an internal
warning line, a Reddit heading, and one Korean community line) — cleaned in `STORE_COPY.md §6`; the full
line-by-line diff is in the Drive report `2027-01-01_피클_ZeppOS_검증및출시체크리스트.md`.

---

## 3. Real-device / simulator test procedure (T-Rex 3 Pro 44mm)

### A. Prepare (once)

```sh
node -v                      # ≥ 18
npm i -g @zeppos/zeus-cli
zeus -v                      # verified with v1.10.3
cd zepp-os                   # this folder
zeus login                   # Zepp developer account (needed for preview only)
```

### B. Simulator (no watch needed)

1. Install & launch **Zepp OS Device Simulator** (docs: Guides → Tools → Simulator; download a 466×466 round device image).
2. `zeus dev` — compiles and hot-reloads into the connected simulator.
3. Walk the flow: home → RACE card → countdown → GO! → lap → pause → finish → history → two-tap delete.
4. Check the round 466×466 crop: no text or button clipped at the circle edge.

### C. Real watch preview (QR)

1. On the phone: Zepp App → **Profile** → bound device → scroll to bottom → **Developer Mode** → enable.
2. In the project: `zeus preview` (or `zeus preview -t trex3pro-44`), wait for the QR code in the terminal.
3. Phone: Developer Mode → scan the QR → install on the watch.
4. Repeat after every fix. `zeus build` is only for the console upload (`.zab`).

### D. Device test cases (tick on the watch)

- [ ] App launches from the app list; title `8R HI TIMER` (en) / `8R하이타이머` (ko).
- [ ] Home: UP/DOWN moves focus (orange), SELECT or tap starts the focused mode.
- [ ] Countdown: 3 → 2 → 1 → GO! (420 ms), short vibration at each step, 600 ms pulse at GO!.
- [ ] Countdown skip: SELECT ×2 or double tap → immediate GO!.
- [ ] RACE: DOWN advances stage (label + split), vibration on every stage, progress `n/16`.
- [ ] RACE WORK mode: 8 stations only; start stage from settings is honoured.
- [ ] HIIT: work/rest auto-advance, remaining countdown, vibration at every switch, finish after last work.
- [ ] Pause: SELECT pauses (elapsed freezes); UP or SELECT resumes; elapsed excludes paused time.
- [ ] BACK during RUNNING: first tap ignored, second tap within 1.5 s pauses (anti-mistouch).
- [ ] PAUSED → DOWN finishes & saves one record; FINISH → SELECT/UP/DOWN returns home.
- [ ] Screen stays on while running (`pauseDropWristScreenOff`); UP toggles always-on; screen behaviour restores after finish.
- [ ] History: newest record on top with date / mode / total; SELECT twice within 1.5 s deletes.
- [ ] Settings persist after closing the app (`LocalStorage`), records capped at 100.
- [ ] Reboot / reinstall: data cleared on uninstall (expected, stated in store description).
- [ ] Check `keyType` (`getDeviceInfo().keyType` → `sport_40`) and confirm a physical-button log for each key once.

---

## 4. Zepp Developer Console — registration & submission checklist

1. **Account**: Zepp account + developer onboarding at https://console.zepp.com (individual developer is fine for free apps).
2. **Create App** — done 2027-01-01: `8R Hi Timer`, **appId `1145690`** (status Ready for Submission) is already in `app.json` → `zeus build` produces `dist/1145690-…zab`.
3. **Package**: upload the freshly built `.zab` (appId inside must match the console entry).
4. **Country/region**: select listing regions (KR + global; US/UK etc.).
5. **Category**: standard Mini Program — Health & Fitness / Sports. Do **not** select Workout Extension
   (this package has no `data-widget`).
6. **Supported devices**: auto-recognised from the package (T-Rex 3 Pro 44mm via deviceSource 10682625 / 10682627).
7. **Languages**: English (`en-US`, default) + Korean (`ko-KR`); name, short & long description, screenshots all
   in both languages, and packaged i18n app names match (`8R Hi Timer` / `8R하이타이머`).
8. **Store icon**: `store-icon-240.png` — 240×240 RGBA PNG, circular, transparent outside the circle.
   New `8R` typographic icon (electric orange `#FF6B00` → deep burnt orange `#B83800` gradient disc, white bold `8R`,
   white stopwatch ring + crown) — replaces the old black-disc mascot icon, so the solid-black backplate concern is gone.
   Watch icon: `assets/trex3pro-44/icon.png` (124×124 RGBA, same design).
9. **Screenshots**: 3+ × 360×360 PNG, real UI, transparent circular silhouette, text in listing language.
   None captured yet (need simulator/device capture).
10. **Privacy statement**: paste `STORE_COPY.md §5` (offline, no data collection, LocalStorage on device only).
11. **Calling permissions**: `device:os.local_storage` only; SDK included: No.
12. **Pricing**: Free (official paid channel currently requires certified corporate developer). If KiezelPay /
    external unlock is added, switch to In-App Purchase and disclose method + scope in both descriptions.
13. **Support contact**: recommended in the description — owner must pick an e-mail address.
14. **Trademark & naming**: app name, vender `Younghwan Choi`, description contain no official brand names
    and no third-party race marks; independent-app disclaimer included in both languages.
15. **Submit for Approval** → review usually 1–5 working days; rejected items → Edit → resubmit.
16. After approval: version upgrades use **Version Upgrade** with incremented `version.code` / `version.name`.

---

## 5. Owner decisions (영환님)

Resolved 2027-01-01:
1. **appId** — `1145690` issued in the Zepp Console and applied in `app.json`; rebuilt `.zab` and uploaded to Drive.
2. **10682624 (Mainland China variant)** — excluded; only the global `10682625` / `10682627` are declared.
3. **Icon** — new `8R` typographic icon (orange gradient disc, white `8R`, stopwatch ring + crown) replaces the mascot icon.

Still pending:
4. **Store text & assets** — approve `STORE_COPY.md`; pick a support e-mail; approve/capture the 4 screenshots 360×360.
