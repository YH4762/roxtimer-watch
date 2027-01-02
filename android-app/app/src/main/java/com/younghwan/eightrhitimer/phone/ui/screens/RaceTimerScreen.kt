package com.younghwan.eightrhitimer.phone.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younghwan.eightrhitimer.phone.R
import com.younghwan.eightrhitimer.phone.core.GuardMode
import com.younghwan.eightrhitimer.phone.core.RaceSnapshot
import com.younghwan.eightrhitimer.phone.core.TimerPhase
import com.younghwan.eightrhitimer.phone.core.formatElapsed
import com.younghwan.eightrhitimer.phone.ui.components.CountdownOverlay
import com.younghwan.eightrhitimer.phone.ui.components.DoubleTapActionButton
import com.younghwan.eightrhitimer.phone.ui.components.SlideToActButton
import com.younghwan.eightrhitimer.phone.ui.theme.TimerPalette

@Composable
fun RaceTimerScreen(
    snapshot: RaceSnapshot,
    guardMode: GuardMode,
    modeLabel: String,
    onSkipCountdown: () -> Unit,
    onNextStage: () -> Unit,
    onTogglePause: () -> Unit,
    onStopEarly: () -> Unit
) {
    if (snapshot.phase == TimerPhase.COUNTDOWN) {
        CountdownOverlay(
            modeTitle = "$modeLabel · ${snapshot.currentStage.name}",
            secondsLeft = snapshot.countdownSec,
            showGo = snapshot.showGo,
            onSkipNow = onSkipCountdown
        )
        return
    }

    val isPaused = snapshot.phase == TimerPhase.PAUSED
    val primaryLabel = if (snapshot.isLastStage) "FINISH" else "NEXT"
    val progress = ((snapshot.stageIndex + 1).toFloat() / snapshot.totalStages.coerceAtLeast(1)).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top status header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(TimerPalette.OrangeSoft)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = modeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = TimerPalette.Orange
                )
            }
            Text(
                text = "STAGE ${snapshot.stageIndex + 1} / ${snapshot.totalStages}",
                style = MaterialTheme.typography.titleMedium,
                color = TimerPalette.TextSecondary
            )
            if (isPaused) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(TimerPalette.GoYellow.copy(alpha = 0.2f))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "PAUSED",
                        style = MaterialTheme.typography.labelMedium,
                        color = TimerPalette.GoYellow
                    )
                }
            }
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = TimerPalette.Orange,
            trackColor = TimerPalette.SurfaceElevated
        )

        // Current stage banner
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = TimerPalette.Surface,
            border = BorderStroke(1.dp, if (isPaused) TimerPalette.GoYellow else TimerPalette.Outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "#${snapshot.currentStage.number}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TimerPalette.Orange
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = snapshot.currentStage.name,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black,
                    color = TimerPalette.TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (snapshot.nextStageName.isNotBlank()) {
                        "NEXT: ${snapshot.nextStageName}"
                    } else {
                        stringResource(R.string.race_last_stage)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TimerPalette.TextMuted
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = formatElapsed(snapshot.stageElapsedMs),
                    fontSize = 66.sp,
                    fontWeight = FontWeight.Black,
                    color = if (isPaused) TimerPalette.GoYellow else TimerPalette.TextPrimary,
                    style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
                )
                Text(
                    text = "STAGE TIME",
                    style = MaterialTheme.typography.labelMedium,
                    color = TimerPalette.TextMuted
                )
            }
        }

        // TOTAL & LAST LAP row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricTile(
                label = "TOTAL",
                value = formatElapsed(snapshot.totalElapsedMs),
                accent = TimerPalette.Orange,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "LAST LAP",
                value = if (snapshot.laps.isNotEmpty()) formatElapsed(snapshot.lastLapMs) else "--:--",
                accent = TimerPalette.TextPrimary,
                modifier = Modifier.weight(1f)
            )
        }

        // Recent laps list
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(16.dp),
            color = TimerPalette.Surface,
            border = BorderStroke(1.dp, TimerPalette.Outline)
        ) {
            if (snapshot.laps.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.race_laps_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TimerPalette.TextMuted
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(snapshot.laps.reversed()) { lap ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${lap.stage} ${lap.name}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TimerPalette.TextSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = formatElapsed(lap.lapMs),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    color = TimerPalette.Orange
                                )
                                Text(
                                    text = formatElapsed(lap.totalMs),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    color = TimerPalette.TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        // Primary NEXT / FINISH action honoring guard mode
        if (!isPaused) {
            when (guardMode) {
                GuardMode.SLIDE_ALL -> SlideToActButton(
                    label = primaryLabel,
                    accentColor = if (snapshot.isLastStage) TimerPalette.SuccessGreen else TimerPalette.Orange,
                    onConfirmed = onNextStage
                )
                GuardMode.DOUBLE_TAP -> DoubleTapActionButton(
                    label = stringResource(R.string.race_next_double_tap, primaryLabel),
                    armedLabel = stringResource(R.string.race_next_double_tap_armed, primaryLabel),
                    containerColor = if (snapshot.isLastStage) TimerPalette.SuccessGreen else TimerPalette.Orange,
                    contentColor = TimerPalette.Background,
                    outlined = false,
                    modifier = Modifier.fillMaxWidth(),
                    onConfirmed = onNextStage
                )
                GuardMode.SINGLE_TAP -> Button(
                    onClick = onNextStage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (snapshot.isLastStage) TimerPalette.SuccessGreen else TimerPalette.Orange,
                        contentColor = TimerPalette.Background
                    )
                ) {
                    Text(
                        text = primaryLabel,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        // Secondary controls: Pause/Resume & Double-tap STOP
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onTogglePause,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (isPaused) TimerPalette.Orange else TimerPalette.Outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (isPaused) TimerPalette.OrangeSoft else TimerPalette.Surface,
                    contentColor = TimerPalette.TextPrimary
                )
            ) {
                if (isPaused) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_pause),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(if (isPaused) R.string.action_resume else R.string.action_pause),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            DoubleTapActionButton(
                label = "STOP (x2)",
                armedLabel = stringResource(R.string.action_stop_confirm),
                modifier = Modifier.weight(1f),
                onConfirmed = onStopEarly
            )
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = TimerPalette.Surface,
        border = BorderStroke(1.dp, TimerPalette.Outline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TimerPalette.TextMuted
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum")
            )
        }
    }
}
