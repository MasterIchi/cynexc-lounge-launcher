package com.cynexc.lounge

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.util.Base64
import android.view.View
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

/**
 * cynexc Lounge — a WebView-hosted Android TV home launcher.
 *
 * The whole UI lives in assets/index.html. This Activity just hosts it full-screen
 * and exposes a tiny "Launcher" bridge so the page can list and open the real apps
 * installed on the device.
 */
class MainActivity : Activity() {

    private lateinit var web: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        web = WebView(this)
        web.setBackgroundColor(0xFF0B0F14.toInt())
        with(web.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            // Map the web viewport 1:1 to the device so the fluid CSS (100vw/100dvh)
            // fills the screen instead of being zoomed/letterboxed.
            loadWithOverviewMode = false
            useWideViewPort = false
            mediaPlaybackRequiresUserGesture = false
            cacheMode = android.webkit.WebSettings.LOAD_DEFAULT
        }
        web.addJavascriptInterface(LauncherBridge(), "Launcher")
        web.loadUrl("file:///android_asset/index.html")
        setContentView(web)
        goImmersive()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) goImmersive()
    }

    private fun goImmersive() {
        @Suppress("DEPRECATION")
        web.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )
    }

    /** A home launcher should stay put on Back rather than exit to a black screen. */
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { /* consume: this IS home */ }

    inner class LauncherBridge {

        /** JSON array of launchable apps: [{pkg, name, icon(base64 data-uri)}, ...]. */
        @JavascriptInterface
        fun listApps(): String {
            val pm = packageManager
            val seen = HashSet<String>()
            val out = JSONArray()

            // Prefer TV (leanback) launchers; fall back to regular launchers.
            val intents = listOf(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            )
            for (intent in intents) {
                @Suppress("DEPRECATION")
                val resolved = pm.queryIntentActivities(intent, 0)
                for (ri in resolved) {
                    val pkg = ri.activityInfo?.packageName ?: continue
                    if (pkg == packageName) continue          // don't list ourselves
                    if (!seen.add(pkg)) continue               // de-dupe across both queries
                    val label = ri.loadLabel(pm)?.toString() ?: pkg
                    val icon = try { drawableToDataUri(ri.loadIcon(pm)) } catch (e: Exception) { null }
                    val o = JSONObject()
                    o.put("pkg", pkg)
                    o.put("name", label)
                    if (icon != null) o.put("icon", icon)
                    out.put(o)
                }
            }

            // A Settings entry so the user can always reach system settings.
            if (seen.add("__settings__")) {
                val o = JSONObject()
                o.put("pkg", "__settings__")
                o.put("name", "Settings")
                out.put(o)
            }
            return out.toString()
        }

        /** Launch an installed app (or open system Settings). */
        @JavascriptInterface
        fun launch(pkg: String?) {
            if (pkg.isNullOrEmpty()) return
            runOnUiThread {
                try {
                    if (pkg == "__settings__") {
                        startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        return@runOnUiThread
                    }
                    val intent = pm2LaunchIntent(pkg)
                    if (intent != null) {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(intent)
                    }
                } catch (e: Exception) { /* app may have been uninstalled; ignore */ }
            }
        }

        private fun pm2LaunchIntent(pkg: String): Intent? {
            val pm = packageManager
            return pm.getLeanbackLaunchIntentForPackage(pkg)
                ?: pm.getLaunchIntentForPackage(pkg)
        }

        private fun drawableToDataUri(d: Drawable): String {
            val w = if (d.intrinsicWidth > 0) minOf(d.intrinsicWidth, 96) else 96
            val h = if (d.intrinsicHeight > 0) minOf(d.intrinsicHeight, 96) else 96
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            d.setBounds(0, 0, w, h)
            d.draw(canvas)
            val baos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.PNG, 100, baos)
            bmp.recycle()
            val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            return "data:image/png;base64,$b64"
        }
    }
}
