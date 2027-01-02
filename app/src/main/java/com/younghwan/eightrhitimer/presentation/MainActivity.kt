package com.younghwan.eightrhitimer.presentation

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.wear.compose.material.MaterialTheme
import com.younghwan.eightrhitimer.R
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // 운동 중 화면 꺼짐 방지
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // 스플래시 종료 후 테마(Theme.DeviceDefault)는 styles.xml의 postSplashScreenTheme이 적용한다.
        window.setBackgroundDrawableResource(R.color.splash_bg)

        setContent {
            MaterialTheme {
                HiTimerApp()
            }
        }
    }
}

/** 타이머 실행/요약처럼 십자 페이저 위에 전체 화면으로 덮는 화면 */
enum class RunOverlay { NONE, RACE, HIIT_RUN, SUMMARY }

@Composable
fun HiTimerApp() {
    val context = LocalContext.current
    val feedback = remember(context) { WatchFeedback(context) }
    DisposableEffect(feedback) {
        onDispose { feedback.release() }
    }

    var soundOn by rememberSaveable { mutableStateOf(true) }
    var hiitSettings by remember { mutableStateOf(HiitPrefs.load(context)) }
    var raceSettings by remember { mutableStateOf(RacePrefs.load(context)) }
    var records by remember { mutableStateOf(WorkoutRecordStore.load(context)) }
    var summary by remember { mutableStateOf<SummaryData?>(null) }
    var overlay by remember { mutableStateOf(RunOverlay.NONE) }

    SideEffect {
        feedback.soundEnabled = soundOn
        feedback.vibrateEnabled = raceSettings.vibrateEnabled
    }

    Box(modifier = Modifier.fillMaxSize().background(HiColors.Black)) {
        when (overlay) {
            RunOverlay.NONE -> MainPager(
                soundOn = soundOn,
                hiitSettings = hiitSettings,
                raceSettings = raceSettings,
                records = records,
                onToggleSound = { soundOn = !soundOn },
                onHiitChange = { updated ->
                    hiitSettings = updated
                    HiitPrefs.save(context, updated)
                },
                onRaceChange = { updated ->
                    val normalized = updated.normalized()
                    raceSettings = normalized
                    RacePrefs.save(context, normalized)
                },
                onStartRace = { overlay = RunOverlay.RACE },
                onStartHiit = { overlay = RunOverlay.HIIT_RUN },
                onDeleteRecord = { id -> records = WorkoutRecordStore.delete(context, id) }
            )

            RunOverlay.RACE -> RaceScreen(
                settings = raceSettings,
                feedback = feedback,
                onExit = { overlay = RunOverlay.NONE },
                onFinish = { data ->
                    summary = data
                    overlay = RunOverlay.SUMMARY
                }
            )

            RunOverlay.HIIT_RUN -> HiitRunScreen(
                settings = hiitSettings,
                countdownEnabled = raceSettings.countdownEnabled,
                feedback = feedback,
                onExit = { overlay = RunOverlay.NONE },
                onFinish = { data ->
                    summary = data
                    overlay = RunOverlay.SUMMARY
                }
            )

            RunOverlay.SUMMARY -> SummaryScreen(
                data = summary,
                feedback = feedback,
                onSave = { data ->
                    records = WorkoutRecordStore.add(context, WorkoutRecordStore.recordFromSummary(data))
                },
                onHome = {
                    summary = null
                    overlay = RunOverlay.NONE
                }
            )
        }
    }
}

/**
 * 십자(+) 스와이프 내비게이션
 *  - 가로 3페이지: page 0 = RACE_SETUP(◀) | page 1 = HOME | page 2 = HIIT_SETUP(▶), 초기 페이지 = HOME
 *  - 세로 2행: row 0 = 가로 3페이지 | row 1 = HISTORY, 초기 행 = HOME 행
 *  - 세로 스와이프는 HOME(가로 page 1)일 때만 켜서 설정 화면 스크롤과의 충돌을 막는다.
 */
@Composable
private fun MainPager(
    soundOn: Boolean,
    hiitSettings: HiitSettings,
    raceSettings: RaceSettings,
    records: List<WorkoutRecord>,
    onToggleSound: () -> Unit,
    onHiitChange: (HiitSettings) -> Unit,
    onRaceChange: (RaceSettings) -> Unit,
    onStartRace: () -> Unit,
    onStartHiit: () -> Unit,
    onDeleteRecord: (Long) -> Unit
) {
    val hPager = rememberPagerState(initialPage = 1, pageCount = { 3 })
    val vPager = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val scope = rememberCoroutineScope()

    // ↓ HISTORY에서 BACK → 위 홈 행(row 0)으로 복귀
    BackHandler(enabled = vPager.currentPage == 1) {
        scope.launch { vPager.animateScrollToPage(0) }
    }
    // ← RACE 설정 / HIIT 설정에서 BACK → 가운데 HOME 페이지(page 1)로 복귀
    BackHandler(enabled = vPager.currentPage == 0 && hPager.currentPage != 1) {
        scope.launch { hPager.animateScrollToPage(1) }
    }

    VerticalPager(
        state = vPager,
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = hPager.currentPage == 1
    ) { row ->
        if (row == 0) {
            HorizontalPager(
                state = hPager,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (page) {
                    0 -> RaceSetupPage(
                        settings = raceSettings,
                        onChange = onRaceChange
                    )

                    1 -> HomeScreen(
                        soundOn = soundOn,
                        raceLabel = raceSettings.homeRaceLabel(),
                        hiitSummary = hiitSettings.shortLabel(),
                        onToggleSound = onToggleSound,
                        onStartRace = onStartRace,
                        onStartHiit = onStartHiit,
                        onOpenRaceSetup = { scope.launch { hPager.animateScrollToPage(0) } },
                        onOpenHiitSetup = { scope.launch { hPager.animateScrollToPage(2) } },
                        onOpenHistory = { scope.launch { vPager.animateScrollToPage(1) } }
                    )

                    else -> HiitSetupScreen(
                        settings = hiitSettings,
                        countdownEnabled = raceSettings.countdownEnabled,
                        onChange = onHiitChange,
                        onStart = onStartHiit
                    )
                }
            }
        } else {
            HistoryScreen(
                records = records,
                onDelete = onDeleteRecord,
                onHome = { scope.launch { vPager.animateScrollToPage(0) } }
            )
        }
    }
}
