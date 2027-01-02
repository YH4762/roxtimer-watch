package com.younghwan.eightrhitimer.phone.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.younghwan.eightrhitimer.phone.core.GuardMode
import com.younghwan.eightrhitimer.phone.core.RACE_STAGES
import com.younghwan.eightrhitimer.phone.core.RaceLimits
import com.younghwan.eightrhitimer.phone.core.RaceMode
import com.younghwan.eightrhitimer.phone.core.RaceSettings
import com.younghwan.eightrhitimer.phone.ui.components.ScreenTopBar
import com.younghwan.eightrhitimer.phone.ui.components.SettingsCard
import com.younghwan.eightrhitimer.phone.ui.components.StepperRow
import com.younghwan.eightrhitimer.phone.ui.components.ToggleRow
import com.younghwan.eightrhitimer.phone.ui.theme.TimerPalette

@Composable
fun RaceSetupScreen(
    settings: RaceSettings,
    onBack: () -> Unit,
    onUpdate: ((RaceSettings) -> RaceSettings) -> Unit,
    onToggleStation: (Int) -> Unit,
    onStartRace: () -> Unit
) {
    val activeCount = settings.maxStation
    val modeIndices = settings.modeIndices

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(title = "RACE 설정", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Mode selector
            SettingsCard {
                Text(
                    text = "레이스 모드",
                    style = MaterialTheme.typography.titleMedium,
                    color = TimerPalette.TextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RaceMode.entries.forEach { mode ->
                        val selected = settings.mode == mode
                        val label = if (mode == RaceMode.FULL16) "FULL 16" else "STRENGTH 8"
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onUpdate { it.copy(mode = mode) } },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) TimerPalette.Orange else TimerPalette.SurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (selected) TimerPalette.Orange else TimerPalette.Outline
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (selected) TimerPalette.Background else TimerPalette.TextPrimary
                                )
                                Text(
                                    text = mode.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) TimerPalette.Background.copy(alpha = 0.8f) else TimerPalette.TextMuted
                                )
                            }
                        }
                    }
                }
            }

            // Start station
            SettingsCard {
                StepperRow(
                    label = "시작 스테이션",
                    subtitle = settings.startStationName,
                    valueText = "#${settings.startStation}",
                    canDecrement = settings.startStation > 1,
                    canIncrement = settings.startStation < activeCount,
                    onDecrement = { onUpdate { it.copy(startStation = it.startStation - 1) } },
                    onIncrement = { onUpdate { it.copy(startStation = it.startStation + 1) } }
                )
            }

            // Run distance
            SettingsCard {
                Text(
                    text = "런 거리 (RUN)",
                    style = MaterialTheme.typography.titleMedium,
                    color = TimerPalette.TextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RaceLimits.RUN_DISTANCE_OPTIONS.forEach { dist ->
                        val selected = settings.runDistanceM == dist
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onUpdate { it.copy(runDistanceM = dist) } },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) TimerPalette.Orange else TimerPalette.SurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (selected) TimerPalette.Orange else TimerPalette.Outline
                            )
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${dist}m",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) TimerPalette.Background else TimerPalette.TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Guard mode
            SettingsCard {
                Text(
                    text = "NEXT 버튼 조작 보호",
                    style = MaterialTheme.typography.titleMedium,
                    color = TimerPalette.TextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GuardMode.entries.forEach { mode ->
                        val selected = settings.guardMode == mode
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onUpdate { it.copy(guardMode = mode) } },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) TimerPalette.OrangeSoft else TimerPalette.SurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (selected) TimerPalette.Orange else TimerPalette.Outline
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) TimerPalette.Orange else TimerPalette.TextPrimary
                                    )
                                    Text(
                                        text = mode.hint,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TimerPalette.TextMuted
                                    )
                                }
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(TimerPalette.Orange)
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "선택",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TimerPalette.Background
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Countdown & Vibration
            SettingsCard {
                ToggleRow(
                    label = "카운트다운 (3·2·1 → GO)",
                    subtitle = "시작 전 준비 카운트 표시",
                    checked = settings.countdownEnabled,
                    onCheckedChange = { on -> onUpdate { it.copy(countdownEnabled = on) } }
                )
                Spacer(modifier = Modifier.height(8.dp))
                ToggleRow(
                    label = "진동 알림",
                    subtitle = "스테이지 전환 및 완료 시 진동",
                    checked = settings.vibrateEnabled,
                    onCheckedChange = { on -> onUpdate { it.copy(vibrateEnabled = on) } }
                )
            }

            // Individual station toggles
            SettingsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "스테이션 ON / OFF",
                        style = MaterialTheme.typography.titleMedium,
                        color = TimerPalette.TextPrimary
                    )
                    Text(
                        text = "${activeCount}개 활성 (최소 1개)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TimerPalette.Orange
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    modeIndices.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { idx ->
                                val enabled = settings.isStageEnabled(idx)
                                val label = RACE_STAGES[idx]
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onToggleStation(idx) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (enabled) TimerPalette.SurfaceElevated else TimerPalette.Background,
                                    border = BorderStroke(
                                        1.dp,
                                        if (enabled) TimerPalette.Orange.copy(alpha = 0.65f) else TimerPalette.Outline
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (enabled) TimerPalette.TextPrimary else TimerPalette.TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = if (enabled) "ON" else "OFF",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (enabled) TimerPalette.Orange else TimerPalette.TextMuted
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        // Sticky start button
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = TimerPalette.Background
        ) {
            Button(
                onClick = onStartRace,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .height(60.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TimerPalette.Orange,
                    contentColor = TimerPalette.Background
                )
            ) {
                Text(
                    text = "RACE 시작 (${settings.activeStageItems.size} 스테이지)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}
