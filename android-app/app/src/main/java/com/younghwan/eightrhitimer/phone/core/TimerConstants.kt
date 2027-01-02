package com.younghwan.eightrhitimer.phone.core

/** 16 generic race stages (no third-party marks). */
val RACE_STAGES: List<String> = listOf(
    "RUN 1", "SKI ERG", "RUN 2", "SLED PUSH",
    "RUN 3", "SLED PULL", "RUN 4", "BURPEE JUMP",
    "RUN 5", "ROW", "RUN 6", "FARMER CARRY",
    "RUN 7", "LUNGES", "RUN 8", "WALL BALLS"
)

/** 8 strength stations excluding runs. */
val STRENGTH_STATIONS: List<String> = listOf(
    "SKI ERG", "SLED PUSH", "SLED PULL", "BURPEE JUMP",
    "ROW", "FARMER CARRY", "LUNGES", "WALL BALLS"
)

object RaceLimits {
    const val FULL_STAGE_COUNT = 16
    const val DISTANCE_MIN = 500
    const val DISTANCE_MAX = 1200
    const val DISTANCE_STEP = 100
    const val DEFAULT_RUN_DISTANCE_M = 1000
    val RUN_DISTANCE_OPTIONS: List<Int> = listOf(500, 800, 1000, 1200)
}

object HiitLimits {
    const val ROUNDS_MIN = 1
    const val ROUNDS_MAX = 30
    const val WORK_MIN = 5
    const val WORK_MAX = 600
    const val WORK_STEP = 5
    const val REST_MIN = 0
    const val REST_MAX = 600
    const val REST_STEP = 5

    const val DEFAULT_ROUNDS = 8
    const val DEFAULT_WORK_SEC = 40
    const val DEFAULT_REST_SEC = 20
}

object CountdownDefaults {
    const val SECONDS = 3
    const val DURATION_MS = SECONDS * 1000L
    const val GO_FLASH_MS = 420L
}

const val MAX_HISTORY_RECORDS = 100
