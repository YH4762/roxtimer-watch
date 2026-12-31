package com.younghwan.eightrhitimer.presentation

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 16개 일반명 스테이션 (상표 문자열 없음) */
val RACE_STAGES: List<String> = listOf(
    "RUN 1", "SKI ERG", "RUN 2", "SLED PUSH",
    "RUN 3", "SLED PULL", "RUN 4", "BURPEE JUMP",
    "RUN 5", "ROW", "RUN 6", "FARMER CARRY",
    "RUN 7", "LUNGES", "RUN 8", "WALL BALLS"
)

/** 런(RUN)을 제외한 8개 근력 스테이션 */
val STRENGTH_STATIONS: List<String> = listOf(
    "SKI ERG", "SLED PUSH", "SLED PULL", "BURPEE JUMP",
    "ROW", "FARMER CARRY", "LUNGES", "WALL BALLS"
)

/** RACE 모드: 전체 16단계 / 근력 8단계 */
enum class RaceMode(val label: String, val shortLabel: String, val stations: List<String>) {
    FULL16("RACE 16", "16-STAGE", RACE_STAGES),
    STRENGTH8("RACE 8", "8-STATION", STRENGTH_STATIONS)
}

/** 레이스 중 버튼 조작 보호 방식 */
enum class GuardMode(val label: String, val hint: String) {
    SLIDE_ALL("전부 밀기", "오른쪽으로 밀어서 실행"),
    DOUBLE_TAP("두번 탭", "두 번 탭해야 실행 (x2)"),
    SINGLE_TAP("한번 탭", "한 번 탭하면 바로 실행")
}

/** 레이스 화면에 표시할 스테이션 (number = 활성 스테이션 기준 1부터, name = 거리 반영 라벨) */
data class RaceStage(val number: Int, val name: String)

/** RACE 설정 (SharedPreferences "race_settings"에 즉시 저장) */
data class RaceSettings(
    val mode: RaceMode = RaceMode.FULL16,
    val startStation: Int = 1,
    val runDistanceM: Int = DEFAULT_RUN_DISTANCE_M,
    val countdownEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true,
    /** 전체 16스테이션 각각의 ON/OFF (인덱스 0..15 = RACE_STAGES 순서) */
    val enabledStations: List<Boolean> = List(FULL_STAGE_COUNT) { true },
    val guardMode: GuardMode = GuardMode.SLIDE_ALL
) {
    companion object {
        const val FULL_STAGE_COUNT = 16
        const val DEFAULT_RUN_DISTANCE_M = 1000
        val RUN_DISTANCE_OPTIONS: List<Int> = listOf(500, 800, 1000, 1200)
    }

    /** 현재 모드가 사용하는 전체 스테이션 인덱스(0-based, 16단계 기준) — 근력 8단계는 RUN 제외 */
    val modeIndices: List<Int>
        get() = when (mode) {
            RaceMode.FULL16 -> (0 until FULL_STAGE_COUNT).toList()
            RaceMode.STRENGTH8 -> (0 until FULL_STAGE_COUNT).filter { it % 2 == 1 }
        }

    fun isStageEnabled(index: Int): Boolean = enabledStations.getOrElse(index) { true }

    /** 모드 + ON 토글을 통과한 스테이션 인덱스 (시작 스테이션 포함 전체) */
    val enabledModeIndices: List<Int>
        get() = modeIndices.filter { isStageEnabled(it) }

    /** 활성 스테이션 수 (시작 스테이션 포함) */
    val maxStation: Int get() = enabledModeIndices.size

    private fun stageLabel(index: Int): String {
        val raw = RACE_STAGES.getOrElse(index) { "" }
        return if (raw.startsWith("RUN")) "$raw · ${runDistanceM}m" else raw
    }

    val startStationName: String
        get() {
            val s = startStation.coerceIn(1, maxStation.coerceAtLeast(1))
            val idx = enabledModeIndices.getOrNull(s - 1) ?: return ""
            return stageLabel(idx)
        }

    /** 이번 레이스에서 진행할 스테이션 (startStation번부터 마지막까지) */
    val activeStageItems: List<RaceStage>
        get() {
            val s = startStation.coerceIn(1, maxStation.coerceAtLeast(1))
            return enabledModeIndices.drop(s - 1).mapIndexed { i, idx ->
                RaceStage(number = s + i, name = stageLabel(idx))
            }
        }

    /** 스테이션 ON/OFF 토글 — 현재 모드에서 마지막으로 남은 1개는 끌 수 없도록 보호 */
    fun toggleStation(index: Int): RaceSettings {
        if (index !in 0 until FULL_STAGE_COUNT) return this
        val cur = normalized()
        val list = cur.enabledStations.toMutableList()
        if (list[index]) {
            val enabledCount = cur.modeIndices.count { list[it] }
            if (enabledCount <= 1) return cur
            list[index] = false
        } else {
            list[index] = true
        }
        return cur.copy(enabledStations = list).normalized()
    }

    fun normalized(): RaceSettings {
        val fixed = List(FULL_STAGE_COUNT) { i -> enabledStations.getOrElse(i) { true } }
        val modeIdx = when (mode) {
            RaceMode.FULL16 -> (0 until FULL_STAGE_COUNT).toList()
            RaceMode.STRENGTH8 -> (0 until FULL_STAGE_COUNT).filter { it % 2 == 1 }
        }
        val safeEnabled = if (modeIdx.none { fixed[it] }) {
            // 모드에 해당하는 스테이션이 하나도 없으면 첫 스테이션 1개만 켠다
            fixed.toMutableList().also { m -> m[modeIdx.first()] = true }
        } else {
            fixed
        }
        val max = modeIdx.count { safeEnabled[it] }.coerceAtLeast(1)
        val safeStart = startStation.coerceIn(1, max)
        val safeDistance = if (runDistanceM in RUN_DISTANCE_OPTIONS) runDistanceM else DEFAULT_RUN_DISTANCE_M
        return copy(
            startStation = safeStart,
            runDistanceM = safeDistance,
            enabledStations = safeEnabled
        )
    }

    /** 홈 RACE 버튼 부제: 활성 스테이션 수 + 거리/시작 반영 (예: "16-STAGE · 1000m", "12-STAGE · 1000m") */
    fun homeRaceLabel(): String {
        val s = normalized()
        return if (s.startStation > 1) {
            "${s.maxStation}-STAGE · FROM #${s.startStation}"
        } else {
            "${s.maxStation}-STAGE · ${s.runDistanceM}m"
        }
    }
}

object RacePrefs {
    private const val PREFS_NAME = "race_settings"
    private const val KEY_MODE = "mode"
    private const val KEY_START = "start_station"
    private const val KEY_VIBRATE = "vibrate_on"
    private const val KEY_RUN_DISTANCE = "run_distance_m"
    private const val KEY_COUNTDOWN = "countdown_enabled"
    private const val KEY_GUARD_MODE = "guard_mode"
    private const val KEY_ENABLED_MASK = "enabled_mask"

    fun load(context: Context): RaceSettings {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val modeName = prefs.getString(KEY_MODE, RaceMode.FULL16.name)
            val mode = RaceMode.values().firstOrNull { it.name == modeName } ?: RaceMode.FULL16
            val mask = prefs.getInt(KEY_ENABLED_MASK, 0xFFFF)
            val enabled = List(RaceSettings.FULL_STAGE_COUNT) { i -> ((mask shr i) and 1) == 1 }
            val guardName = prefs.getString(KEY_GUARD_MODE, GuardMode.SLIDE_ALL.name)
            val guard = GuardMode.values().firstOrNull { it.name == guardName } ?: GuardMode.SLIDE_ALL
            RaceSettings(
                mode = mode,
                startStation = prefs.getInt(KEY_START, 1),
                runDistanceM = prefs.getInt(KEY_RUN_DISTANCE, RaceSettings.DEFAULT_RUN_DISTANCE_M),
                countdownEnabled = prefs.getBoolean(KEY_COUNTDOWN, true),
                vibrateEnabled = prefs.getBoolean(KEY_VIBRATE, true),
                enabledStations = enabled,
                guardMode = guard
            ).normalized()
        } catch (_: Throwable) {
            RaceSettings()
        }
    }

    fun save(context: Context, settings: RaceSettings) {
        try {
            val normalized = settings.normalized()
            var mask = 0
            normalized.enabledStations.forEachIndexed { i, on -> if (on) mask = mask or (1 shl i) }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_MODE, normalized.mode.name)
                .putInt(KEY_START, normalized.startStation)
                .putInt(KEY_RUN_DISTANCE, normalized.runDistanceM)
                .putBoolean(KEY_COUNTDOWN, normalized.countdownEnabled)
                .putBoolean(KEY_VIBRATE, normalized.vibrateEnabled)
                .putString(KEY_GUARD_MODE, normalized.guardMode.name)
                .putInt(KEY_ENABLED_MASK, mask)
                .apply()
        } catch (_: Throwable) {
            // 저장 실패해도 앱 동작에는 영향 없음
        }
    }
}

data class Lap(
    val stage: Int,
    val name: String,
    val lapMs: Long,
    val totalMs: Long
)

enum class SummaryKind { RACE, HIIT }

data class SummaryData(
    val kind: SummaryKind,
    val totalMs: Long,
    val title: String,
    val subtitle: String,
    val laps: List<Lap> = emptyList(),
    val modeLabel: String = if (kind == SummaryKind.RACE) "RACE 16" else "HIIT",
    val detail: String = "",
    /** 완주 시각 타임스탬프 — 기록 id이자 중복 저장 방지 키 */
    val id: Long = System.currentTimeMillis()
)

/**
 * RACE 타이머: SystemClock.elapsedRealtime() 기반 절대시각 타이머.
 * 일시정지 시 누적 시간을 저장하므로 화면이 꺼졌다 켜지거나 백그라운드에 다녀와도 시간이 정확합니다.
 * stages: 이번 레이스에서 진행할 스테이션 목록(시작 스테이션부터 끝까지, 번호·라벨 포함).
 */
class RaceTimerState(
    val stages: List<RaceStage>
) {
    var stageIndex by mutableIntStateOf(0)
    var paused by mutableStateOf(false)
    var accumulatedMs by mutableLongStateOf(0L)
    var startElapsed by mutableLongStateOf(SystemClock.elapsedRealtime())
    var lastLapTotalMs by mutableLongStateOf(0L)
    val laps = mutableStateListOf<Lap>()

    fun elapsed(now: Long): Long =
        if (paused) accumulatedMs else (accumulatedMs + (now - startElapsed)).coerceAtLeast(0L)

    fun pause(now: Long) {
        if (!paused) {
            accumulatedMs = elapsed(now)
            paused = true
        }
    }

    fun resume(now: Long) {
        if (paused) {
            startElapsed = now - accumulatedMs
            paused = false
        }
    }

    /** 현재 스테이션 랩을 기록하고 다음 스테이션으로 이동. 마지막 스테이션이었으면 true. */
    fun recordLap(now: Long): Boolean {
        val total = elapsed(now)
        val lapMs = (total - lastLapTotalMs).coerceAtLeast(0L)
        val stage = stages[stageIndex]
        laps.add(
            Lap(
                stage = stage.number,
                name = stage.name,
                lapMs = lapMs,
                totalMs = total
            )
        )
        lastLapTotalMs = total
        return if (stageIndex < stages.lastIndex) {
            stageIndex += 1
            false
        } else {
            true
        }
    }
}

data class HiitSettings(
    val rounds: Int = 8,
    val workSec: Int = 40,
    val restSec: Int = 20
) {
    fun shortLabel(): String = "${rounds}×${workSec}s/${restSec}s"

    /** 기록 상세용 요약 예: "8R · 40s/20s" */
    fun recordDetail(): String = "${rounds}R · ${workSec}s/${restSec}s"

    /** 마지막 라운드 뒤에는 휴식 없이 끝나므로 예상 총 시간에서도 마지막 휴식을 제외한다. */
    val estimatedTotalMs: Long
        get() = rounds * workSec * 1000L + (rounds - 1).coerceAtLeast(0) * restSec * 1000L
}

object HiitPrefs {
    private const val PREFS_NAME = "hiit_settings"
    private const val KEY_ROUNDS = "rounds"
    private const val KEY_WORK = "work_sec"
    private const val KEY_REST = "rest_sec"

    const val MIN_ROUNDS = 1
    const val MAX_ROUNDS = 30
    const val MIN_WORK = 5
    const val MAX_WORK = 300
    const val MIN_REST = 0
    const val MAX_REST = 180

    const val DEFAULT_ROUNDS = 8
    const val DEFAULT_WORK = 40
    const val DEFAULT_REST = 20

    fun load(context: Context): HiitSettings {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            HiitSettings(
                rounds = prefs.getInt(KEY_ROUNDS, DEFAULT_ROUNDS).coerceIn(MIN_ROUNDS, MAX_ROUNDS),
                workSec = prefs.getInt(KEY_WORK, DEFAULT_WORK).coerceIn(MIN_WORK, MAX_WORK),
                restSec = prefs.getInt(KEY_REST, DEFAULT_REST).coerceIn(MIN_REST, MAX_REST)
            )
        } catch (_: Throwable) {
            HiitSettings()
        }
    }

    fun save(context: Context, settings: HiitSettings) {
        try {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_ROUNDS, settings.rounds)
                .putInt(KEY_WORK, settings.workSec)
                .putInt(KEY_REST, settings.restSec)
                .apply()
        } catch (_: Throwable) {
            // 저장 실패해도 앱 동작에는 영향 없음
        }
    }
}

enum class PhaseKind { WORK, REST }

data class HiitPhase(
    val kind: PhaseKind,
    val round: Int,
    val durationMs: Long
)

/**
 * HIIT 타이머: SystemClock.elapsedRealtime() 기반 절대시각 카운트다운.
 * 틱이 늦어지거나 화면이 꺼졌다 켜져도 경과 시간으로 현재 라운드/페이즈/남은 초를 다시 계산합니다.
 */
class HiitRunState(settings: HiitSettings) {

    val phases: List<HiitPhase> = buildList {
        for (round in 1..settings.rounds) {
            add(HiitPhase(PhaseKind.WORK, round, settings.workSec * 1000L))
            if (round < settings.rounds && settings.restSec > 0) {
                add(HiitPhase(PhaseKind.REST, round, settings.restSec * 1000L))
            }
        }
    }

    var phaseIndex by mutableIntStateOf(0)
    var paused by mutableStateOf(false)
    var phaseStartElapsed by mutableLongStateOf(SystemClock.elapsedRealtime())
    var pausedHeldMs by mutableLongStateOf(0L)
    var completedMs by mutableLongStateOf(0L)

    val finished: Boolean get() = phaseIndex >= phases.size

    val current: HiitPhase get() = phases[phaseIndex.coerceIn(0, phases.lastIndex)]

    fun phaseElapsed(now: Long): Long =
        if (paused) pausedHeldMs else (now - phaseStartElapsed).coerceAtLeast(0L)

    fun pause(now: Long) {
        if (!paused && !finished) {
            pausedHeldMs = (now - phaseStartElapsed).coerceAtLeast(0L).coerceAtMost(current.durationMs)
            paused = true
        }
    }

    fun resume(now: Long) {
        if (paused) {
            phaseStartElapsed = now - pausedHeldMs
            paused = false
        }
    }

    /** 경과 시간만큼 페이즈를 넘기고, 넘긴 페이즈 수를 반환한다. */
    fun advanceIfNeeded(now: Long): Int {
        if (paused) return 0
        var transitions = 0
        while (phaseIndex < phases.size) {
            val phase = phases[phaseIndex]
            if (now - phaseStartElapsed < phase.durationMs) break
            completedMs += phase.durationMs
            phaseStartElapsed += phase.durationMs
            phaseIndex += 1
            transitions += 1
        }
        return transitions
    }
}

// ---------------------------------------------------------------------------
// 운동 기록 (HISTORY) — SharedPreferences("workout_history") + org.json
// ---------------------------------------------------------------------------

data class WorkoutLap(
    val name: String,
    val lapMs: Long
)

data class WorkoutRecord(
    val id: Long,
    val dateKey: String,
    val timeLabel: String,
    val mode: String,
    val totalMs: Long,
    val detail: String,
    val laps: List<WorkoutLap> = emptyList()
)

object WorkoutRecordStore {
    private const val PREFS_NAME = "workout_history"
    private const val KEY_RECORDS = "records"

    const val MAX_RECORDS = 100

    private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
    private val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    /** 완주 SUMMARY 데이터를 기록 항목으로 변환 */
    fun recordFromSummary(data: SummaryData): WorkoutRecord {
        val id = data.id
        val zdt = Instant.ofEpochMilli(id).atZone(ZoneId.systemDefault())
        return WorkoutRecord(
            id = id,
            dateKey = zdt.format(DATE_FMT),
            timeLabel = zdt.format(TIME_FMT),
            mode = data.modeLabel,
            totalMs = data.totalMs,
            detail = data.detail,
            laps = data.laps.map { WorkoutLap(name = it.name, lapMs = it.lapMs) }
        )
    }

    /** 최신순 정렬된 기록 목록 */
    fun load(context: Context): List<WorkoutRecord> {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            fromJson(prefs.getString(KEY_RECORDS, null))
        } catch (_: Throwable) {
            emptyList()
        }
    }

    /** 기록 추가(같은 id가 이미 있으면 건너뜀). 최신순 최대 100건 유지. 갱신된 목록 반환. */
    fun add(context: Context, record: WorkoutRecord): List<WorkoutRecord> {
        val current = load(context)
        if (current.any { it.id == record.id }) return current
        val updated = (listOf(record) + current)
            .sortedByDescending { it.id }
            .take(MAX_RECORDS)
        save(context, updated)
        return updated
    }

    /** 개별 삭제. 갱신된 목록 반환. */
    fun delete(context: Context, id: Long): List<WorkoutRecord> {
        val updated = load(context).filterNot { it.id == id }
        save(context, updated)
        return updated
    }

    private fun save(context: Context, list: List<WorkoutRecord>) {
        try {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_RECORDS, toJson(list))
                .apply()
        } catch (_: Throwable) {
            // 저장 실패해도 앱 동작에는 영향 없음
        }
    }

    private fun toJson(list: List<WorkoutRecord>): String {
        val arr = JSONArray()
        for (r in list) {
            val obj = JSONObject()
            obj.put("id", r.id)
            obj.put("dateKey", r.dateKey)
            obj.put("timeLabel", r.timeLabel)
            obj.put("mode", r.mode)
            obj.put("totalMs", r.totalMs)
            obj.put("detail", r.detail)
            val lapsArr = JSONArray()
            for (l in r.laps) {
                val lObj = JSONObject()
                lObj.put("name", l.name)
                lObj.put("lapMs", l.lapMs)
                lapsArr.put(lObj)
            }
            obj.put("laps", lapsArr)
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun fromJson(raw: String?): List<WorkoutRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = ArrayList<WorkoutRecord>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val lapsArr = obj.optJSONArray("laps")
                val laps = ArrayList<WorkoutLap>()
                if (lapsArr != null) {
                    for (j in 0 until lapsArr.length()) {
                        val lObj = lapsArr.optJSONObject(j) ?: continue
                        laps.add(
                            WorkoutLap(
                                name = lObj.optString("name", ""),
                                lapMs = lObj.optLong("lapMs", 0L)
                            )
                        )
                    }
                }
                out.add(
                    WorkoutRecord(
                        id = obj.optLong("id", 0L),
                        dateKey = obj.optString("dateKey", ""),
                        timeLabel = obj.optString("timeLabel", ""),
                        mode = obj.optString("mode", ""),
                        totalMs = obj.optLong("totalMs", 0L),
                        detail = obj.optString("detail", ""),
                        laps = laps
                    )
                )
            }
            out.sortedByDescending { it.id }
        } catch (_: Throwable) {
            emptyList()
        }
    }
}

fun formatSeconds(totalSec: Long): String {
    val safe = totalSec.coerceAtLeast(0L)
    val hours = safe / 3600L
    val minutes = (safe % 3600L) / 60L
    val seconds = safe % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

/** 경과 시간 표시용 (내림) */
fun formatElapsed(ms: Long): String = formatSeconds(ms.coerceAtLeast(0L) / 1000L)

/** 카운트다운 표시용 (올림) */
fun formatCountdown(remainingMs: Long): String {
    val sec = (remainingMs.coerceAtLeast(0L) + 999L) / 1000L
    return formatSeconds(sec)
}
