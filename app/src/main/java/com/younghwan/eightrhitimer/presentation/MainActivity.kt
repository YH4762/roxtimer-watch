package com.younghwan.eightrhitimer.presentation

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.wear.compose.material.MaterialTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // 운동 중 화면 꺼짐 방지
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // 스플래시 종료 후 테마(Theme.DeviceDefault)는 styles.xml의 postSplashScreenTheme이 적용한다.
        window.setBackgroundDrawableResource(android.R.color.black)

        setContent {
            MaterialTheme {
                HiTimerApp()
            }
        }
    }
}

enum class Screen { HOME, RACE, HIIT_SETUP, HIIT_RUN, SUMMARY }

@Composable
fun HiTimerApp() {
    val context = LocalContext.current
    val feedback = remember(context) { WatchFeedback(context) }
    DisposableEffect(feedback) {
        onDispose { feedback.release() }
    }

    var screen by remember { mutableStateOf(Screen.HOME) }
    var soundOn by rememberSaveable { mutableStateOf(true) }
    var settings by remember { mutableStateOf(HiitPrefs.load(context)) }
    var summary by remember { mutableStateOf<SummaryData?>(null) }

    SideEffect { feedback.soundEnabled = soundOn }

    Box(modifier = Modifier.fillMaxSize().background(HiColors.Black)) {
        when (screen) {
            Screen.HOME -> HomeScreen(
                soundOn = soundOn,
                hiitSummary = settings.shortLabel(),
                onToggleSound = { soundOn = !soundOn },
                onStartRace = { screen = Screen.RACE },
                onStartHiit = { screen = Screen.HIIT_RUN },
                onOpenSetup = { screen = Screen.HIIT_SETUP }
            )

            Screen.RACE -> RaceScreen(
                feedback = feedback,
                onExit = { screen = Screen.HOME },
                onFinish = { data ->
                    summary = data
                    screen = Screen.SUMMARY
                }
            )

            Screen.HIIT_SETUP -> HiitSetupScreen(
                settings = settings,
                onChange = { updated ->
                    settings = updated
                    HiitPrefs.save(context, updated)
                },
                onStart = { screen = Screen.HIIT_RUN },
                onBack = { screen = Screen.HOME }
            )

            Screen.HIIT_RUN -> HiitRunScreen(
                settings = settings,
                feedback = feedback,
                onExit = { screen = Screen.HOME },
                onFinish = { data ->
                    summary = data
                    screen = Screen.SUMMARY
                }
            )

            Screen.SUMMARY -> SummaryScreen(
                data = summary,
                feedback = feedback,
                onHome = {
                    summary = null
                    screen = Screen.HOME
                }
            )
        }
    }
}
