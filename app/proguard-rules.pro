# Keep WebView JS bridge methods when R8/minify is enabled
-keepclassmembers class com.younghwan.eightrhitimer.presentation.WatchBridge {
    @android.webkit.JavascriptInterface <methods>;
    public *;
}

# Preserve line numbers for crash stack traces
-keepattributes SourceFile,LineNumberTable
