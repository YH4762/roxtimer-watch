package com.younghwan.eightrhitimer.phone.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younghwan.eightrhitimer.phone.BuildConfig
import com.younghwan.eightrhitimer.phone.core.AppSettings
import com.younghwan.eightrhitimer.phone.core.SummaryData
import com.younghwan.eightrhitimer.phone.core.WorkoutRecord
import com.younghwan.eightrhitimer.phone.core.formatElapsed
import com.younghwan.eightrhitimer.phone.ui.components.ScreenTopBar
import com.younghwan.eightrhitimer.phone.ui.components.SettingsCard
import com.younghwan.eightrhitimer.phone.ui.components.ToggleRow
import com.younghwan.eightrhitimer.phone.ui.theme.TimerPalette

@Composable
fun SummaryScreen(
    summary: SummaryData,
    onHome: () -> Unit,
    onOpenHistory: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = summary.modeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = TimerPalette.Orange
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = summary.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TimerPalette.TextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = formatElapsed(summary.totalMs),
                    fontSize = 52.sp,
                    fontWeight = FontWeight.Black,
                    color = TimerPalette.Orange,
                    style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = listOf(summary.subtitle, summary.detail).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TimerPalette.TextSecondary
                )
            }
        }

        // Split / Lap table
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(16.dp),
            color = TimerPalette.Surface,
            border = BorderStroke(1.dp, TimerPalette.Outline)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("구간", style = MaterialTheme.typography.labelMedium, color = TimerPalette.TextMuted, modifier = Modifier.weight(1f))
                    Text("LAP", style = MaterialTheme.typography.labelMedium, color = TimerPalette.TextMuted, modifier = Modifier.width(68.dp))
                    Text("TOTAL", style = MaterialTheme.typography.labelMedium, color = TimerPalette.TextMuted, modifier = Modifier.width(68.dp))
                }
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = TimerPalette.Outline)
                Spacer(modifier = Modifier.height(6.dp))

                if (summary.laps.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("기록된 랩이 없습니다", style = MaterialTheme.typography.bodyMedium, color = TimerPalette.TextMuted)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(summary.laps) { lap ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${lap.stage} ${lap.name}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TimerPalette.TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = formatElapsed(lap.lapMs),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    color = TimerPalette.Orange,
                                    modifier = Modifier.width(68.dp)
                                )
                                Text(
                                    text = formatElapsed(lap.totalMs),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    color = TimerPalette.TextSecondary,
                                    modifier = Modifier.width(68.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onOpenHistory,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, TimerPalette.Outline),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TimerPalette.TextPrimary)
            ) {
                Text("기록 보기", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onHome,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TimerPalette.Orange,
                    contentColor = TimerPalette.Background
                )
            ) {
                Text("홈으로", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
fun HistoryScreen(
    records: List<WorkoutRecord>,
    onBack: () -> Unit,
    onDelete: (Long) -> Unit
) {
    var expandedId by remember { mutableStateOf<Long?>(null) }
    var deleteTarget by remember { mutableStateOf<WorkoutRecord?>(null) }

    val grouped = remember(records) { records.groupBy { it.dateKey } }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(
            title = "운동 기록 (${records.size}/100)",
            onBack = onBack
        )

        if (records.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "저장된 운동 기록이 없습니다.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TimerPalette.TextMuted
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                grouped.forEach { (dateKey, dayRecords) ->
                    item(key = "header-$dateKey") {
                        Text(
                            text = dateKey,
                            style = MaterialTheme.typography.labelMedium,
                            color = TimerPalette.Orange,
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                        )
                    }
                    items(dayRecords, key = { it.id }) { record ->
                        val expanded = expandedId == record.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedId = if (expanded) null else record.id },
                            shape = RoundedCornerShape(16.dp),
                            color = TimerPalette.Surface,
                            border = BorderStroke(1.dp, TimerPalette.Outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${record.mode} · ${record.timeLabel}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TimerPalette.TextPrimary
                                        )
                                        if (record.detail.isNotBlank()) {
                                            Text(
                                                text = record.detail,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TimerPalette.TextMuted
                                            )
                                        }
                                    }
                                    Text(
                                        text = formatElapsed(record.totalMs),
                                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                        color = TimerPalette.Orange
                                    )
                                    IconButton(onClick = { deleteTarget = record }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "기록 삭제",
                                            tint = TimerPalette.TextMuted
                                        )
                                    }
                                }

                                if (expanded && record.laps.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    HorizontalDivider(color = TimerPalette.Outline)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        record.laps.forEachIndexed { idx, lap ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "#${idx + 1} ${lap.name}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = TimerPalette.TextSecondary
                                                )
                                                Text(
                                                    text = formatElapsed(lap.lapMs),
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                                    color = TimerPalette.TextPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = TimerPalette.SurfaceElevated,
            title = { Text("기록 삭제", color = TimerPalette.TextPrimary) },
            text = {
                Text(
                    text = "${target.dateKey} ${target.timeLabel} (${target.mode}) 기록을 삭제할까요?",
                    color = TimerPalette.TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(target.id)
                        deleteTarget = null
                    }
                ) {
                    Text("삭제", color = TimerPalette.DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("취소", color = TimerPalette.TextSecondary)
                }
            }
        )
    }
}

@Composable
fun SettingsScreen(
    appSettings: AppSettings,
    onBack: () -> Unit,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onOpenHistory: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(title = "설정", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SettingsCard {
                Text(
                    text = "알림",
                    style = MaterialTheme.typography.labelMedium,
                    color = TimerPalette.Orange
                )
                Spacer(modifier = Modifier.height(8.dp))
                ToggleRow(
                    label = "사운드 알림",
                    subtitle = "카운트다운·전환·완료 비프음 (합성음)",
                    checked = appSettings.soundEnabled,
                    onCheckedChange = { on -> onUpdate { it.copy(soundEnabled = on) } }
                )
                Spacer(modifier = Modifier.height(8.dp))
                ToggleRow(
                    label = "진동 알림",
                    subtitle = "타이머 이벤트 햅틱 피드백",
                    checked = appSettings.vibrateEnabled,
                    onCheckedChange = { on -> onUpdate { it.copy(vibrateEnabled = on) } }
                )
            }

            SettingsCard {
                Text(
                    text = "데이터",
                    style = MaterialTheme.typography.labelMedium,
                    color = TimerPalette.Orange
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenHistory,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, TimerPalette.Outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TimerPalette.TextPrimary)
                ) {
                    Text("운동 기록 관리", style = MaterialTheme.typography.titleMedium)
                }
            }

            SettingsCard {
                Text(
                    text = "앱 정보",
                    style = MaterialTheme.typography.labelMedium,
                    color = TimerPalette.Orange
                )
                Spacer(modifier = Modifier.height(10.dp))
                InfoRow("앱 이름", "8R Hi Timer (8R하이타이머)")
                Spacer(modifier = Modifier.height(6.dp))
                InfoRow("버전", BuildConfig.VERSION_NAME)
                Spacer(modifier = Modifier.height(6.dp))
                InfoRow("패키지 ID", BuildConfig.APPLICATION_ID)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "이 앱은 완전 오프라인으로 동작하며 인터넷 권한을 사용하지 않습니다. 광고·분석 SDK를 포함하지 않으며 모든 설정과 기록은 기기 로컬에만 저장됩니다.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TimerPalette.TextMuted
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TimerPalette.TextMuted)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, color = TimerPalette.TextPrimary)
    }
}
