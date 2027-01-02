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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younghwan.eightrhitimer.phone.R
import com.younghwan.eightrhitimer.phone.core.HiitSnapshot
import com.younghwan.eightrhitimer.phone.core.PhaseKind
import com.younghwan.eightrhitimer.phone.core.TimerPhase
import com.younghwan.eightrhitimer.phone.core.formatCountdown
import com.younghwan.eightrhitimer.phone.core.formatElapsed
import com.younghwan.eightrhitimer.phone.ui.components.CountdownOverlay
import com.younghwan.eightrhitimer.phone.ui.components.DoubleTapActionButton
import com.younghwan.eightrhitimer.phone.ui.theme.TimerPalette

@Composable
fun HiitTimerScreen(
    snapshot: HiitSnapshot,
    onSkipCountdown: () -> Unit,
    onTogglePause: () -> Unit,
    onSkipPhase: () -> Unit,
    onStopEarly: () -> Unit
) {
    if (snapshot.phase == TimerPhase.COUNTDOWN) {
        CountdownOverlay(
            modeTitle = "HIIT · ${snapshot.totalRounds} ROUNDS",
            secondsLeft = snapshot.countdownSec,
            showGo = snapshot.showGo,
            onSkipNow = onSkipCountdown
        )
        return
    }

    val isPaused = snapshot.phase == TimerPhase.PAUSED
    val isWork = snapshot.currentPhase.kind == PhaseKind.WORK
    val accent = when {
        isPaused -> TimerPalette.GoYellow
        isWork -> TimerPalette.Orange
        else -> TimerPalette.RestCyan
    }
    val phaseProgress = if (snapshot.currentPhase.durationMs > 0L) {
        (snapshot.phaseRemainingMs.toFloat() / snapshot.currentPhase.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val totalProgress = if (snapshot.estimatedTotalMs > 0L) {
        (snapshot.totalElapsedMs.toFloat() / snapshot.estimatedTotalMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top header
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.18f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isPaused) "PAUSED" else snapshot.currentPhase.kind.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                }
                Text(
                    text = "ROUND ${snapshot.currentPhase.round} / ${snapshot.totalRounds}",
                    style = MaterialTheme.typography.titleLarge,
                    color = TimerPalette.TextPrimary
                )
                Text(
                    text = "${snapshot.phaseIndex + 1}/${snapshot.totalPhases}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TimerPalette.TextMuted
                )
            }

            LinearProgressIndicator(
                progress = { totalProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = accent,
                trackColor = TimerPalette.SurfaceElevated
            )
        }

        // Main circular countdown
        Box(
            modifier = Modifier.size(270.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                progress = { phaseProgress },
                modifier = Modifier.fillMaxSize(),
                color = accent,
                trackColor = TimerPalette.SurfaceElevated,
                strokeWidth = 14.dp,
                strokeCap = StrokeCap.Round
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (isWork) "WORK" else "REST",
                    style = MaterialTheme.typography.titleLarge,
                    color = accent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = formatCountdown(snapshot.phaseRemainingMs),
                    fontSize = 68.sp,
                    fontWeight = FontWeight.Black,
                    color = TimerPalette.TextPrimary,
                    style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "NEXT: ${snapshot.nextPhaseLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TimerPalette.TextMuted
                )
            }
        }

        // Total time & controls
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "TOTAL ${formatElapsed(snapshot.totalElapsedMs)} / ${formatElapsed(snapshot.estimatedTotalMs)}",
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = TimerPalette.TextSecondary
            )

            OutlinedButton(
                onClick = onSkipPhase,
                enabled = !isPaused,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, TimerPalette.Outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = TimerPalette.Surface,
                    contentColor = TimerPalette.TextPrimary
                )
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_skip_next),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.hiit_skip_phase),
                    style = MaterialTheme.typography.titleMedium
                )
            }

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
}
