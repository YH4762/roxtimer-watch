package com.younghwan.eightrhitimer.phone.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younghwan.eightrhitimer.phone.R
import com.younghwan.eightrhitimer.phone.core.HiitLimits
import com.younghwan.eightrhitimer.phone.core.HiitSettings
import com.younghwan.eightrhitimer.phone.core.formatElapsed
import com.younghwan.eightrhitimer.phone.ui.components.ScreenTopBar
import com.younghwan.eightrhitimer.phone.ui.components.SettingsCard
import com.younghwan.eightrhitimer.phone.ui.components.StepperRow
import com.younghwan.eightrhitimer.phone.ui.components.ToggleRow
import com.younghwan.eightrhitimer.phone.ui.theme.TimerPalette

@Composable
fun HiitSetupScreen(
    settings: HiitSettings,
    onBack: () -> Unit,
    onAdjustRounds: (Int) -> Unit,
    onAdjustWork: (Int) -> Unit,
    onAdjustRest: (Int) -> Unit,
    onUpdate: ((HiitSettings) -> HiitSettings) -> Unit,
    onStartHiit: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(title = stringResource(R.string.hiit_setup_title), onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Estimated summary card
            SettingsCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.hiit_estimated_total),
                        style = MaterialTheme.typography.labelMedium,
                        color = TimerPalette.RestCyan
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = formatElapsed(settings.estimatedTotalMs),
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Black,
                        color = TimerPalette.TextPrimary,
                        style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = settings.recordDetail(),
                        style = MaterialTheme.typography.titleMedium,
                        color = TimerPalette.TextSecondary
                    )
                }
            }

            SettingsCard {
                StepperRow(
                    label = stringResource(R.string.hiit_rounds_label),
                    subtitle = stringResource(
                        R.string.hiit_rounds_range,
                        HiitLimits.ROUNDS_MIN,
                        HiitLimits.ROUNDS_MAX
                    ),
                    valueText = "${settings.rounds}R",
                    canDecrement = settings.rounds > HiitLimits.ROUNDS_MIN,
                    canIncrement = settings.rounds < HiitLimits.ROUNDS_MAX,
                    onDecrement = { onAdjustRounds(-1) },
                    onIncrement = { onAdjustRounds(1) }
                )
            }

            SettingsCard {
                StepperRow(
                    label = stringResource(R.string.hiit_work_label),
                    subtitle = stringResource(
                        R.string.hiit_seconds_range,
                        HiitLimits.WORK_MIN,
                        HiitLimits.WORK_MAX
                    ),
                    valueText = "${settings.workSec}s",
                    canDecrement = settings.workSec > HiitLimits.WORK_MIN,
                    canIncrement = settings.workSec < HiitLimits.WORK_MAX,
                    onDecrement = { onAdjustWork(-HiitLimits.WORK_STEP) },
                    onIncrement = { onAdjustWork(HiitLimits.WORK_STEP) }
                )
            }

            SettingsCard {
                StepperRow(
                    label = stringResource(R.string.hiit_rest_label),
                    subtitle = stringResource(
                        R.string.hiit_seconds_range,
                        HiitLimits.REST_MIN,
                        HiitLimits.REST_MAX
                    ),
                    valueText = "${settings.restSec}s",
                    canDecrement = settings.restSec > HiitLimits.REST_MIN,
                    canIncrement = settings.restSec < HiitLimits.REST_MAX,
                    onDecrement = { onAdjustRest(-HiitLimits.REST_STEP) },
                    onIncrement = { onAdjustRest(HiitLimits.REST_STEP) }
                )
            }

            SettingsCard {
                ToggleRow(
                    label = stringResource(R.string.hiit_countdown_label),
                    subtitle = stringResource(R.string.hiit_countdown_hint),
                    checked = settings.countdownEnabled,
                    onCheckedChange = { on -> onUpdate { it.copy(countdownEnabled = on) } }
                )
                Spacer(modifier = Modifier.height(8.dp))
                ToggleRow(
                    label = stringResource(R.string.label_vibration_alert),
                    subtitle = stringResource(R.string.hiit_vibration_hint),
                    checked = settings.vibrateEnabled,
                    onCheckedChange = { on -> onUpdate { it.copy(vibrateEnabled = on) } }
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = TimerPalette.Background
        ) {
            Button(
                onClick = onStartHiit,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .height(60.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TimerPalette.RestCyan,
                    contentColor = TimerPalette.Background
                )
            ) {
                Text(
                    text = stringResource(R.string.hiit_start_button, settings.shortLabel()),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}
