package com.younghwan.eightrhitimer.phone.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younghwan.eightrhitimer.phone.R
import com.younghwan.eightrhitimer.phone.ui.theme.TimerPalette
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun ScreenTopBar(
    title: String,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = TimerPalette.TextPrimary
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = TimerPalette.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke()
    }
}

@Composable
fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = TimerPalette.Surface,
        border = BorderStroke(1.dp, TimerPalette.Outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
fun StepperRow(
    label: String,
    valueText: String,
    subtitle: String? = null,
    canDecrement: Boolean,
    canIncrement: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = TimerPalette.TextPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TimerPalette.TextMuted
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (canDecrement) TimerPalette.SurfaceElevated else TimerPalette.Background)
                    .border(1.dp, TimerPalette.Outline, CircleShape)
                    .clickable(enabled = canDecrement, onClick = onDecrement),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "−",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (canDecrement) TimerPalette.TextPrimary else TimerPalette.TextMuted
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleLarge,
                color = TimerPalette.Orange,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(84.dp)
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (canIncrement) TimerPalette.SurfaceElevated else TimerPalette.Background)
                    .border(1.dp, TimerPalette.Outline, CircleShape)
                    .clickable(enabled = canIncrement, onClick = onIncrement),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.cd_increase),
                    tint = if (canIncrement) TimerPalette.TextPrimary else TimerPalette.TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun ToggleRow(
    label: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = TimerPalette.TextPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TimerPalette.TextMuted
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TimerPalette.Background,
                checkedTrackColor = TimerPalette.Orange,
                uncheckedThumbColor = TimerPalette.TextSecondary,
                uncheckedTrackColor = TimerPalette.SurfaceElevated,
                uncheckedBorderColor = TimerPalette.Outline
            )
        )
    }
}

@Composable
fun SlideToActButton(
    label: String,
    accentColor: Color = TimerPalette.Orange,
    modifier: Modifier = Modifier,
    onConfirmed: () -> Unit
) {
    val thumbSizeDp = 56.dp
    val trackHeightDp = 64.dp
    val paddingDp = 4.dp
    var dragPx by remember { mutableFloatStateOf(0f) }
    var triggered by remember { mutableStateOf(false) }

    LaunchedEffect(label) {
        dragPx = 0f
        triggered = false
    }

    val animatedOffset by animateFloatAsState(targetValue = dragPx, label = "slideThumb")

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(trackHeightDp)
            .clip(RoundedCornerShape(32.dp))
            .background(TimerPalette.SurfaceElevated)
            .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(32.dp))
            .padding(paddingDp),
        contentAlignment = Alignment.CenterStart
    ) {
        val density = LocalDensity.current
        val maxDragPx = with(density) { (maxWidth - thumbSizeDp).toPx() }.coerceAtLeast(1f)

        Text(
            text = "$label  →",
            style = MaterialTheme.typography.titleLarge,
            color = accentColor.copy(alpha = (1f - (animatedOffset / maxDragPx) * 0.7f).coerceIn(0.25f, 1f)),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = thumbSizeDp / 2)
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                .size(thumbSizeDp)
                .clip(CircleShape)
                .background(accentColor)
                .pointerInput(label, maxDragPx) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (!triggered && dragPx >= maxDragPx * 0.78f) {
                                triggered = true
                                dragPx = maxDragPx
                                onConfirmed()
                                dragPx = 0f
                                triggered = false
                            } else {
                                dragPx = 0f
                            }
                        },
                        onDragCancel = {
                            dragPx = 0f
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            dragPx = (dragPx + dragAmount).coerceIn(0f, maxDragPx)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (triggered) Icons.Default.Check else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = label,
                tint = TimerPalette.Background,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
fun DoubleTapActionButton(
    label: String,
    armedLabel: String = stringResource(R.string.action_tap_again),
    containerColor: Color = TimerPalette.DangerSoft,
    contentColor: Color = TimerPalette.DangerRed,
    borderColor: Color = TimerPalette.DangerRed,
    windowMs: Long = 2000L,
    modifier: Modifier = Modifier,
    outlined: Boolean = true,
    onConfirmed: () -> Unit
) {
    var armed by remember { mutableStateOf(false) }

    LaunchedEffect(armed) {
        if (armed) {
            delay(windowMs)
            armed = false
        }
    }

    val handleClick = {
        if (armed) {
            armed = false
            onConfirmed()
        } else {
            armed = true
        }
    }

    if (outlined) {
        OutlinedButton(
            onClick = handleClick,
            modifier = modifier.height(56.dp),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(if (armed) 2.dp else 1.dp, borderColor),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = if (armed) borderColor.copy(alpha = 0.28f) else containerColor,
                contentColor = if (armed) TimerPalette.TextPrimary else contentColor
            )
        ) {
            Text(
                text = if (armed) armedLabel else label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    } else {
        Button(
            onClick = handleClick,
            modifier = modifier.height(60.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (armed) TimerPalette.GoYellow else containerColor,
                contentColor = TimerPalette.Background
            )
        ) {
            Text(
                text = if (armed) armedLabel else label,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
fun CountdownOverlay(
    modeTitle: String,
    secondsLeft: Int,
    showGo: Boolean,
    onSkipNow: () -> Unit
) {
    val accent = if (showGo) TimerPalette.GoYellow else TimerPalette.Orange
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TimerPalette.Background)
            .clickable { onSkipNow() }
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = modeTitle,
                style = MaterialTheme.typography.labelMedium,
                color = TimerPalette.TextSecondary
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = if (showGo) "GO!" else secondsLeft.coerceAtLeast(1).toString(),
                fontSize = if (showGo) 92.sp else 136.sp,
                fontWeight = FontWeight.Black,
                color = accent
            )
            Spacer(modifier = Modifier.height(28.dp))
            OutlinedButton(
                onClick = onSkipNow,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, TimerPalette.Outline),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TimerPalette.TextPrimary)
            ) {
                Text(
                    text = stringResource(R.string.action_tap_to_start_now),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}
