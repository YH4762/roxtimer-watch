package com.younghwan.eightrhitimer.presentation

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.ExperimentalWearFoundationApi
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Text
import kotlinx.coroutines.delay

object HiColors {
    val Orange = Color(0xFFFF6B00)
    val OnOrange = Color(0xFF0A0A0A)
    val OnOrangeSoft = Color(0xCC0A0A0A)
    val Black = Color(0xFF000000)
    val Dark = Color(0xFF0A0A0A)
    val Surface = Color(0xFF161616)
    val ButtonDark = Color(0xFF1F1F1F)
    val ButtonBorder = Color(0xFF3A3A3A)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF9CA3AF)
    val WorkBg = Color(0xFF062B16)
    val WorkAccent = Color(0xFF22C55E)
    val RestBg = Color(0xFF3B0D0D)
    val RestAccent = Color(0xFFEF4444)
}

/** 모든 버튼에 공통으로 쓰는 큰 터치 영역(48dp 이상) 버튼 */
@Composable
private fun WatchButton(
    modifier: Modifier = Modifier,
    background: Color,
    borderColor: Color? = null,
    shape: Shape = RoundedCornerShape(percent = 50),
    onClick: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    var base = modifier.clip(shape).background(background)
    if (borderColor != null) {
        base = base.border(1.dp, borderColor, shape)
    }
    Column(
        modifier = base
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        content = content
    )
}

private fun timerStyle(
    color: Color,
    fontSize: Int,
    fontWeight: FontWeight = FontWeight.Bold,
    letterSpacing: Int = 0,
    textAlign: TextAlign = TextAlign.Unspecified
): TextStyle = TextStyle(
    color = color,
    fontSize = fontSize.sp,
    fontWeight = fontWeight,
    fontFeatureSettings = "tnum",
    letterSpacing = letterSpacing.sp,
    textAlign = textAlign
)

// ---------------------------------------------------------------------------
// HOME
// ---------------------------------------------------------------------------

@Composable
fun HomeScreen(
    soundOn: Boolean,
    hiitSummary: String,
    onToggleSound: () -> Unit,
    onStartRace: () -> Unit,
    onStartHiit: () -> Unit,
    onOpenSetup: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize().background(HiColors.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.width(128.dp).height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "8R Hi Timer",
                    style = timerStyle(color = HiColors.Orange, fontSize = 11, letterSpacing = 0),
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (soundOn) Color(0xFF2A1600) else HiColors.Surface)
                        .border(1.dp, if (soundOn) HiColors.Orange else HiColors.ButtonBorder, CircleShape)
                        .clickable(onClick = onToggleSound)
                        .semantics {
                            contentDescription = if (soundOn) "소리 켜짐, 끄기" else "소리 꺼짐, 켜기"
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (soundOn) "ON" else "OFF",
                        style = TextStyle(
                            color = if (soundOn) HiColors.Orange else HiColors.TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }

            WatchButton(
                modifier = Modifier.size(width = 140.dp, height = 58.dp),
                background = HiColors.Orange,
                onClick = onStartRace
            ) {
                Text("RACE", style = timerStyle(color = HiColors.OnOrange, fontSize = 24, letterSpacing = 1), maxLines = 1)
                Text("16-STAGE", style = timerStyle(color = HiColors.OnOrangeSoft, fontSize = 9, letterSpacing = 1), maxLines = 1)
            }

            WatchButton(
                modifier = Modifier.size(width = 140.dp, height = 48.dp),
                background = HiColors.WorkBg,
                borderColor = HiColors.WorkAccent.copy(alpha = 0.5f),
                onClick = onStartHiit
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "HIIT",
                        style = TextStyle(color = HiColors.WorkAccent, fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                        maxLines = 1
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        hiitSummary,
                        style = TextStyle(color = Color(0xFF7FC79A), fontSize = 9.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                        maxLines = 1
                    )
                }
            }

            WatchButton(
                modifier = Modifier.size(width = 112.dp, height = 48.dp),
                background = HiColors.Surface,
                borderColor = Color(0xFF333333),
                onClick = onOpenSetup
            ) {
                Text("HIIT 설정", style = TextStyle(color = HiColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium), maxLines = 1)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// RACE (16 스테이션)
// ---------------------------------------------------------------------------

@Composable
fun RaceScreen(
    feedback: WatchFeedback,
    onExit: () -> Unit,
    onFinish: (SummaryData) -> Unit
) {
    BackHandler { onExit() }

    val timer = remember { RaceTimerState() }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = SystemClock.elapsedRealtime()
            delay(100L)
        }
    }

    val elapsed = timer.elapsed(now)
    val stageNumber = timer.stageIndex + 1
    val stageName = RACE_STAGES[timer.stageIndex]
    val nextHint = if (timer.stageIndex < RACE_STAGES.lastIndex) {
        "→ ${RACE_STAGES[timer.stageIndex + 1]}"
    } else {
        "→ FINISH"
    }

    Box(
        modifier = Modifier.fillMaxSize().background(HiColors.Dark),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "STAGE $stageNumber/16",
                    style = TextStyle(color = HiColors.Orange, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, fontFeatureSettings = "tnum"),
                    maxLines = 1
                )
                Text(
                    text = stageName,
                    style = TextStyle(color = HiColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp),
                    maxLines = 1
                )
            }

            Text(
                text = formatElapsed(elapsed),
                style = timerStyle(
                    color = if (timer.paused) HiColors.Orange else HiColors.TextPrimary,
                    fontSize = 42,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1
            )

            WatchButton(
                modifier = Modifier.size(width = 132.dp, height = 52.dp),
                background = HiColors.Orange,
                onClick = {
                    val t = SystemClock.elapsedRealtime()
                    val finished = timer.recordLap(t)
                    feedback.vibrate(140L)
                    feedback.beep("step")
                    if (finished) {
                        onFinish(
                            SummaryData(
                                kind = SummaryKind.RACE,
                                totalMs = timer.laps.lastOrNull()?.totalMs ?: timer.elapsed(t),
                                title = "16-STAGE RACE",
                                subtitle = "16스테이션 완주",
                                laps = timer.laps.toList()
                            )
                        )
                    }
                }
            ) {
                Text("NEXT", style = timerStyle(color = HiColors.OnOrange, fontSize = 19, letterSpacing = 1), maxLines = 1)
                Text(nextHint, style = timerStyle(color = HiColors.OnOrangeSoft, fontSize = 8, letterSpacing = 0), maxLines = 1)
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WatchButton(
                    modifier = Modifier.size(52.dp),
                    background = if (timer.paused) Color(0xFF2A1600) else HiColors.ButtonDark,
                    borderColor = if (timer.paused) HiColors.Orange else HiColors.ButtonBorder,
                    onClick = {
                        val t = SystemClock.elapsedRealtime()
                        if (timer.paused) timer.resume(t) else timer.pause(t)
                        feedback.beep("pause")
                    }
                ) {
                    Text(
                        text = if (timer.paused) "재개" else "일시정지",
                        style = TextStyle(
                            color = if (timer.paused) HiColors.Orange else HiColors.TextPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
                WatchButton(
                    modifier = Modifier.size(52.dp),
                    background = HiColors.ButtonDark,
                    borderColor = HiColors.ButtonBorder,
                    onClick = onExit
                ) {
                    Text("홈", style = TextStyle(color = HiColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// HIIT 설정
// ---------------------------------------------------------------------------

@OptIn(ExperimentalWearFoundationApi::class)
@Composable
fun HiitSetupScreen(
    settings: HiitSettings,
    onChange: (HiitSettings) -> Unit,
    onStart: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Box(modifier = Modifier.fillMaxSize().background(HiColors.Dark)) {
        ScalingLazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = rememberScalingLazyListState(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Text(
                    text = "HIIT 설정",
                    style = TextStyle(color = HiColors.Orange, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp),
                    maxLines = 1
                )
            }
            item {
                SettingRow(
                    label = "ROUNDS",
                    valueText = "${settings.rounds}",
                    unit = "회",
                    canMinus = settings.rounds > HiitPrefs.MIN_ROUNDS,
                    canPlus = settings.rounds < HiitPrefs.MAX_ROUNDS,
                    onMinus = { onChange(settings.copy(rounds = (settings.rounds - 1).coerceAtLeast(HiitPrefs.MIN_ROUNDS))) },
                    onPlus = { onChange(settings.copy(rounds = (settings.rounds + 1).coerceAtMost(HiitPrefs.MAX_ROUNDS))) }
                )
            }
            item {
                SettingRow(
                    label = "WORK",
                    valueText = "${settings.workSec}",
                    unit = "초",
                    canMinus = settings.workSec > HiitPrefs.MIN_WORK,
                    canPlus = settings.workSec < HiitPrefs.MAX_WORK,
                    onMinus = { onChange(settings.copy(workSec = (settings.workSec - 5).coerceAtLeast(HiitPrefs.MIN_WORK))) },
                    onPlus = { onChange(settings.copy(workSec = (settings.workSec + 5).coerceAtMost(HiitPrefs.MAX_WORK))) }
                )
            }
            item {
                SettingRow(
                    label = "REST",
                    valueText = "${settings.restSec}",
                    unit = "초",
                    canMinus = settings.restSec > HiitPrefs.MIN_REST,
                    canPlus = settings.restSec < HiitPrefs.MAX_REST,
                    onMinus = { onChange(settings.copy(restSec = (settings.restSec - 5).coerceAtLeast(HiitPrefs.MIN_REST))) },
                    onPlus = { onChange(settings.copy(restSec = (settings.restSec + 5).coerceAtMost(HiitPrefs.MAX_REST))) }
                )
            }
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "총 시간 ${formatElapsed(settings.estimatedTotalMs)}",
                        style = TextStyle(color = HiColors.TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                        maxLines = 1
                    )
                    WatchButton(
                        modifier = Modifier.size(width = 120.dp, height = 48.dp),
                        background = HiColors.Orange,
                        onClick = onStart
                    ) {
                        Text("시작", style = TextStyle(color = HiColors.OnOrange, fontSize = 16.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingRow(
    label: String,
    valueText: String,
    unit: String,
    canMinus: Boolean,
    canPlus: Boolean,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Row(
        modifier = Modifier.width(176.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        StepButton(text = "-", enabled = canMinus, onClick = onMinus)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                label,
                style = TextStyle(color = HiColors.TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                maxLines = 1
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    valueText,
                    style = TextStyle(color = HiColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                    maxLines = 1
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    unit,
                    style = TextStyle(color = HiColors.TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1
                )
            }
        }
        StepButton(text = "+", enabled = canPlus, onClick = onPlus)
    }
}

@Composable
private fun StepButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val bg = if (enabled) HiColors.ButtonDark else Color(0xFF141414)
    val fg = if (enabled) HiColors.TextPrimary else Color(0xFF555555)
    val border = if (enabled) HiColors.ButtonBorder else Color(0xFF262626)
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = TextStyle(color = fg, fontSize = 22.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
        )
    }
}

// ---------------------------------------------------------------------------
// HIIT 실행
// ---------------------------------------------------------------------------

@Composable
fun HiitRunScreen(
    settings: HiitSettings,
    feedback: WatchFeedback,
    onExit: () -> Unit,
    onFinish: (SummaryData) -> Unit
) {
    BackHandler { onExit() }

    val run = remember(settings) { HiitRunState(settings) }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    LaunchedEffect(run) {
        while (true) {
            val t = SystemClock.elapsedRealtime()
            now = t
            if (!run.paused && !run.finished) {
                val transitions = run.advanceIfNeeded(t)
                if (run.finished) {
                    onFinish(
                        SummaryData(
                            kind = SummaryKind.HIIT,
                            totalMs = run.completedMs,
                            title = "HIIT 완료",
                            subtitle = "${settings.rounds}라운드 · WORK ${settings.workSec}초 / REST ${settings.restSec}초",
                            laps = emptyList()
                        )
                    )
                    break
                } else if (transitions > 0) {
                    feedback.vibrate(200L)
                    feedback.beep(if (run.current.kind == PhaseKind.WORK) "work" else "rest")
                }
            }
            delay(50L)
        }
    }

    val phase = run.current
    val isWork = phase.kind == PhaseKind.WORK
    val elapsedInPhase = run.phaseElapsed(now).coerceAtMost(phase.durationMs)
    val remainingMs = (phase.durationMs - elapsedInPhase).coerceAtLeast(0L)
    val bgColor = if (isWork) HiColors.WorkBg else HiColors.RestBg
    val accent = if (isWork) HiColors.WorkAccent else HiColors.RestAccent

    val nextPhase = run.phases.getOrNull(run.phaseIndex + 1)
    val nextHint = when {
        run.finished -> ""
        nextPhase == null -> "마지막 구간"
        nextPhase.kind == PhaseKind.WORK -> "다음 WORK ${settings.workSec}초"
        else -> "다음 REST ${settings.restSec}초"
    }

    Box(
        modifier = Modifier.fillMaxSize().background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = "ROUND ${phase.round}/${settings.rounds}",
                style = TextStyle(color = Color(0xCCFFFFFF), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, fontFeatureSettings = "tnum"),
                maxLines = 1
            )
            Text(
                text = if (isWork) "WORK" else "REST",
                style = TextStyle(color = accent, fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp),
                maxLines = 1
            )
            Text(
                text = formatCountdown(remainingMs),
                style = timerStyle(color = HiColors.TextPrimary, fontSize = 44, textAlign = TextAlign.Center),
                maxLines = 1
            )
            if (run.paused) {
                Text(
                    "일시정지됨",
                    style = TextStyle(color = HiColors.Orange, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            } else if (nextHint.isNotEmpty()) {
                Text(
                    nextHint,
                    style = TextStyle(color = Color(0x99FFFFFF), fontSize = 9.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1
                )
            }
            Row(
                modifier = Modifier.padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WatchButton(
                    modifier = Modifier.size(52.dp),
                    background = if (run.paused) Color(0xFF2A1600) else Color(0x33000000),
                    borderColor = if (run.paused) HiColors.Orange else Color(0x55FFFFFF),
                    onClick = {
                        val t = SystemClock.elapsedRealtime()
                        if (run.paused) run.resume(t) else run.pause(t)
                        feedback.beep("pause")
                    }
                ) {
                    Text(
                        text = if (run.paused) "재개" else "일시정지",
                        style = TextStyle(
                            color = if (run.paused) HiColors.Orange else HiColors.TextPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
                WatchButton(
                    modifier = Modifier.size(52.dp),
                    background = Color(0x33000000),
                    borderColor = Color(0x55FFFFFF),
                    onClick = onExit
                ) {
                    Text("홈", style = TextStyle(color = Color(0xCCFFFFFF), fontSize = 11.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// SUMMARY (완주 요약)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalWearFoundationApi::class)
@Composable
fun SummaryScreen(
    data: SummaryData?,
    feedback: WatchFeedback,
    onHome: () -> Unit
) {
    BackHandler { onHome() }

    LaunchedEffect(Unit) {
        feedback.vibrateFinish()
        feedback.beep("finish")
    }

    val info = data ?: SummaryData(SummaryKind.HIIT, 0L, "8R Hi Timer", "완료")

    Box(modifier = Modifier.fillMaxSize().background(HiColors.Black)) {
        ScalingLazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = rememberScalingLazyListState(),
            verticalArrangement = Arrangement.spacedBy(5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "완료",
                        style = TextStyle(color = HiColors.Orange, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                        maxLines = 1
                    )
                    Text(
                        text = formatElapsed(info.totalMs),
                        style = timerStyle(color = HiColors.TextPrimary, fontSize = 30, textAlign = TextAlign.Center),
                        maxLines = 1
                    )
                    Text(
                        info.title,
                        style = TextStyle(color = HiColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                        maxLines = 1
                    )
                    if (info.subtitle.isNotEmpty()) {
                        Text(
                            info.subtitle,
                            style = TextStyle(color = HiColors.TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Medium),
                            maxLines = 1
                        )
                    }
                }
            }
            if (info.kind == SummaryKind.RACE && info.laps.isNotEmpty()) {
                item {
                    Text(
                        "랩 타임",
                        style = TextStyle(color = HiColors.TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                        maxLines = 1
                    )
                }
                items(info.laps.size) { index ->
                    val lap = info.laps[index]
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = lap.stage.toString().padStart(2, ' '),
                            style = TextStyle(color = HiColors.Orange, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                            maxLines = 1
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = lap.name,
                            style = TextStyle(color = HiColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                            maxLines = 1
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = formatElapsed(lap.lapMs),
                            style = TextStyle(color = HiColors.WorkAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                            maxLines = 1
                        )
                    }
                }
            }
            item {
                WatchButton(
                    modifier = Modifier.size(width = 124.dp, height = 48.dp),
                    background = HiColors.Orange,
                    onClick = onHome
                ) {
                    Text("처음으로", style = TextStyle(color = HiColors.OnOrange, fontSize = 14.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                }
            }
        }
    }
}
