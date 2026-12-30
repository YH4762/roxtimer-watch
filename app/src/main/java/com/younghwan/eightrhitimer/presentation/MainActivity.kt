package com.younghwan.eightrhitimer.presentation

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.wear.compose.material.MaterialTheme

private const val WATCH_TIMER_URL = "file:///android_asset/8r_hi_timer_watch.html"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // 운동 중 화면 꺼짐 방지 (Option B에서 AmbientMode + ForegroundService로 전환)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setTheme(android.R.style.Theme_DeviceDefault)

        setContent {
            MaterialTheme {
                WatchTimerWebView(url = WATCH_TIMER_URL)
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WatchTimerWebView(url: String) {
    val context = LocalContext.current
    val bridge = remember(context) { WatchBridge(context) }

    val webView = remember {
        WebView(context).apply {
            setBackgroundColor(Color.BLACK)

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                cacheMode = WebSettings.LOAD_NO_CACHE
                useWideViewPort = true
                loadWithOverviewMode = true
                textZoom = 100
                mediaPlaybackRequiresUserGesture = false
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val target = request?.url?.toString().orEmpty()
                    return target != url
                }
            }
            webChromeClient = WebChromeClient()
            addJavascriptInterface(bridge, "WatchBridge")
            loadUrl(url)
        }
    }

    DisposableEffect(webView) {
        onDispose {
            webView.removeJavascriptInterface("WatchBridge")
            bridge.release()
            webView.destroy()
        }
    }

    AndroidView(
        factory = { webView },
        modifier = Modifier.fillMaxSize()
    )
}

class WatchBridge(private val context: Context) {

    @Volatile
    private var toneGenerator: ToneGenerator? = null

    private fun getVibrator(): Vibrator {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    @JavascriptInterface
    fun vibrate(ms: Long = 140) {
        val safeMs = ms.coerceIn(20L, 1000L)
        val vibrator = getVibrator()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(
                VibrationEffect.createOneShot(safeMs, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(safeMs)
        }
    }

    /**
     * 완료 진동: JS setTimeout 의존 없이 네이티브 파형으로 2회 연속 진동 보장
     */
    @JavascriptInterface
    fun vibrateFinish() {
        val vibrator = getVibrator()
        val timings = longArrayOf(0L, 320L, 130L, 320L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(timings, -1)
        }
    }

    /**
     * 오프라인 비프음 (Web Audio API 실패/제한 시 네이티브 ToneGenerator 대체)
     * kind: "step" | "pause" | "finish"
     */
    @JavascriptInterface
    fun beep(kind: String = "step") {
        try {
            val tg = toneGenerator ?: ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85).also {
                toneGenerator = it
            }
            when (kind) {
                "finish" -> tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 320)
                "pause" -> tg.startTone(ToneGenerator.TONE_PROP_ACK, 120)
                else -> tg.startTone(ToneGenerator.TONE_PROP_BEEP, 140)
            }
        } catch (_: Throwable) {
            // 무음/스피커 미지원 환경에서도 크래시 방지
        }
    }

    /**
     * WebView에서 navigator.clipboard 실패 시 대체용 네이티브 클립보드 복사
     */
    @JavascriptInterface
    fun copyText(text: String): Boolean {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("8R Hi Timer Summary", text)
            clipboard.setPrimaryClip(clip)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun release() {
        try {
            toneGenerator?.release()
        } catch (_: Throwable) {
        } finally {
            toneGenerator = null
        }
    }
}
