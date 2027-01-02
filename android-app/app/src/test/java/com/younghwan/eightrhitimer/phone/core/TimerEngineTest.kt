package com.younghwan.eightrhitimer.phone.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.ZoneId
import javax.xml.parsers.DocumentBuilderFactory

class TimerEngineTest {

    @Test
    fun raceConstants_contain16StagesAnd8StrengthStations() {
        assertEquals(16, RACE_STAGES.size)
        assertEquals(8, STRENGTH_STATIONS.size)
        assertEquals("RUN 1", RACE_STAGES.first())
        assertEquals("WALL BALLS", RACE_STAGES.last())
        assertEquals("SKI ERG", STRENGTH_STATIONS.first())
        assertEquals("WALL BALLS", STRENGTH_STATIONS.last())
    }

    @Test
    fun raceSettings_fullAndStrengthModesProduceExpectedLabels() {
        val full = RaceSettings(mode = RaceMode.FULL16, runDistanceM = 800)
        assertEquals(16, full.activeStageItems.size)
        assertEquals("RUN 1 · 800m", full.activeStageItems[0].name)
        assertEquals("SKI ERG", full.activeStageItems[1].name)
        assertEquals("16-STAGE · 800m", full.homeRaceLabel())

        val strength = RaceSettings(mode = RaceMode.STRENGTH8, runDistanceM = 1200)
        assertEquals(8, strength.activeStageItems.size)
        assertTrue(strength.activeStageItems.none { it.isRun })
        assertEquals("SKI ERG", strength.activeStageItems.first().name)
        assertEquals("WALL BALLS", strength.activeStageItems.last().name)
    }

    @Test
    fun raceSettings_startStationFiltersAndPreservesNumbers() {
        val settings = RaceSettings(mode = RaceMode.FULL16, startStation = 5, runDistanceM = 1000)
        val items = settings.activeStageItems
        assertEquals(12, items.size)
        assertEquals(5, items.first().number)
        assertEquals("RUN 3 · 1000m", items.first().name)
        assertEquals(16, items.last().number)
        assertEquals("16-STAGE · FROM #5", settings.homeRaceLabel())
    }

    @Test
    fun raceSettings_toggleStationKeepsAtLeastOneEnabledInCurrentMode() {
        var settings = RaceSettings(mode = RaceMode.STRENGTH8)
        val strengthIndices = settings.modeIndices
        assertEquals(8, strengthIndices.size)

        // Disable first 7 strength stations
        for (i in 0 until strengthIndices.lastIndex) {
            settings = settings.toggleStation(strengthIndices[i])
        }
        assertEquals(1, settings.maxStation)

        // Attempting to disable the last remaining station is ignored
        val unchanged = settings.toggleStation(strengthIndices.last())
        assertEquals(1, unchanged.maxStation)
        assertTrue(unchanged.isStageEnabled(strengthIndices.last()))
    }

    @Test
    fun raceSettings_normalizedFixesInvalidDistanceStartAndMask() {
        val broken = RaceSettings(
            mode = RaceMode.STRENGTH8,
            startStation = 99,
            runDistanceM = 777,
            enabledStations = List(16) { false }
        ).normalized()

        assertEquals(RaceLimits.DEFAULT_RUN_DISTANCE_M, broken.runDistanceM)
        assertEquals(1, broken.maxStation)
        assertEquals(1, broken.startStation)
        assertTrue(broken.isStageEnabled(1))
    }

    @Test
    fun raceSettings_enabledMaskRoundTrip() {
        val original = RaceSettings().toggleStation(0).toggleStation(3).toggleStation(15)
        val mask = original.toEnabledMask()
        val restored = RaceSettings(enabledStations = RaceSettings.enabledListFromMask(mask)).normalized()
        assertEquals(original.enabledStations, restored.enabledStations)
    }

    @Test
    fun raceEngine_countdownTicksGoFlashAndStartsAtExactBoundary() {
        val engine = RaceTimerEngine(
            stages = RaceSettings(mode = RaceMode.STRENGTH8).activeStageItems,
            countdownEnabled = true,
            countdownMs = 3000L,
            goFlashMs = 420L
        )
        assertEquals(TimerPhase.IDLE, engine.phase)

        val startEvents = engine.start(1000L)
        assertEquals(listOf(TimerEvent.CountdownStarted), startEvents)
        assertEquals(TimerPhase.COUNTDOWN, engine.phase)

        assertEquals(listOf(TimerEvent.CountdownTick(3)), engine.update(1000L))
        assertEquals(listOf(TimerEvent.CountdownTick(2)), engine.update(2050L))
        assertEquals(listOf(TimerEvent.CountdownTick(1)), engine.update(3050L))

        val goEvents = engine.update(4000L)
        assertEquals(listOf(TimerEvent.Go), goEvents)
        assertTrue(engine.snapshot(4100L).showGo)
        assertEquals(TimerPhase.COUNTDOWN, engine.phase)

        // After GO flash (1000 + 3000 + 420 = 4420), running starts anchored at 4420
        engine.update(4520L)
        assertEquals(TimerPhase.RUNNING, engine.phase)
        assertEquals(100L, engine.elapsedMs(4520L))
        assertEquals(100L, engine.stageElapsedMs(4520L))
    }

    @Test
    fun raceEngine_skipCountdownStartsImmediately() {
        val engine = RaceTimerEngine(
            stages = listOf(RaceStage(1, "RUN 1 · 1000m"), RaceStage(2, "SKI ERG")),
            countdownEnabled = true
        )
        engine.start(5000L)
        assertEquals(TimerPhase.COUNTDOWN, engine.phase)

        val events = engine.skipCountdown(5600L)
        assertEquals(listOf(TimerEvent.Go), events)
        assertEquals(TimerPhase.RUNNING, engine.phase)
        assertEquals(0L, engine.elapsedMs(5600L))
        assertEquals(400L, engine.elapsedMs(6000L))
    }

    @Test
    fun raceEngine_stageTransitionsAndFinishRecordAccurateLaps() {
        val engine = RaceTimerEngine(
            stages = listOf(
                RaceStage(1, "RUN 1 · 1000m"),
                RaceStage(2, "SKI ERG"),
                RaceStage(3, "RUN 2 · 1000m")
            ),
            countdownEnabled = false
        )
        engine.start(0L)
        assertEquals(TimerPhase.RUNNING, engine.phase)

        val e1 = engine.nextStage(12_000L)
        assertEquals(listOf(TimerEvent.StageChanged(1, "SKI ERG")), e1)
        assertEquals(1, engine.stageIndex)

        val e2 = engine.nextStage(25_000L)
        assertEquals(listOf(TimerEvent.StageChanged(2, "RUN 2 · 1000m")), e2)
        assertTrue(engine.snapshot(26_000L).isLastStage)

        val e3 = engine.nextStage(40_000L)
        assertEquals(listOf(TimerEvent.Finished), e3)
        assertEquals(TimerPhase.FINISH, engine.phase)
        assertEquals(40_000L, engine.elapsedMs(999_000L))
        assertEquals(3, engine.laps.size)
        assertEquals(12_000L, engine.laps[0].lapMs)
        assertEquals(13_000L, engine.laps[1].lapMs)
        assertEquals(15_000L, engine.laps[2].lapMs)
        assertEquals(40_000L, engine.laps[2].totalMs)
    }

    @Test
    fun raceEngine_pauseAndResumeShiftAnchorsWithoutDrift() {
        val engine = RaceTimerEngine(
            stages = listOf(RaceStage(1, "RUN 1 · 1000m"), RaceStage(2, "SKI ERG")),
            countdownEnabled = false
        )
        engine.start(1000L)
        assertEquals(5000L, engine.elapsedMs(6000L))

        engine.pause(6000L)
        assertEquals(TimerPhase.PAUSED, engine.phase)
        // Frozen even after a long background/screen-off period
        assertEquals(5000L, engine.elapsedMs(106_000L))
        assertEquals(5000L, engine.stageElapsedMs(106_000L))

        engine.resume(106_000L)
        assertEquals(TimerPhase.RUNNING, engine.phase)
        assertEquals(7000L, engine.elapsedMs(108_000L))
        assertEquals(7000L, engine.stageElapsedMs(108_000L))

        engine.nextStage(110_000L)
        assertEquals(9000L, engine.laps[0].lapMs)
        assertEquals(9000L, engine.laps[0].totalMs)
        assertEquals(2000L, engine.stageElapsedMs(112_000L))
        assertEquals(11_000L, engine.elapsedMs(112_000L))
    }

    @Test
    fun raceEngine_finishNowFromPausedRecordsPartialLap() {
        val engine = RaceTimerEngine(
            stages = listOf(RaceStage(1, "RUN 1 · 1000m"), RaceStage(2, "SKI ERG")),
            countdownEnabled = false
        )
        engine.start(0L)
        engine.nextStage(10_000L)
        engine.pause(14_500L)

        val events = engine.finishNow(50_000L)
        assertEquals(listOf(TimerEvent.Finished), events)
        assertEquals(TimerPhase.FINISH, engine.phase)
        assertEquals(2, engine.laps.size)
        assertEquals(4_500L, engine.laps[1].lapMs)
        assertEquals(14_500L, engine.elapsedMs(99_000L))
        val summary = engine.toSummary("RACE 16", "2/2 · 1000m", finishedEpochMs = 1700000000000L)
        assertFalse(summary.completed)
        assertEquals("RACE STOPPED", summary.title)
        assertEquals(14_500L, summary.totalMs)
        val record = recordFromSummary(summary)
        assertFalse(record.completed)
    }

    @Test
    fun raceAndHiit_completedVsStoppedEarlyAreDistinct() {
        val raceComplete = RaceTimerEngine(
            stages = listOf(RaceStage(1, "RUN 1 · 1000m")),
            countdownEnabled = false
        )
        raceComplete.start(0L)
        raceComplete.nextStage(10_000L)
        val rcSummary = raceComplete.toSummary("RACE 16", "1/1 · 1000m", finishedEpochMs = 1000L)
        assertTrue(rcSummary.completed)
        assertEquals("RACE COMPLETE", rcSummary.title)
        assertTrue(recordFromSummary(rcSummary).completed)

        val hiitComplete = HiitTimerEngine(
            HiitSettings(rounds = 1, workSec = 10, restSec = 0, countdownEnabled = false)
        )
        hiitComplete.start(0L)
        hiitComplete.update(10_000L)
        val hcSummary = hiitComplete.toSummary(finishedEpochMs = 2000L)
        assertTrue(hcSummary.completed)
        assertEquals("HIIT COMPLETE", hcSummary.title)

        val hiitStopped = HiitTimerEngine(
            HiitSettings(rounds = 1, workSec = 10, restSec = 0, countdownEnabled = false)
        )
        hiitStopped.start(0L)
        hiitStopped.finishNow(4_000L)
        val hsSummary = hiitStopped.toSummary(finishedEpochMs = 3000L)
        assertFalse(hsSummary.completed)
        assertEquals("HIIT STOPPED", hsSummary.title)
        assertFalse(recordFromSummary(hsSummary).completed)
    }

    @Test
    fun stringResources_enAndKoHaveMatchingKeysAndValidAppNameLength() {
        fun parseStrings(file: File): Map<String, String> {
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
            val nodes = doc.getElementsByTagName("string")
            return buildMap {
                for (i in 0 until nodes.length) {
                    val el = nodes.item(i)
                    val name = el.attributes.getNamedItem("name").nodeValue
                    put(name, el.textContent)
                }
            }
        }

        val enFile = File("src/main/res/values/strings.xml")
        val koFile = File("src/main/res/values-ko/strings.xml")
        assertTrue(enFile.isFile)
        assertTrue(koFile.isFile)

        val en = parseStrings(enFile)
        val ko = parseStrings(koFile)
        assertEquals(en.keys, ko.keys)

        val enAppName = en.getValue("app_name")
        assertEquals("8R Hi Timer", enAppName)
        assertTrue(enAppName.length <= 30)
        assertEquals("8R하이타이머", ko.getValue("app_name"))
        assertTrue(en.getValue("app_subtitle").length <= 30)
    }

    @Test
    fun hiitSettings_normalizesBoundsAndExcludesFinalRest() {
        val normalized = HiitSettings(rounds = 50, workSec = 43, restSec = -5).normalized()
        assertEquals(HiitLimits.ROUNDS_MAX, normalized.rounds)
        assertEquals(45, normalized.workSec)
        assertEquals(0, normalized.restSec)

        val defaultSettings = HiitSettings() // 8 x 40s / 20s
        assertEquals((8 * 40 + 7 * 20) * 1000L, defaultSettings.estimatedTotalMs)
        assertEquals("8R · 40s/20s", defaultSettings.recordDetail())
    }

    @Test
    fun hiitEngine_omitsFinalRestAndRestWhenZero() {
        val withRest = HiitTimerEngine(HiitSettings(rounds = 3, workSec = 20, restSec = 10, countdownEnabled = false))
        assertEquals(5, withRest.phases.size)
        assertEquals(PhaseKind.WORK, withRest.phases.last().kind)
        assertEquals(3, withRest.phases.last().round)

        val noRest = HiitTimerEngine(HiitSettings(rounds = 4, workSec = 15, restSec = 0, countdownEnabled = false))
        assertEquals(4, noRest.phases.size)
        assertTrue(noRest.phases.all { it.kind == PhaseKind.WORK })
    }

    @Test
    fun hiitEngine_catchesUpMultiplePhasesOnDelayedTick() {
        val engine = HiitTimerEngine(
            HiitSettings(rounds = 2, workSec = 10, restSec = 5, countdownEnabled = false)
        )
        engine.start(0L)

        // Jump straight from t=0 to t=18s: passes WORK 1 (10s) and REST 1 (5s), now 3s into WORK 2
        val events = engine.update(18_000L)
        assertEquals(
            listOf(
                TimerEvent.PhaseChanged(1, PhaseKind.REST, 1),
                TimerEvent.PhaseChanged(2, PhaseKind.WORK, 2)
            ),
            events
        )
        val snap = engine.snapshot(18_000L)
        assertEquals(PhaseKind.WORK, snap.currentPhase.kind)
        assertEquals(2, snap.currentPhase.round)
        assertEquals(3_000L, snap.phaseElapsedMs)
        assertEquals(7_000L, snap.phaseRemainingMs)
        assertEquals(18_000L, snap.totalElapsedMs)

        // Jump past end (t=30s)
        val finishEvents = engine.update(30_000L)
        assertEquals(listOf(TimerEvent.Finished), finishEvents)
        assertEquals(TimerPhase.FINISH, engine.phase)
        assertEquals(25_000L, engine.elapsedMs(99_000L))
    }

    @Test
    fun hiitEngine_pauseResumeAndCountdownSkipWorkAccurately() {
        val engine = HiitTimerEngine(
            HiitSettings(rounds = 2, workSec = 20, restSec = 10, countdownEnabled = true)
        )
        engine.start(1000L)
        assertEquals(TimerPhase.COUNTDOWN, engine.phase)
        engine.skipCountdown(2000L)
        assertEquals(TimerPhase.RUNNING, engine.phase)

        engine.pause(12_000L)
        assertEquals(10_000L, engine.phaseElapsedMs(60_000L))
        assertEquals(10_000L, engine.snapshot(60_000L).phaseRemainingMs)

        engine.resume(62_000L)
        assertEquals(15_000L, engine.phaseElapsedMs(67_000L))
        assertEquals(5_000L, engine.snapshot(67_000L).phaseRemainingMs)
        assertFalse(engine.phase == TimerPhase.FINISH)
    }

    @Test
    fun formattersAndRecordMapping_workAsExpected() {
        assertEquals("00:00", formatElapsed(999L))
        assertEquals("00:01", formatElapsed(1000L))
        assertEquals("00:01", formatCountdown(1L))
        assertEquals("00:01", formatCountdown(1000L))
        assertEquals("00:02", formatCountdown(1001L))
        assertEquals("1:01:05", formatElapsed(3665_000L))

        val summary = SummaryData(
            kind = SummaryKind.RACE,
            totalMs = 123_000L,
            title = "RACE COMPLETE",
            subtitle = "16 / 16 STAGES",
            laps = listOf(Lap(1, "RUN 1 · 1000m", 123_000L, 123_000L)),
            modeLabel = "RACE 16",
            detail = "16/16 · 1000m",
            id = 1767225600000L // 2026-01-01T00:00:00Z
        )
        val record = recordFromSummary(summary, ZoneId.of("UTC"))
        assertEquals("2026-01-01", record.dateKey)
        assertEquals("00:00", record.timeLabel)
        assertEquals("RACE 16", record.mode)
        assertEquals(1, record.laps.size)
        assertEquals("RUN 1 · 1000m", record.laps[0].name)
    }
}
