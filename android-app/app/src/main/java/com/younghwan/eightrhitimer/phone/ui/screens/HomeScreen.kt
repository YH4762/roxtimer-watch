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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younghwan.eightrhitimer.phone.R
import com.younghwan.eightrhitimer.phone.core.HiitSettings
import com.younghwan.eightrhitimer.phone.core.RaceSettings
import com.younghwan.eightrhitimer.phone.core.WorkoutRecord
import com.younghwan.eightrhitimer.phone.core.formatElapsed
import com.younghwan.eightrhitimer.phone.ui.theme.TimerPalette

@Composable
fun HomeScreen(
    raceSettings: RaceSettings,
    hiitSettings: HiitSettings,
    latestRecord: WorkoutRecord?,
    onOpenRaceSetup: () -> Unit,
    onOpenHiitSetup: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "8R Hi Timer",
                    style = MaterialTheme.typography.headlineLarge,
                    color = TimerPalette.TextPrimary
                )
                Text(
                    text = "16-Stage Hybrid Race Clock",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TimerPalette.Orange
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(TimerPalette.Surface)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = stringResource(R.string.cd_settings),
                    tint = TimerPalette.TextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // RACE entry card
        ModeEntryCard(
            badge = "RACE",
            title = stringResource(R.string.home_race_title),
            subtitle = raceSettings.homeRaceLabel(),
            accentColor = TimerPalette.Orange,
            containerColor = TimerPalette.Surface,
            highlightBorder = true,
            onClick = onOpenRaceSetup
        )

        // HIIT entry card
        ModeEntryCard(
            badge = "HIIT",
            title = stringResource(R.string.home_hiit_title),
            subtitle = stringResource(
                R.string.home_hiit_subtitle,
                hiitSettings.shortLabel(),
                formatElapsed(hiitSettings.estimatedTotalMs)
            ),
            accentColor = TimerPalette.RestCyan,
            containerColor = TimerPalette.Surface,
            highlightBorder = false,
            onClick = onOpenHiitSetup
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Latest workout summary / History entry
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenHistory),
            shape = RoundedCornerShape(20.dp),
            color = TimerPalette.Surface,
            border = BorderStroke(1.dp, TimerPalette.Outline)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(R.drawable.ic_history),
                            contentDescription = null,
                            tint = TimerPalette.Orange,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.home_recent_workouts),
                            style = MaterialTheme.typography.titleMedium,
                            color = TimerPalette.TextPrimary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.home_view_all),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TimerPalette.TextSecondary
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = TimerPalette.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (latestRecord != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = latestRecord.mode,
                                style = MaterialTheme.typography.labelMedium,
                                color = TimerPalette.Orange
                            )
                            Text(
                                text = "${latestRecord.dateKey} ${latestRecord.timeLabel}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TimerPalette.TextSecondary
                            )
                            if (latestRecord.detail.isNotBlank()) {
                                Text(
                                    text = latestRecord.detail,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TimerPalette.TextMuted
                                )
                            }
                        }
                        Text(
                            text = formatElapsed(latestRecord.totalMs),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TimerPalette.TextPrimary,
                            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum")
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.home_no_records),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TimerPalette.TextMuted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.home_offline_footer),
            style = MaterialTheme.typography.bodyMedium,
            color = TimerPalette.TextMuted,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
private fun ModeEntryCard(
    badge: String,
    title: String,
    subtitle: String,
    accentColor: Color,
    containerColor: Color,
    highlightBorder: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        border = BorderStroke(
            width = if (highlightBorder) 1.5.dp else 1.dp,
            color = if (highlightBorder) accentColor.copy(alpha = 0.7f) else TimerPalette.Outline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.18f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TimerPalette.TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TimerPalette.TextSecondary
                )
            }
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(accentColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = badge,
                    tint = TimerPalette.Background,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}
