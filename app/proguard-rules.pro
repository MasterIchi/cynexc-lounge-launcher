# Keep the JavaScript bridge methods reachable by WebView.
-keepclassmembers class com.cynexc.lounge.MainActivity$LauncherBridge {
    @android.webkit.JavascriptInterface <methods>;
}
