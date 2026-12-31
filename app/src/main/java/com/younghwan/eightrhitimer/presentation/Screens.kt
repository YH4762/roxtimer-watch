package com.younghwan.eightrhitimer.presentation

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.ExperimentalWearFoundationApi
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Text
import kotlinx.coroutines.delay

object HiColors {
    val Orange = Color(0xFFFF6B00)
    val OrangeLight = Color(0xFFFB923C)
    val OnOrange = Color(0xFF0A0A0A)
    val OnOrangeSoft = Color(0xCC0A0A0A)
    val Black = Color(0xFF000000)
    val Dark = Color(0xFF0A0A0A)
    val Surface = Color(0xFF161616)
    val Card = Color(0xFF1E1E1E)
    val ButtonDark = Color(0xFF1F1F1F)
    val ButtonBorder = Color(0xFF3A3A3A)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF9CA3AF)
    val TextBright = Color(0xFFD1D5DB)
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
// HOME (십자 스와이프 중심 페이지, 가로 3페이지 중 가운데)
// ---------------------------------------------------------------------------

@Composable
fun HomeScreen(
    soundOn: Boolean,
    raceLabel: String,
    hiitSummary: String,
    onToggleSound: () -> Unit,
    onStartRace: () -> Unit,
    onStartHiit: () -> Unit,
    onOpenRaceSetup: () -> Unit,
    onOpenHiitSetup: () -> Unit,
    onOpenHistory: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize().background(HiColors.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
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
                // 소리(비프음) 토글: ♪ ON / ♪ OFF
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
                        text = if (soundOn) "♪ ON" else "♪ OFF",
                        style = TextStyle(
                            color = if (soundOn) HiColors.Orange else HiColors.TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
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
                Text(
                    text = raceLabel,
                    style = TextStyle(
                        color = HiColors.OnOrangeSoft,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.2.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1
                )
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
        }

        // 왼쪽 가장자리 ◀ : RACE 설정 페이지 (page 0)로 이동
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(32.dp)
                .clip(CircleShape)
                .clickable(onClick = onOpenRaceSetup)
                .semantics { contentDescription = "RACE 설정으로 이동" },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "◀",
                style = TextStyle(color = HiColors.TextSecondary.copy(alpha = 0.9f), fontSize = 12.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
        }

        // 오른쪽 가장자리 ▶ : HIIT 설정 페이지 (page 2)로 이동
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(32.dp)
                .clip(CircleShape)
                .clickable(onClick = onOpenHiitSetup)
                .semantics { contentDescription = "HIIT 설정으로 이동" },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "▶",
                style = TextStyle(color = HiColors.TextSecondary.copy(alpha = 0.9f), fontSize = 12.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
        }

        // 하단 ▼ 기록 : HISTORY 페이지 (아래 행)로 이동
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
                .clip(RoundedCornerShape(percent = 50))
                .clickable(onClick = onOpenHistory)
                .semantics { contentDescription = "운동 기록 보기" }
                .padding(horizontal = 10.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "▼ 기록",
                style = TextStyle(color = HiColors.TextSecondary.copy(alpha = 0.9f), fontSize = 9.sp, fontWeight = FontWeight.Medium),
                maxLines = 1
            )
        }
    }
}

// ---------------------------------------------------------------------------
// RACE 설정 (가로 3페이지 중 왼쪽 페이지, page 0) — v4 상세 설정
// ---------------------------------------------------------------------------

@Composable
private fun SectionHeader(text: String) {
    Row(
        modifier = Modifier.padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(13.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(HiColors.Orange)
        )
        Text(
            text = text,
            style = TextStyle(color = HiColors.Orange, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp),
            maxLines = 1
        )
    }
}

@Composable
private fun SelectChip(
    label: String,
    selected: Boolean,
    width: Dp,
    onClick: () -> Unit,
    height: Dp = 44.dp,
    fontSize: Int = 10
) {
    val shape = RoundedCornerShape(percent = 50)
    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .clip(shape)
            .background(if (selected) HiColors.Orange else HiColors.ButtonDark)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) HiColors.Orange else HiColors.ButtonBorder, shape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = if (selected) "$label 선택됨" else label },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = if (selected) HiColors.OnOrange else HiColors.TextSecondary,
                fontSize = fontSize.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun ToggleChip(
    label: String,
    on: Boolean,
    width: Dp,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(percent = 50)
    Box(
        modifier = Modifier
            .size(width = width, height = 44.dp)
            .clip(shape)
            .background(if (on) Color(0xFF2A1600) else HiColors.ButtonDark)
            .border(1.dp, if (on) HiColors.Orange else HiColors.ButtonBorder, shape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "$label ${if (on) "켜짐" else "꺼짐"}" },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$label ${if (on) "ON" else "OFF"}",
            style = TextStyle(
                color = if (on) HiColors.Orange else HiColors.TextSecondary,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun StationToggle(
    label: String,
    on: Boolean,
    usable: Boolean,
    width: Dp,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val bg = when {
        !usable -> Color(0xFF141414)
        on -> Color(0xFF2A1600)
        else -> Color(0xFF1B1B1B)
    }
    val border = when {
        !usable -> Color(0xFF262626)
        on -> HiColors.Orange
        else -> HiColors.ButtonBorder
    }
    val fg = when {
        !usable -> Color(0xFF555555)
        on -> HiColors.Orange
        else -> HiColors.TextSecondary
    }
    Row(
        modifier = Modifier
            .size(width = width, height = 44.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .clickable(enabled = usable, onClick = onClick)
            .semantics { contentDescription = "$label ${if (on) "켜짐" else "꺼짐"}" }
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (on && usable) HiColors.Orange else Color(0xFF4B5563))
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = TextStyle(color = fg, fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalWearFoundationApi::class)
@Composable
fun RaceSetupPage(
    settings: RaceSettings,
    onChange: (RaceSettings) -> Unit
) {
    val current = settings.normalized()
    val usableIndices = remember(current.mode) { current.modeIndices.toSet() }
    val stationRows = remember { (0 until RaceSettings.FULL_STAGE_COUNT).toList().chunked(2) }

    Box(modifier = Modifier.fillMaxSize().background(HiColors.Dark)) {
        ScalingLazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = rememberScalingLazyListState(),
            verticalArrangement = Arrangement.spacedBy(5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Text(
                    text = "RACE 설정",
                    style = TextStyle(color = HiColors.Orange, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp),
                    maxLines = 1
                )
            }

            // ── 모드 ──
            item { SectionHeader("모드") }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SelectChip(
                        label = "전체 16",
                        selected = current.mode == RaceMode.FULL16,
                        width = 84.dp,
                        onClick = { onChange(current.copy(mode = RaceMode.FULL16).normalized()) }
                    )
                    SelectChip(
                        label = "근력 8",
                        selected = current.mode == RaceMode.STRENGTH8,
                        width = 84.dp,
                        onClick = { onChange(current.copy(mode = RaceMode.STRENGTH8).normalized()) }
                    )
                }
            }

            // ── 시작 / 거리 ──
            item { SectionHeader("시작 / 거리") }
            item {
                Row(
                    modifier = Modifier.width(176.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StepButton(
                        text = "-",
                        enabled = current.startStation > 1,
                        onClick = { onChange(current.copy(startStation = current.startStation - 1).normalized()) }
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${current.startStation} / ${current.maxStation}",
                            style = TextStyle(color = HiColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                            maxLines = 1
                        )
                        Text(
                            text = current.startStationName,
                            style = TextStyle(color = HiColors.Orange, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp),
                            maxLines = 1
                        )
                    }
                    StepButton(
                        text = "+",
                        enabled = current.startStation < current.maxStation,
                        onClick = { onChange(current.copy(startStation = current.startStation + 1).normalized()) }
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    RaceSettings.RUN_DISTANCE_OPTIONS.forEach { dist ->
                        SelectChip(
                            label = "$dist",
                            selected = current.runDistanceM == dist,
                            width = 42.dp,
                            height = 44.dp,
                            fontSize = 9,
                            onClick = { onChange(current.copy(runDistanceM = dist).normalized()) }
                        )
                    }
                }
            }
            item {
                Text(
                    text = "RUN 거리 ${current.runDistanceM}m",
                    style = TextStyle(color = HiColors.TextBright, fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                    maxLines = 1
                )
            }

            // ── 옵션 ──
            item { SectionHeader("옵션") }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ToggleChip(
                        label = "카운트다운",
                        on = current.countdownEnabled,
                        width = 86.dp,
                        onClick = { onChange(current.copy(countdownEnabled = !current.countdownEnabled)) }
                    )
                    ToggleChip(
                        label = "진동",
                        on = current.vibrateEnabled,
                        width = 86.dp,
                        onClick = { onChange(current.copy(vibrateEnabled = !current.vibrateEnabled)) }
                    )
                }
            }

            // ── 조작 보호 ──
            item { SectionHeader("조작 보호") }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    GuardMode.values().forEach { mode ->
                        SelectChip(
                            label = mode.label,
                            selected = current.guardMode == mode,
                            width = 57.dp,
                            height = 44.dp,
                            fontSize = 9,
                            onClick = { onChange(current.copy(guardMode = mode)) }
                        )
                    }
                }
            }
            item {
                Text(
                    text = current.guardMode.hint,
                    style = TextStyle(color = HiColors.TextBright, fontSize = 8.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1
                )
            }

            item {
                Text(
                    text = "RACE·HIIT 공통 · 더블탭 = 즉시 GO!",
                    style = TextStyle(color = HiColors.TextBright, fontSize = 8.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1
                )
            }

            // ── 스테이션 ON/OFF ──
            item { SectionHeader("스테이션 ON/OFF") }
            item {
                Text(
                    text = "켜짐 ${current.maxStation}개 · 최소 1개 유지",
                    style = TextStyle(color = HiColors.TextBright, fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                    maxLines = 1
                )
            }
            stationRows.forEach { pair ->
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        pair.forEach { index ->
                            StationToggle(
                                label = "${index + 1} ${RACE_STAGES[index]}",
                                on = current.isStageEnabled(index),
                                usable = usableIndices.contains(index),
                                width = 86.dp,
                                onClick = { onChange(current.toggleStation(index)) }
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(28.dp)) }
        }
    }
}

// ---------------------------------------------------------------------------
// RACE (선택한 모드/시작 스테이션으로 진행) — v4: 전부 밀기 슬라이드 + 포커스 애니메이션
// ---------------------------------------------------------------------------

private const val SLIDE_THRESHOLD = 0.72f

/** 오른쪽으로 밀어서 실행하는 슬라이드 버튼. 잡으면 1.06배 확대, 나머지는 0.90배/45%로 축소·흐림 */
@Composable
private fun SlideActionButton(
    buttonId: String,
    activeButtonId: String?,
    onActiveChange: (String?) -> Unit,
    width: Dp,
    height: Dp,
    fillColor: Color,
    title: String,
    subtitle: String = "",
    titleFontSize: Int = 16,
    subtitleFontSize: Int = 8,
    enabled: Boolean = true,
    onHaptic: () -> Unit,
    onTrigger: () -> Unit
) {
    val focused = activeButtonId == buttonId
    val anyActive = activeButtonId != null
    val targetScale = when {
        !anyActive -> 1f
        focused -> 1.06f
        else -> 0.90f
    }
    val targetAlpha = when {
        !anyActive -> 1f
        focused -> 1f
        else -> 0.45f
    }
    val btnScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "slideBtnScale"
    )
    val btnAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 160),
        label = "slideBtnAlpha"
    )

    var dragging by remember { mutableStateOf(false) }
    var rawProgress by remember { mutableFloatStateOf(0f) }
    var springBack by remember { mutableStateOf(false) }
    var triggered by remember { mutableStateOf(false) }
    var widthPx by remember { mutableIntStateOf(0) }

    val animatedProgress by animateFloatAsState(
        targetValue = if (dragging) rawProgress else 0f,
        animationSpec = when {
            dragging -> tween(durationMillis = 0)
            springBack -> spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
            else -> tween(durationMillis = 140)
        },
        label = "slideFillProgress"
    )

    val latestEnabled by rememberUpdatedState(enabled)
    val latestOnActiveChange by rememberUpdatedState(onActiveChange)
    val latestOnHaptic by rememberUpdatedState(onHaptic)
    val latestOnTrigger by rememberUpdatedState(onTrigger)

    val capsule = RoundedCornerShape(percent = 50)
    val borderColor = if (focused) Color.White else Color(0xFF4A4A4A)
    val borderWidth = if (focused) 2.dp else 1.dp

    BoxWithConstraints(
        modifier = Modifier
            .size(width = width, height = height)
            .graphicsLayer {
                scaleX = btnScale
                scaleY = btnScale
                alpha = btnAlpha
            }
            .clip(capsule)
            .background(Color(0xFF1F1F1F))
            .border(borderWidth, borderColor, capsule)
            .onSizeChanged { widthPx = it.width }
            .pointerInput(buttonId) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        if (latestEnabled) {
                            triggered = false
                            springBack = false
                            dragging = true
                            rawProgress = 0f
                            latestOnActiveChange(buttonId)
                        }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        if (latestEnabled && dragging && !triggered) {
                            val w = widthPx.toFloat()
                            if (w > 0f) {
                                val next = (rawProgress + dragAmount / w).coerceIn(0f, 1f)
                                rawProgress = next
                                if (next >= SLIDE_THRESHOLD) {
                                    triggered = true
                                    dragging = false
                                    springBack = false
                                    rawProgress = 0f
                                    latestOnActiveChange(null)
                                    latestOnHaptic()
                                    latestOnTrigger()
                                }
                            }
                        }
                    },
                    onDragEnd = {
                        if (dragging) {
                            dragging = false
                            springBack = true
                            rawProgress = 0f
                            latestOnActiveChange(null)
                        }
                    },
                    onDragCancel = {
                        if (dragging) {
                            dragging = false
                            springBack = true
                            rawProgress = 0f
                            latestOnActiveChange(null)
                        }
                    }
                )
            }
    ) {
        val progress = animatedProgress.coerceIn(0f, 1f)

        // 진행 채움 바 (드래그 진행도에 따라 오른쪽으로 실시간 채워짐)
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .fillMaxWidth(progress)
                .background(fillColor)
        )

        // 썸(▸) — 진행도에 따라 이동하며 살짝 확대
        val thumbSize = if (height >= 50.dp) 22.dp else 18.dp
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = (maxWidth - thumbSize) * progress)
                .size(thumbSize)
                .graphicsLayer {
                    scaleX = 1f + 0.2f * progress
                    scaleY = 1f + 0.2f * progress
                }
                .clip(CircleShape)
                .background(Color(0xFFF5F5F5)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "▸",
                style = TextStyle(
                    color = Color(0xFF0A0A0A),
                    fontSize = if (height >= 50.dp) 11.sp else 9.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                maxLines = 1
            )
        }

        // 라벨
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = TextStyle(
                    color = Color.White,
                    fontSize = titleFontSize.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp,
                    fontFeatureSettings = "tnum",
                    shadow = Shadow(color = Color(0xAA000000), offset = Offset(0f, 1f), blurRadius = 2f)
                ),
                maxLines = 1
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = TextStyle(
                        color = Color(0xF2FFFFFF),
                        fontSize = subtitleFontSize.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                        shadow = Shadow(color = Color(0xAA000000), offset = Offset(0f, 1f), blurRadius = 2f)
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

/** 탭 방식(두번 탭 / 한번 탭) 버튼 — 두번 탭이면 x2 힌트와 첫 탭 대기 상태 표시 */
@Composable
private fun TapActionButton(
    buttonId: String,
    activeButtonId: String?,
    onActiveChange: (String?) -> Unit,
    width: Dp,
    height: Dp,
    fillColor: Color,
    title: String,
    subtitle: String = "",
    titleFontSize: Int = 16,
    subtitleFontSize: Int = 8,
    doubleTap: Boolean,
    enabled: Boolean = true,
    onHaptic: () -> Unit,
    onTrigger: () -> Unit
) {
    val focused = activeButtonId == buttonId
    val anyActive = activeButtonId != null
    val targetScale = when {
        !anyActive -> 1f
        focused -> 1.06f
        else -> 0.90f
    }
    val targetAlpha = when {
        !anyActive -> 1f
        focused -> 1f
        else -> 0.45f
    }
    val btnScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "tapBtnScale"
    )
    val btnAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 160),
        label = "tapBtnAlpha"
    )

    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(armed) {
        if (armed) {
            delay(1500L)
            armed = false
            onActiveChange(null)
        }
    }

    val capsule = RoundedCornerShape(percent = 50)
    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .graphicsLayer {
                scaleX = btnScale
                scaleY = btnScale
                alpha = btnAlpha
            }
            .clip(capsule)
            .background(fillColor)
            .border(if (focused) 2.dp else 1.dp, if (focused) Color.White else Color(0xFF4A4A4A), capsule)
            .clickable(enabled = enabled) {
                if (doubleTap) {
                    if (armed) {
                        armed = false
                        onActiveChange(null)
                        onHaptic()
                        onTrigger()
                    } else {
                        armed = true
                        onActiveChange(buttonId)
                        onHaptic()
                    }
                } else {
                    onHaptic()
                    onTrigger()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = TextStyle(
                    color = Color.White,
                    fontSize = titleFontSize.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp,
                    fontFeatureSettings = "tnum",
                    shadow = Shadow(color = Color(0xAA000000), offset = Offset(0f, 1f), blurRadius = 2f)
                ),
                maxLines = 1
            )
            val sub = if (doubleTap && armed) "한번 더 탭!" else subtitle
            if (sub.isNotEmpty()) {
                Text(
                    text = sub,
                    style = TextStyle(
                        color = Color(0xF2FFFFFF),
                        fontSize = subtitleFontSize.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                        shadow = Shadow(color = Color(0xAA000000), offset = Offset(0f, 1f), blurRadius = 2f)
                    ),
                    maxLines = 1
                )
            }
        }
        if (doubleTap) {
            Text(
                text = "x2",
                style = TextStyle(color = Color(0xCCFFFFFF), fontSize = 7.sp, fontWeight = FontWeight.ExtraBold),
                maxLines = 1,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 8.dp)
            )
        }
    }
}

/** guardMode에 따라 슬라이드(전부 밀기) 또는 탭 버튼을 사용 */
@Composable
private fun RaceActionButton(
    guardMode: GuardMode,
    buttonId: String,
    activeButtonId: String?,
    onActiveChange: (String?) -> Unit,
    width: Dp,
    height: Dp,
    fillColor: Color,
    title: String,
    subtitle: String = "",
    titleFontSize: Int = 16,
    subtitleFontSize: Int = 8,
    enabled: Boolean = true,
    onHaptic: () -> Unit,
    onTrigger: () -> Unit
) {
    if (guardMode == GuardMode.SLIDE_ALL) {
        SlideActionButton(
            buttonId = buttonId,
            activeButtonId = activeButtonId,
            onActiveChange = onActiveChange,
            width = width,
            height = height,
            fillColor = fillColor,
            title = title,
            subtitle = subtitle,
            titleFontSize = titleFontSize,
            subtitleFontSize = subtitleFontSize,
            enabled = enabled,
            onHaptic = onHaptic,
            onTrigger = onTrigger
        )
    } else {
        TapActionButton(
            buttonId = buttonId,
            activeButtonId = activeButtonId,
            onActiveChange = onActiveChange,
            width = width,
            height = height,
            fillColor = fillColor,
            title = title,
            subtitle = subtitle,
            titleFontSize = titleFontSize,
            subtitleFontSize = subtitleFontSize,
            doubleTap = guardMode == GuardMode.DOUBLE_TAP,
            enabled = enabled,
            onHaptic = onHaptic,
            onTrigger = onTrigger
        )
    }
}

// ---------------------------------------------------------------------------
// v5: RACE · HIIT 공용 시작 카운트다운 (3 · 2 · 1 · GO!) + 더블탭 즉시 GO!
// ---------------------------------------------------------------------------

private const val COUNTDOWN_STEP_MS = 1000L
private const val COUNTDOWN_NORMAL_GO_MS = 700L
private const val COUNTDOWN_INSTANT_GO_MS = 420L

/**
 * 시작 카운트다운 상태.
 * step: 3·2·1 = 숫자 표시, 0 = GO! 표시, -1 = 카운트다운 종료(본 타이머 시작 가능).
 * 더블탭(skipToGo)은 skipUsed 플래그로 한 번만 허용해 중복 트리거를 막는다.
 */
private class StartCountdownState(enabled: Boolean) {
    val enabled: Boolean = enabled
    var step by mutableIntStateOf(if (enabled) 3 else -1)
    var instantGo by mutableStateOf(false)
    private var skipUsed = false

    val isRunning: Boolean get() = step >= 0
    val text: String get() = if (step > 0) step.toString() else "GO!"

    fun skipToGo() {
        if (!enabled || skipUsed || step <= 0) return
        skipUsed = true
        instantGo = true
        step = 0
    }
}

/** enabled면 3 → 2 → 1 → GO! 진행. 더블탭으로 즉시 GO!(짧은 표시)로 건너뛸 수 있다. */
@Composable
private fun rememberStartCountdown(
    enabled: Boolean,
    feedback: WatchFeedback
): StartCountdownState {
    val state = remember(enabled) { StartCountdownState(enabled) }
    LaunchedEffect(state, state.step, state.instantGo) {
        if (!state.enabled) return@LaunchedEffect
        when {
            state.step > 0 -> {
                feedback.vibrate(90L)
                feedback.beep("step")
                delay(COUNTDOWN_STEP_MS)
                state.step -= 1
            }

            state.step == 0 -> {
                feedback.vibrate(180L)
                feedback.beep("work")
                delay(if (state.instantGo) COUNTDOWN_INSTANT_GO_MS else COUNTDOWN_NORMAL_GO_MS)
                state.step = -1
            }
        }
    }
    return state
}

/** 레이스·HIIT 시작 전 3 · 2 · 1 · GO! 카운트다운 — 화면 전체 더블탭 = 즉시 GO! */
@Composable
private fun StartCountdownOverlay(
    text: String,
    instantGo: Boolean,
    nextLabel: String,
    onDoubleTap: () -> Unit
) {
    val latestOnDoubleTap by rememberUpdatedState(onDoubleTap)
    val isGo = text == "GO!"
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (instantGo) HiColors.WorkBg else HiColors.Dark)
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { latestOnDoubleTap() })
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (instantGo) {
                // 더블탭 즉시 GO! — 크고 쨍한 그린 강조 (약 420ms)
                Text(
                    text = "GO!",
                    style = timerStyle(
                        color = HiColors.WorkAccent,
                        fontSize = 88,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2,
                        textAlign = TextAlign.Center
                    ).copy(shadow = Shadow(color = Color(0xCC22C55E), offset = Offset.Zero, blurRadius = 18f)),
                    maxLines = 1
                )
            } else {
                Text(
                    text = "READY",
                    style = TextStyle(color = HiColors.Orange, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp),
                    maxLines = 1
                )
                Text(
                    text = text,
                    style = timerStyle(
                        color = if (isGo) HiColors.Orange else HiColors.TextPrimary,
                        fontSize = if (isGo) 64 else 84,
                        textAlign = TextAlign.Center
                    ),
                    maxLines = 1
                )
                if (!isGo) {
                    Text(
                        text = "더블탭 = 즉시 GO!",
                        style = TextStyle(color = HiColors.TextSecondary, fontSize = 8.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp),
                        maxLines = 1
                    )
                }
                if (nextLabel.isNotEmpty()) {
                    Text(
                        text = nextLabel,
                        style = TextStyle(color = HiColors.TextBright, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun RaceScreen(
    settings: RaceSettings,
    feedback: WatchFeedback,
    onExit: () -> Unit,
    onFinish: (SummaryData) -> Unit
) {
    BackHandler { onExit() }

    val config = remember(settings) { settings.normalized() }
    val stages = remember(config) { config.activeStageItems }
    val maxStation = config.maxStation
    val startStation = config.startStation

    // 카운트다운 (설정 ON이면 3 → 2 → 1 → GO! / 화면 더블탭 = 즉시 GO!)
    val countdown = rememberStartCountdown(enabled = config.countdownEnabled, feedback = feedback)
    if (countdown.isRunning) {
        StartCountdownOverlay(
            text = countdown.text,
            instantGo = countdown.instantGo,
            nextLabel = stages.firstOrNull()?.name ?: "",
            onDoubleTap = countdown::skipToGo
        )
        return
    }

    val timer = remember(config) { RaceTimerState(stages = stages) }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    LaunchedEffect(timer) {
        while (true) {
            now = SystemClock.elapsedRealtime()
            delay(100L)
        }
    }

    // 어떤 슬라이드/탭 버튼이 잡혀 있는지 공유 — 잡힌 버튼 1.06배, 나머지 0.90배·45%
    var activeButtonId by remember { mutableStateOf<String?>(null) }

    val elapsed = timer.elapsed(now)
    val stage = stages[timer.stageIndex.coerceIn(0, stages.lastIndex)]
    val isLast = timer.stageIndex >= stages.lastIndex
    val nextSubtitle = if (isLast) {
        "마지막 · 완주 저장"
    } else {
        "→ ${stages[timer.stageIndex + 1].name}"
    }

    val onNext: () -> Unit = {
        val t = SystemClock.elapsedRealtime()
        val finished = timer.recordLap(t)
        feedback.vibrate(140L)
        feedback.beep("step")
        if (finished) {
            onFinish(
                SummaryData(
                    kind = SummaryKind.RACE,
                    totalMs = timer.laps.lastOrNull()?.totalMs ?: timer.elapsed(t),
                    title = "${config.mode.shortLabel} RACE",
                    subtitle = if (startStation > 1) {
                        "${stages.size}스테이션 완주 · #${startStation}부터"
                    } else {
                        "${stages.size}스테이션 완주"
                    },
                    laps = timer.laps.toList(),
                    modeLabel = config.mode.label,
                    detail = buildString {
                        append("${stages.size} stages · ${config.runDistanceM}m")
                        if (startStation > 1) append(" · from #$startStation")
                    }
                )
            )
        }
    }

    val onPauseResume: () -> Unit = {
        val t = SystemClock.elapsedRealtime()
        if (timer.paused) timer.resume(t) else timer.pause(t)
        feedback.beep("pause")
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
                    text = "STAGE ${stage.number}/$maxStation",
                    style = TextStyle(color = HiColors.Orange, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, fontFeatureSettings = "tnum"),
                    maxLines = 1
                )
                Text(
                    text = stage.name,
                    style = TextStyle(color = HiColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp),
                    maxLines = 1
                )
            }

            Text(
                text = formatElapsed(elapsed),
                style = timerStyle(
                    color = if (timer.paused) HiColors.Orange else HiColors.TextPrimary,
                    fontSize = 40,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1
            )

            // NEXT / FINISH — 가장 크고 뚜렷한 오렌지 슬라이더 (54dp)
            RaceActionButton(
                guardMode = config.guardMode,
                buttonId = "next",
                activeButtonId = activeButtonId,
                onActiveChange = { activeButtonId = it },
                width = 150.dp,
                height = 54.dp,
                fillColor = HiColors.Orange,
                title = if (isLast) "FINISH" else "NEXT",
                subtitle = nextSubtitle,
                titleFontSize = 19,
                subtitleFontSize = 8,
                onHaptic = { feedback.vibrate(70L) },
                onTrigger = onNext
            )

            // 하단 행: PAUSE / RESUME & EXIT — 작은 슬라이더 2개 (같은 activeButtonId로 연동)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RaceActionButton(
                    guardMode = config.guardMode,
                    buttonId = "pause",
                    activeButtonId = activeButtonId,
                    onActiveChange = { activeButtonId = it },
                    width = 72.dp,
                    height = 48.dp,
                    fillColor = if (timer.paused) HiColors.WorkAccent else HiColors.Orange,
                    title = if (timer.paused) "RESUME" else "PAUSE",
                    titleFontSize = 10,
                    subtitleFontSize = 7,
                    onHaptic = { feedback.vibrate(60L) },
                    onTrigger = onPauseResume
                )
                RaceActionButton(
                    guardMode = config.guardMode,
                    buttonId = "exit",
                    activeButtonId = activeButtonId,
                    onActiveChange = { activeButtonId = it },
                    width = 72.dp,
                    height = 48.dp,
                    fillColor = HiColors.RestAccent,
                    title = "EXIT",
                    titleFontSize = 10,
                    subtitleFontSize = 7,
                    onHaptic = { feedback.vibrate(60L) },
                    onTrigger = onExit
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// HIIT 설정 (가로 3페이지 중 오른쪽 페이지, page 2)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalWearFoundationApi::class)
@Composable
fun HiitSetupScreen(
    settings: HiitSettings,
    countdownEnabled: Boolean,
    onChange: (HiitSettings) -> Unit,
    onStart: () -> Unit
) {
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
                    Text(
                        text = if (countdownEnabled) "카운트다운 ON · 더블탭 = 즉시 GO!" else "카운트다운 OFF · RACE 설정에서 켜기",
                        style = TextStyle(color = if (countdownEnabled) HiColors.OrangeLight else HiColors.TextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Medium),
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
    countdownEnabled: Boolean,
    feedback: WatchFeedback,
    onExit: () -> Unit,
    onFinish: (SummaryData) -> Unit
) {
    BackHandler { onExit() }

    // RACE 설정의 카운트다운 ON이면 HIIT도 3 → 2 → 1 → GO! (화면 더블탭 = 즉시 GO!)
    val countdown = rememberStartCountdown(enabled = countdownEnabled, feedback = feedback)
    if (countdown.isRunning) {
        StartCountdownOverlay(
            text = countdown.text,
            instantGo = countdown.instantGo,
            nextLabel = "ROUND 1 · WORK ${settings.workSec}초",
            onDoubleTap = countdown::skipToGo
        )
        return
    }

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
                            laps = emptyList(),
                            modeLabel = "HIIT",
                            detail = settings.recordDetail()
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
// SUMMARY (완주 요약 — 진입 시 기록 1회 자동 저장)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalWearFoundationApi::class)
@Composable
fun SummaryScreen(
    data: SummaryData?,
    feedback: WatchFeedback,
    onSave: (SummaryData) -> Unit,
    onHome: () -> Unit
) {
    BackHandler { onHome() }

    LaunchedEffect(Unit) {
        feedback.vibrateFinish()
        feedback.beep("finish")
    }

    // 정상 완주 SUMMARY 진입 시 1회만 자동 저장 (data.id 키로 중복 저장 방지)
    if (data != null) {
        LaunchedEffect(data.id) {
            onSave(data)
        }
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
                    if (data != null) {
                        Text(
                            "기록에 저장됨",
                            style = TextStyle(color = HiColors.WorkAccent, fontSize = 8.sp, fontWeight = FontWeight.Bold),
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

// ---------------------------------------------------------------------------
// HISTORY (세로 2행 중 아래 행, row 1) — v4: 고대비 날짜 헤더·카드·랩 타임
// ---------------------------------------------------------------------------

@Composable
fun HistoryScreen(
    records: List<WorkoutRecord>,
    onDelete: (Long) -> Unit,
    onHome: () -> Unit
) {
    var expandedId by remember { mutableStateOf<Long?>(null) }
    var confirmId by remember { mutableStateOf<Long?>(null) }

    Box(modifier = Modifier.fillMaxSize().background(HiColors.Black)) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 상단 ▲ 홈 복귀 버튼
            Box(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(HiColors.ButtonDark)
                    .border(1.dp, HiColors.ButtonBorder, RoundedCornerShape(percent = 50))
                    .clickable(onClick = onHome)
                    .semantics { contentDescription = "홈으로 돌아가기" }
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "▲ 홈",
                    style = TextStyle(color = HiColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }

            if (records.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "아직 기록이 없어요",
                        style = TextStyle(color = HiColors.TextBright, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1
                    )
                }
            } else {
                val groups = records.groupBy { it.dateKey }.toList().sortedByDescending { it.first }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    groups.forEach { (dateKey, dayRecords) ->
                        item(key = "header_$dateKey") {
                            // 날짜 헤더: 오렌지 세로 바 + 13sp Bold 흰색 + 건수
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(18.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(HiColors.Orange)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = dateKey,
                                    style = TextStyle(
                                        color = HiColors.TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.3.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${dayRecords.size}건",
                                    style = TextStyle(
                                        color = HiColors.TextBright,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                        items(count = dayRecords.size, key = { idx -> dayRecords[idx].id }) { idx ->
                            val record = dayRecords[idx]
                            HistoryItem(
                                record = record,
                                expanded = expandedId == record.id,
                                confirmingDelete = confirmId == record.id,
                                onToggle = {
                                    if (expandedId == record.id) {
                                        expandedId = null
                                        confirmId = null
                                    } else {
                                        expandedId = record.id
                                        confirmId = null
                                    }
                                },
                                onDeleteClick = {
                                    if (confirmId == record.id) {
                                        onDelete(record.id)
                                        expandedId = null
                                        confirmId = null
                                    } else {
                                        confirmId = record.id
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeBadge(mode: String) {
    val bg = when {
        mode.contains("16") -> HiColors.Orange
        mode.startsWith("RACE") -> HiColors.OrangeLight
        mode.contains("HIIT") -> HiColors.WorkAccent
        else -> HiColors.OrangeLight
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = mode.ifEmpty { "HIIT" },
            style = TextStyle(
                color = HiColors.OnOrange,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.4.sp,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun HistoryItem(
    record: WorkoutRecord,
    expanded: Boolean,
    confirmingDelete: Boolean,
    onToggle: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (expanded) Color(0xFF252525) else HiColors.Card)
            .border(
                if (expanded) 1.5.dp else 1.dp,
                if (expanded) HiColors.Orange else HiColors.ButtonBorder,
                shape
            )
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // 모드 배지 + 시각
        Row(verticalAlignment = Alignment.CenterVertically) {
            ModeBadge(record.mode)
            Spacer(Modifier.weight(1f))
            Text(
                text = record.timeLabel,
                style = TextStyle(
                    color = HiColors.TextBright,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1
            )
        }

        // 총 시간 — 크고 굵게
        Text(
            text = formatElapsed(record.totalMs),
            style = TextStyle(
                color = HiColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum",
                letterSpacing = 0.5.sp
            ),
            maxLines = 1
        )

        if (record.detail.isNotEmpty()) {
            Text(
                text = record.detail,
                style = TextStyle(
                    color = HiColors.TextBright,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (expanded) {
            Spacer(Modifier.height(2.dp))
            if (record.laps.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    record.laps.forEachIndexed { index, lap ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (index % 2 == 0) Color(0x1AFFFFFF) else Color.Transparent)
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = (index + 1).toString().padStart(2, ' '),
                                style = TextStyle(
                                    color = HiColors.TextBright,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = lap.name,
                                style = TextStyle(color = HiColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = formatElapsed(lap.lapMs),
                                style = TextStyle(
                                    color = HiColors.Orange,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                textAlign = TextAlign.End,
                                maxLines = 1
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "스테이션 랩 기록 없음 (HIIT)",
                    style = TextStyle(color = HiColors.TextBright, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(4.dp))
            // 삭제: 1탭 "삭제" → 2탭 "진짜 삭제?" → 삭제 실행 (고대비 빨간 테두리/빨간 배경)
            val deleteShape = RoundedCornerShape(percent = 50)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(deleteShape)
                    .background(if (confirmingDelete) HiColors.RestAccent else Color(0xFF2A0E0E))
                    .border(if (confirmingDelete) 1.5.dp else 1.dp, HiColors.RestAccent, deleteShape)
                    .clickable(onClick = onDeleteClick),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (confirmingDelete) "진짜 삭제?" else "삭제",
                    style = TextStyle(
                        color = if (confirmingDelete) Color.White else Color(0xFFFF6B6B),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
        }
    }
}
