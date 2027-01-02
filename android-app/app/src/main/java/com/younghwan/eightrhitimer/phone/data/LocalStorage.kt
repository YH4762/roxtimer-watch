package com.younghwan.eightrhitimer.phone.data

import android.content.Context
import com.younghwan.eightrhitimer.phone.core.AppSettings
import com.younghwan.eightrhitimer.phone.core.GuardMode
import com.younghwan.eightrhitimer.phone.core.HiitLimits
import com.younghwan.eightrhitimer.phone.core.HiitSettings
import com.younghwan.eightrhitimer.phone.core.MAX_HISTORY_RECORDS
import com.younghwan.eightrhitimer.phone.core.RaceLimits
import com.younghwan.eightrhitimer.phone.core.RaceMode
import com.younghwan.eightrhitimer.phone.core.RaceSettings
import com.younghwan.eightrhitimer.phone.core.WorkoutLap
import com.younghwan.eightrhitimer.phone.core.WorkoutRecord
import org.json.JSONArray
import org.json.JSONObject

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
            val mode = RaceMode.entries.firstOrNull { it.name == modeName } ?: RaceMode.FULL16
            val mask = prefs.getInt(KEY_ENABLED_MASK, RaceSettings.FULL_MASK)
            val guardName = prefs.getString(KEY_GUARD_MODE, GuardMode.SLIDE_ALL.name)
            val guard = GuardMode.entries.firstOrNull { it.name == guardName } ?: GuardMode.SLIDE_ALL
            RaceSettings(
                mode = mode,
                startStation = prefs.getInt(KEY_START, 1),
                runDistanceM = prefs.getInt(KEY_RUN_DISTANCE, RaceLimits.DEFAULT_RUN_DISTANCE_M),
                countdownEnabled = prefs.getBoolean(KEY_COUNTDOWN, true),
                vibrateEnabled = prefs.getBoolean(KEY_VIBRATE, true),
                enabledStations = RaceSettings.enabledListFromMask(mask),
                guardMode = guard
            ).normalized()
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
                .putInt(KEY_RUN_DISTANCE, normalized.runDistanceM)
                .putBoolean(KEY_COUNTDOWN, normalized.countdownEnabled)
                .putBoolean(KEY_VIBRATE, normalized.vibrateEnabled)
                .putString(KEY_GUARD_MODE, normalized.guardMode.name)
                .putInt(KEY_ENABLED_MASK, normalized.toEnabledMask())
                .apply()
        } catch (_: Throwable) {
            // Keep app running even if local storage fails.
        }
    }
}

object HiitPrefs {
    private const val PREFS_NAME = "hiit_settings"
    private const val KEY_ROUNDS = "rounds"
    private const val KEY_WORK = "work_sec"
    private const val KEY_REST = "rest_sec"
    private const val KEY_COUNTDOWN = "countdown_enabled"
    private const val KEY_VIBRATE = "vibrate_on"

    fun load(context: Context): HiitSettings {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            HiitSettings(
                rounds = prefs.getInt(KEY_ROUNDS, HiitLimits.DEFAULT_ROUNDS),
                workSec = prefs.getInt(KEY_WORK, HiitLimits.DEFAULT_WORK_SEC),
                restSec = prefs.getInt(KEY_REST, HiitLimits.DEFAULT_REST_SEC),
                countdownEnabled = prefs.getBoolean(KEY_COUNTDOWN, true),
                vibrateEnabled = prefs.getBoolean(KEY_VIBRATE, true)
            ).normalized()
        } catch (_: Throwable) {
            HiitSettings()
        }
    }

    fun save(context: Context, settings: HiitSettings) {
        try {
            val normalized = settings.normalized()
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_ROUNDS, normalized.rounds)
                .putInt(KEY_WORK, normalized.workSec)
                .putInt(KEY_REST, normalized.restSec)
                .putBoolean(KEY_COUNTDOWN, normalized.countdownEnabled)
                .putBoolean(KEY_VIBRATE, normalized.vibrateEnabled)
                .apply()
        } catch (_: Throwable) {
            // Ignore persistence errors safely.
        }
    }
}

object AppPrefs {
    private const val PREFS_NAME = "app_settings"
    private const val KEY_SOUND = "sound_enabled"
    private const val KEY_VIBRATE = "vibrate_enabled"

    fun load(context: Context): AppSettings {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            AppSettings(
                soundEnabled = prefs.getBoolean(KEY_SOUND, true),
                vibrateEnabled = prefs.getBoolean(KEY_VIBRATE, true)
            )
        } catch (_: Throwable) {
            AppSettings()
        }
    }

    fun save(context: Context, settings: AppSettings) {
        try {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_SOUND, settings.soundEnabled)
                .putBoolean(KEY_VIBRATE, settings.vibrateEnabled)
                .apply()
        } catch (_: Throwable) {
            // Ignore persistence errors safely.
        }
    }
}

object WorkoutRecordStore {
    private const val PREFS_NAME = "workout_history"
    private const val KEY_RECORDS = "records"

    fun load(context: Context): List<WorkoutRecord> {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            fromJson(prefs.getString(KEY_RECORDS, null))
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun add(context: Context, record: WorkoutRecord): List<WorkoutRecord> {
        val current = load(context)
        if (current.any { it.id == record.id }) return current
        val updated = (listOf(record) + current)
            .sortedByDescending { it.id }
            .take(MAX_HISTORY_RECORDS)
        save(context, updated)
        return updated
    }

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
            // Ignore persistence errors safely.
        }
    }

    internal fun toJson(list: List<WorkoutRecord>): String {
        val arr = JSONArray()
        for (r in list) {
            val obj = JSONObject()
            obj.put("id", r.id)
            obj.put("dateKey", r.dateKey)
            obj.put("timeLabel", r.timeLabel)
            obj.put("mode", r.mode)
            obj.put("totalMs", r.totalMs)
            obj.put("detail", r.detail)
            obj.put("completed", r.completed)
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

    internal fun fromJson(raw: String?): List<WorkoutRecord> {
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
                        laps = laps,
                        completed = obj.optBoolean("completed", true)
                    )
                )
            }
            out.sortedByDescending { it.id }
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
