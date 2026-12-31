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

/** RACE 설정 (SharedPreferences "race_settings"에 즉시 저장) */
data class RaceSettings(
    val mode: RaceMode = RaceMode.FULL16,
    val startStation: Int = 1,
    val vibrateOn: Boolean = true
) {
    val maxStation: Int get() = mode.stations.size

    fun normalized(): RaceSettings = copy(startStation = startStation.coerceIn(1, maxStation))

    val startStationName: String
        get() = mode.stations[startStation.coerceIn(1, maxStation) - 1]

    /** 이번 레이스에서 진행할 스테이션 (startStation번부터 마지막까지) */
    val activeStages: List<String>
        get() {
            val s = startStation.coerceIn(1, maxStation)
            return mode.stations.subList(s - 1, maxStation).toList()
        }

    /** 홈 RACE 버튼 라벨: "16-STAGE" / "8-STATION", 2번 이상 시작이면 " · FROM #n" */
    fun homeRaceLabel(): String {
        val s = startStation.coerceIn(1, maxStation)
        return if (s > 1) "${mode.shortLabel} · FROM #$s" else mode.shortLabel
    }
}

object RacePrefs {
    private const val PREFS_NAME = "race_settings"
    private const val KEY_MODE = "mode"
    private const val KEY_START = "start_station"
    private const val KEY_VIBRATE = "vibrate_on"

    fun load(context: Context): RaceSettings {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val modeName = prefs.getString(KEY_MODE, RaceMode.FULL16.name)
            val mode = RaceMode.values().firstOrNull { it.name == modeName } ?: RaceMode.FULL16
            val start = prefs.getInt(KEY_START, 1).coerceIn(1, mode.stations.size)
            RaceSettings(
                mode = mode,
                startStation = start,
                vibrateOn = prefs.getBoolean(KEY_VIBRATE, true)
            )
        } catch (_: Throwable) {
            RaceSettings()
        }
    }

    fun save(context: Context, settings: RaceSettings) {
        try {
            val normalized = settings.normalized()
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_MODE, normalized.mode.name)
                .putInt(KEY_START, normalized.startStation)
                .putBoolean(KEY_VIBRATE, normalized.vibrateOn)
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
 * stages: 이번 레이스에서 진행할 스테이션 목록(시작 스테이션부터 끝까지),
 * startStation: 시작 스테이션 번호(1부터) — 랩의 stage 번호 표시에 사용.
 */
class RaceTimerState(
    val stages: List<String>,
    val startStation: Int = 1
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
        laps.add(
            Lap(
                stage = startStation + stageIndex,
                name = stages[stageIndex],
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
