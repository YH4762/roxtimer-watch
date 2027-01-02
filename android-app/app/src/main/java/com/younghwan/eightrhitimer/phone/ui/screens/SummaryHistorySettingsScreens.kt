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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younghwan.eightrhitimer.phone.BuildConfig
import com.younghwan.eightrhitimer.phone.R
import com.younghwan.eightrhitimer.phone.core.AppSettings
import com.younghwan.eightrhitimer.phone.core.MAX_HISTORY_RECORDS
import com.younghwan.eightrhitimer.phone.core.SummaryData
import com.younghwan.eightrhitimer.phone.core.SummaryKind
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
                val titleRes = when (summary.kind) {
                    SummaryKind.RACE -> if (summary.completed) R.string.summary_race_complete else R.string.summary_race_stopped
                    SummaryKind.HIIT -> if (summary.completed) R.string.summary_hiit_complete else R.string.summary_hiit_stopped
                }
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (summary.completed) TimerPalette.TextPrimary else TimerPalette.GoYellow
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
                    Text(
                        stringResource(R.string.summary_column_segment),
                        style = MaterialTheme.typography.labelMedium,
                        color = TimerPalette.TextMuted,
                        modifier = Modifier.weight(1f)
                    )
                    Text("LAP", style = MaterialTheme.typography.labelMedium, color = TimerPalette.TextMuted, modifier = Modifier.width(68.dp))
                    Text("TOTAL", style = MaterialTheme.typography.labelMedium, color = TimerPalette.TextMuted, modifier = Modifier.width(68.dp))
                }
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = TimerPalette.Outline)
                Spacer(modifier = Modifier.height(6.dp))

                if (summary.laps.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            stringResource(R.string.summary_laps_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TimerPalette.TextMuted
                        )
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
                Text(
                    stringResource(R.string.summary_view_history),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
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
                Text(
                    stringResource(R.string.summary_go_home),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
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
            title = stringResource(R.string.history_title, records.size, MAX_HISTORY_RECORDS),
            onBack = onBack
        )

        if (records.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.history_empty),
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
                                            text = if (record.completed) {
                                                "${record.mode} · ${record.timeLabel}"
                                            } else {
                                                "${record.mode} · ${record.timeLabel} · ${stringResource(R.string.history_badge_stopped)}"
                                            },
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
                                            contentDescription = stringResource(R.string.cd_delete_record),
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
            title = { Text(stringResource(R.string.history_delete_title), color = TimerPalette.TextPrimary) },
            text = {
                Text(
                    text = stringResource(
                        R.string.history_delete_message,
                        target.dateKey,
                        target.timeLabel,
                        target.mode
                    ),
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
                    Text(stringResource(R.string.action_delete), color = TimerPalette.DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(stringResource(R.string.action_cancel), color = TimerPalette.TextSecondary)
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
        ScreenTopBar(title = stringResource(R.string.settings_title), onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SettingsCard {
                Text(
                    text = stringResource(R.string.settings_section_alerts),
                    style = MaterialTheme.typography.labelMedium,
                    color = TimerPalette.Orange
                )
                Spacer(modifier = Modifier.height(8.dp))
                ToggleRow(
                    label = stringResource(R.string.settings_sound_label),
                    subtitle = stringResource(R.string.settings_sound_hint),
                    checked = appSettings.soundEnabled,
                    onCheckedChange = { on -> onUpdate { it.copy(soundEnabled = on) } }
                )
                Spacer(modifier = Modifier.height(8.dp))
                ToggleRow(
                    label = stringResource(R.string.label_vibration_alert),
                    subtitle = stringResource(R.string.settings_vibration_hint),
                    checked = appSettings.vibrateEnabled,
                    onCheckedChange = { on -> onUpdate { it.copy(vibrateEnabled = on) } }
                )
            }

            SettingsCard {
                Text(
                    text = stringResource(R.string.settings_section_data),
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
                    Text(stringResource(R.string.settings_manage_history), style = MaterialTheme.typography.titleMedium)
                }
            }

            SettingsCard {
                Text(
                    text = stringResource(R.string.settings_section_about),
                    style = MaterialTheme.typography.labelMedium,
                    color = TimerPalette.Orange
                )
                Spacer(modifier = Modifier.height(10.dp))
                InfoRow(
                    stringResource(R.string.settings_info_app_name_label),
                    stringResource(R.string.settings_info_app_name_value)
                )
                Spacer(modifier = Modifier.height(6.dp))
                InfoRow(stringResource(R.string.settings_info_version_label), BuildConfig.VERSION_NAME)
                Spacer(modifier = Modifier.height(6.dp))
                InfoRow(stringResource(R.string.settings_info_package_label), BuildConfig.APPLICATION_ID)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.settings_offline_notice),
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
