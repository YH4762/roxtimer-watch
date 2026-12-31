// Verification harness for the 8R Hi Timer Zepp OS skeleton.
// 1) syntax-checks every .js file in the project (as ESM, the way zeus compiles it)
// 2) unit-tests lib/engine.js logic with a fake clock
import fs from 'node:fs'
import path from 'node:path'
import os from 'node:os'
import { fileURLToPath } from 'node:url'
import { execFileSync } from 'node:child_process'

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const NODE = process.execPath

function listJs(dir, out = []) {
  for (const name of fs.readdirSync(dir)) {
    const p = path.join(dir, name)
    const st = fs.statSync(p)
    if (st.isDirectory()) {
      if (name === 'node_modules' || name === 'dist') continue
      listJs(p, out)
    } else if (name.endsWith('.js')) out.push(p)
  }
  return out
}

const jsFiles = listJs(ROOT).sort()
let fail = 0
console.log('== node --check (ES module parse) ==')
for (const f of jsFiles) {
  const tmp = path.join(os.tmpdir(), 'check-' + f.replace(/[^a-zA-Z0-9]/g, '_') + '.mjs')
  fs.copyFileSync(f, tmp)
  try {
    execFileSync(NODE, ['--check', tmp], { stdio: 'pipe' })
    console.log('PASS  ' + path.relative(ROOT, f))
  } catch (e) {
    fail++
    console.log('FAIL  ' + path.relative(ROOT, f))
    console.log(String(e.stderr))
  }
}

// ---- engine unit tests (rewrite extensionless local import for Node ESM) ----
console.log('\n== engine unit tests ==')
const work = fs.mkdtempSync(path.join(os.tmpdir(), 'engine-'))
for (const name of ['constants', 'engine']) {
  let src = fs.readFileSync(path.join(ROOT, 'lib', name + '.js'), 'utf8')
  src = src.replace(/from '\.\/constants'/g, "from './constants.mjs'")
  fs.writeFileSync(path.join(work, name + '.mjs'), src)
}
const C = await import(path.join(work, 'constants.mjs'))
const E = await import(path.join(work, 'engine.mjs'))

let passed = 0
let failed = 0
function ok(cond, msg) {
  if (cond) {
    passed++
    console.log('  PASS  ' + msg)
  } else {
    failed++
    console.log('  FAIL  ' + msg)
  }
}
function eq(a, b, msg) {
  ok(a === b, msg + ' (' + JSON.stringify(a) + (a === b ? '' : ' !== ' + JSON.stringify(b)) + ')')
}

// clock helper
let t = 1_800_000_000_000
const clock = () => t
const advance = (ms) => {
  t += ms
}

// ---- 1. formatClock ----
eq(E.formatClock(0), '00:00', 'formatClock 0')
eq(E.formatClock(65000), '01:05', 'formatClock 65s')
eq(E.formatClock(3661000), '1:01:01', 'formatClock 1h')

// ---- 2. RACE config ----
const s = E.normalizeSettings({})
eq(s.raceMode, 'FULL', 'default raceMode FULL')
eq(s.distanceM, 1000, 'default distance 1000')
const raceCfg = E.buildRaceConfig({ distanceM: 800, startIndex: 0 })
eq(raceCfg.stages.length, 16, 'RACE FULL has 16 stages')
eq(raceCfg.stages[0].label, 'Run 1', 'first stage Run 1')
eq(raceCfg.stages[0].distanceM, 800, 'run distance applied (step 100)')
eq(raceCfg.stages[1].label, 'Station 1', 'second stage Station 1')
const workCfg = E.buildRaceConfig({ raceMode: 'WORK', startIndex: 5 })
eq(workCfg.stages.length, 3, 'RACE WORK startIndex 5 -> 3 of 8 stations')
eq(workCfg.stages[0].label, 'Station 6', 'WORK mode start stage is Station 6')

// ---- 3. countdown → GO → RUNNING ----
t = 1_800_000_000_000
const eng = new E.TimerEngine(raceCfg, clock)
let ev = eng.start()
eq(eng.phase, E.PHASE.COUNTDOWN, 'start() enters COUNTDOWN')
eq(ev[0].type, 'countdown', 'start emits countdown event')
advance(10)
ev = eng.update()
eq(ev[0].type, 'tick', 'first tick event')
eq(ev[0].seconds, 3, 'countdown shows 3')
advance(1000)
ev = eng.update()
eq(ev[0].seconds, 2, 'countdown shows 2 at +1010ms')
advance(1000)
ev = eng.update()
eq(ev[0].seconds, 1, 'countdown shows 1 at +2010ms')
advance(990)
ev = eng.update()
eq(ev[0].type, 'go', 'go event at 3000ms')
eq(eng.snapshot().showGo, true, 'snapshot shows GO!')
eq(eng.phase, E.PHASE.COUNTDOWN, 'GO! flash keeps COUNTDOWN for 420ms')
advance(421)
ev = eng.update()
eq(eng.phase, E.PHASE.RUNNING, 'RUNNING after GO! flash (3420ms)')
eq(eng.sessionStartedAtMs, 1_800_000_000_000 + 3420, 'session anchor = countdown start + 3420ms')

// ---- 4. RACE lap & splits ----
const tRun = t
advance(65600)
ev = eng.nextStage()
eq(ev[0].type, 'lap', 'nextStage emits lap')
eq(eng.index, 1, 'index advanced to Station 1')
eq(eng.splitsMs[0], 65601, 'run 1 split = 65601ms (clock was at +3421)')
eq(eng.totalElapsedMs(), 65601, 'total elapsed excludes countdown (3420ms)')
eq(eng.snapshot().stageRemainingMs, null, 'RACE stage has no countdown duration')
eq(eng.snapshot().nextLabel, 'Run 2', 'next stage hint Run 2')

// ---- 5. pause excludes paused time ----
advance(10000)
eng.togglePause()
eq(eng.phase, E.PHASE.PAUSED, 'togglePause -> PAUSED')
advance(50000)
eng.update()
eq(eng.totalElapsedMs(), 75601, 'elapsed frozen while paused')
eq(eng.stageElapsedMs(), 10000, 'stage elapsed frozen while paused')
eng.togglePause()
eq(eng.phase, E.PHASE.RUNNING, 'resume -> RUNNING')
advance(5000)
eq(eng.totalElapsedMs(), 80601, 'paused 50s is excluded from total')
eq(eng.stageElapsedMs(), 15000, 'paused 50s is excluded from stage')

// ---- 6. finish all 16 RACE stages ----
let guard = 0
while (eng.phase === E.PHASE.RUNNING && guard++ < 50) {
  advance(1000)
  eng.nextStage()
}
eq(eng.phase, E.PHASE.FINISH, 'FINISH after last stage')
eq(eng.splitsMs.length, 16, '16 splits recorded')
const rec = eng.buildRecord()
eq(rec.mode, 'RACE', 'record mode RACE')
ok(/^\d{4}-\d{2}-\d{2}$/.test(rec.dateIso), 'record dateIso ' + rec.dateIso)
ok(rec.totalMs > 0 && rec.splitsMs.length === 16, 'record totalMs ' + rec.totalMs)

// ---- 7. HIIT auto-advance ----
t = 1_800_000_100_000
const hiitCfg = E.buildHiitConfig({ hiitRounds: 3, hiitWorkSec: 40, hiitRestSec: 20, countdownOn: false })
eq(hiitCfg.stages.length, 5, 'HIIT 3 rounds/20s rest -> 5 intervals (no rest after last)')
const h = new E.TimerEngine(hiitCfg, clock)
ev = h.start()
eq(h.phase, E.PHASE.RUNNING, 'countdown OFF starts RUNNING immediately')
eq(ev[0].type, 'go', 'skip-countdown start emits go')
eq(h.snapshot().stageRemainingMs, 40000, 'first interval 40s')
advance(40000)
ev = h.update()
eq(ev[0].type, 'lap', 'auto lap at 40s')
eq(h.index, 1, 'index 1 = rest')
eq(h.stages[1].type, C.STAGE.REST, 'stage 1 is REST')
eq(h.splitsMs[0], 40000, 'work split 40000')
advance(20000)
h.update()
eq(h.index, 2, 'auto lap at rest end 60s')
eq(h.stages[2].type, C.STAGE.WORK, 'stage 2 WORK')
advance(40000)
h.update()
eq(h.index, 3, 'index 3 after second work')
advance(20000)
h.update()
eq(h.index, 4, 'index 4 after second rest')
advance(39999)
ev = h.update()
eq(ev.length, 0, 'no event at 39.999s of last work')
advance(1)
ev = h.update()
eq(ev[0].type, 'finish', 'finish event at end of last work')
eq(h.phase, E.PHASE.FINISH, 'HIIT FINISH')
eq(h.splitsMs.length, 5, '5 HIIT splits')
eq(h.splitsMs[4], 40000, 'last work split 40000')
eq(h.totalElapsedMs(), 160000, 'HIIT total 160000ms (40+20+40+20+40)')

// ---- 8. catch-up after a long gap ----
t = 1_800_000_200_000
const h2 = new E.TimerEngine(hiitCfg, clock)
h2.start()
advance(150000) // skips work(40) rest(20) work(40) rest(20) work... at 150s: 40+20+40+20=120 -> in 3rd work at 30s
let evs = h2.update()
eq(h2.index, 4, 'long gap catch-up lands on last work')
eq(evs.filter((e) => e.type === 'lap').length, 4, 'catch-up emitted 4 lap events')
advance(10000)
evs = h2.update()
ok(evs.some((e) => e.type === 'finish'), 'catch-up finishes at 160s')
eq(h2.totalElapsedMs(), 160000, 'total after catch-up')

// ---- 9. skipCountdown + nextStage skip in HIIT ----
t = 1_800_000_300_000
const h3 = new E.TimerEngine(E.buildHiitConfig({ hiitRounds: 2, hiitWorkSec: 30, hiitRestSec: 10, countdownOn: true }), clock)
h3.start()
advance(500)
h3.update()
advance(500)
evs = h3.skipCountdown()
eq(h3.phase, E.PHASE.RUNNING, 'skipCountdown jumps to RUNNING')
eq(evs[0].type, 'go', 'skipCountdown emits go')
advance(5000)
evs = h3.nextStage()
eq(h3.index, 1, 'nextStage skips interval')
eq(h3.splitsMs[0], 5000, 'skipped interval split = 5000ms')
advance(10000)
evs = h3.nextStage()
eq(h3.index, 2, 'second skip lands on last interval (index 2)')
eq(h3.stages.length, 3, '2-round HIIT has 3 intervals')
advance(1000)
evs = h3.nextStage()
eq(h3.phase, E.PHASE.FINISH, 'nextStage on last interval finishes')
eq(h3.splitsMs.length, 3, '3 splits recorded for 2-round HIIT')

// ---- 10. finishNow from PAUSED ----
t = 1_800_000_400_000
const r2 = new E.TimerEngine(E.buildRaceConfig({ startIndex: 0 }), clock)
r2.start()
advance(4000)
r2.update() // goes to RUNNING at 3420
advance(10000)
r2.togglePause()
advance(20000)
evs = r2.finishNow()
eq(r2.phase, E.PHASE.FINISH, 'finishNow -> FINISH')
eq(evs[0].type, 'finish', 'finishNow emits finish')
eq(r2.splitsMs.length, 1, 'partial stage recorded as one split')
eq(r2.buildRecord().totalMs, 10580, 'total excludes countdown (3420) and pause (20000)')

// ---- 11. settings normalisation ----
const n = E.normalizeSettings({ distanceM: 9999, hiitRounds: 99, hiitWorkSec: -3, hiitRestSec: 17, raceMode: 'X', startIndex: -4 })
eq(n.distanceM, 1200, 'distance clamped to 1200')
eq(n.hiitRounds, 30, 'rounds clamped to 30')
eq(n.hiitWorkSec, 5, 'work clamped to 5')
eq(n.hiitRestSec, 15, 'rest snapped to step 5 -> 15')
eq(n.raceMode, 'FULL', 'unknown raceMode falls back to FULL')
eq(n.startIndex, 0, 'negative startIndex clamped to 0')

console.log('\nengine tests: ' + passed + ' passed, ' + failed + ' failed')
console.log('syntax checks failed: ' + fail)
process.exit(failed || fail ? 1 : 0)
