package com.younghwan.eightrhitimer.phone

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.younghwan.eightrhitimer.phone.ui.AppScreen
import com.younghwan.eightrhitimer.phone.ui.TimerViewModel
import com.younghwan.eightrhitimer.phone.ui.screens.HiitSetupScreen
import com.younghwan.eightrhitimer.phone.ui.screens.HiitTimerScreen
import com.younghwan.eightrhitimer.phone.ui.screens.HistoryScreen
import com.younghwan.eightrhitimer.phone.ui.screens.HomeScreen
import com.younghwan.eightrhitimer.phone.ui.screens.RaceSetupScreen
import com.younghwan.eightrhitimer.phone.ui.screens.RaceTimerScreen
import com.younghwan.eightrhitimer.phone.ui.screens.SettingsScreen
import com.younghwan.eightrhitimer.phone.ui.screens.SummaryScreen
import com.younghwan.eightrhitimer.phone.ui.theme.EightRHiTimerTheme
import com.younghwan.eightrhitimer.phone.ui.theme.TimerPalette

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EightRHiTimerTheme {
                val vm: TimerViewModel = viewModel()
                val state by vm.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(state.keepScreenOn) {
                    if (state.keepScreenOn) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }

                BackHandler(enabled = state.screen != AppScreen.Home) {
                    vm.navigateBack()
                }

                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding(),
                    color = TimerPalette.Background
                ) {
                    when (state.screen) {
                        AppScreen.Home -> HomeScreen(
                            raceSettings = state.raceSettings,
                            hiitSettings = state.hiitSettings,
                            latestRecord = state.history.firstOrNull(),
                            onOpenRaceSetup = { vm.navigate(AppScreen.RaceSetup) },
                            onOpenHiitSetup = { vm.navigate(AppScreen.HiitSetup) },
                            onOpenHistory = { vm.navigate(AppScreen.History) },
                            onOpenSettings = { vm.navigate(AppScreen.Settings) }
                        )

                        AppScreen.RaceSetup -> RaceSetupScreen(
                            settings = state.raceSettings,
                            onBack = { vm.navigateBack() },
                            onUpdate = vm::updateRaceSettings,
                            onToggleStation = vm::toggleRaceStation,
                            onStartRace = { vm.startRace() }
                        )

                        AppScreen.RaceTimer -> state.raceSnapshot?.let { snapshot ->
                            RaceTimerScreen(
                                snapshot = snapshot,
                                guardMode = state.raceSettings.guardMode,
                                modeLabel = state.raceSettings.mode.label,
                                onSkipCountdown = { vm.skipRaceCountdown() },
                                onNextStage = { vm.nextRaceStage() },
                                onTogglePause = { vm.toggleRacePause() },
                                onStopEarly = { vm.stopRaceEarly() }
                            )
                        }

                        AppScreen.HiitSetup -> HiitSetupScreen(
                            settings = state.hiitSettings,
                            onBack = { vm.navigateBack() },
                            onAdjustRounds = vm::adjustHiitRounds,
                            onAdjustWork = vm::adjustHiitWork,
                            onAdjustRest = vm::adjustHiitRest,
                            onUpdate = vm::updateHiitSettings,
                            onStartHiit = { vm.startHiit() }
                        )

                        AppScreen.HiitTimer -> state.hiitSnapshot?.let { snapshot ->
                            HiitTimerScreen(
                                snapshot = snapshot,
                                onSkipCountdown = { vm.skipHiitCountdown() },
                                onTogglePause = { vm.toggleHiitPause() },
                                onSkipPhase = { vm.skipHiitPhase() },
                                onStopEarly = { vm.stopHiitEarly() }
                            )
                        }

                        AppScreen.Summary -> state.summary?.let { summary ->
                            SummaryScreen(
                                summary = summary,
                                onHome = { vm.navigate(AppScreen.Home) },
                                onOpenHistory = { vm.navigate(AppScreen.History) }
                            )
                        }

                        AppScreen.History -> HistoryScreen(
                            records = state.history,
                            onBack = { vm.navigateBack() },
                            onDelete = vm::deleteHistoryRecord
                        )

                        AppScreen.Settings -> SettingsScreen(
                            appSettings = state.appSettings,
                            onBack = { vm.navigateBack() },
                            onUpdate = vm::updateAppSettings,
                            onOpenHistory = { vm.navigate(AppScreen.History) }
                        )
                    }
                }
            }
        }
    }
}
