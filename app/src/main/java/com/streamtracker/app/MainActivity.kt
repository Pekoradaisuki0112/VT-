package com.streamtracker.app

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var web: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Defaults.seed(this)
        Notifier.ensureChannels(this)

        window.statusBarColor = 0xFF1E1E2E.toInt()
        window.navigationBarColor = 0xFF1E1E2E.toInt()

        web = WebView(this)
        web.setBackgroundColor(0xFF1E1E2E.toInt())
        setContentView(web)

        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        }
        web.addJavascriptInterface(Bridge(), "Android")
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val u = request.url
                if (u.scheme == "http" || u.scheme == "https") {
                    openExternal(u.toString())
                    return true
                }
                return false
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onJsAlert(view: WebView, url: String, message: String, result: JsResult): Boolean {
                AlertDialog.Builder(this@MainActivity).setMessage(message)
                    .setPositiveButton(android.R.string.ok) { _, _ -> result.confirm() }
                    .setOnCancelListener { result.cancel() }.show()
                return true
            }

            override fun onJsConfirm(view: WebView, url: String, message: String, result: JsResult): Boolean {
                AlertDialog.Builder(this@MainActivity).setMessage(message)
                    .setPositiveButton(android.R.string.ok) { _, _ -> result.confirm() }
                    .setNegativeButton(android.R.string.cancel) { _, _ -> result.cancel() }
                    .setOnCancelListener { result.cancel() }.show()
                return true
            }
        }
        web.loadUrl("file:///android_asset/popup.html")

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        Scheduler.scheduleNext(this)
        MonitorService.start(this)
        askBatteryOptimization()
    }

    private fun askBatteryOptimization() {
        try {
            val pm = getSystemService(POWER_SERVICE) as android.os.PowerManager
            val sp = getSharedPreferences("prefs", MODE_PRIVATE)
            if (!pm.isIgnoringBatteryOptimizations(packageName) && !sp.getBoolean("battery_asked", false)) {
                sp.edit().putBoolean("battery_asked", true).apply()
                startActivity(
                    Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                        .setData(Uri.parse("package:$packageName"))
                )
            }
        } catch (e: Exception) {
        }
    }

    override fun onResume() {
        super.onResume()
        Store.listener = { json ->
            runOnUiThread {
                web.evaluateJavascript(
                    "window.__storageChanged&&window.__storageChanged(" + JSONObject.quote(json) + ")", null
                )
            }
        }
        web.evaluateJavascript("typeof loadData==='function'&&loadData()", null)
    }

    override fun onPause() {
        Store.listener = null
        super.onPause()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    private fun openExternal(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
        }
    }

    private fun callJs(code: String) = runOnUiThread { web.evaluateJavascript(code, null) }

    inner class Bridge {
        @JavascriptInterface
        fun storageGet(keysJson: String): String {
            val keys = JSONArray(keysJson)
            val sb = StringBuilder("{")
            var first = true
            for (i in 0 until keys.length()) {
                val k = keys.getString(i)
                val raw = Store.getRaw(this@MainActivity, k) ?: continue
                if (!first) sb.append(',')
                first = false
                sb.append(JSONObject.quote(k)).append(':').append(raw)
            }
            return sb.append('}').toString()
        }

        @JavascriptInterface
        fun storageSet(json: String) {
            val o = JSONObject(json)
            val it = o.keys()
            var settingsChanged = false
            while (it.hasNext()) {
                val k = it.next()
                Store.putRaw(this@MainActivity, k, o.getString(k))
                if (k == "settings") settingsChanged = true
            }
            if (settingsChanged) {
                Scheduler.scheduleNext(this@MainActivity)
                thread {
                    try {
                        WidgetUpdater.update(this@MainActivity)
                    } catch (e: Exception) {
                    }
                }
            }
        }

        @JavascriptInterface
        fun openUrl(url: String) = runOnUiThread { openExternal(url) }

        @JavascriptInterface
        fun checkNow(mode: String) {
            runOnUiThread {
                try {
                    ContextCompat.startForegroundService(
                        this@MainActivity,
                        Intent(this@MainActivity, CheckService::class.java).putExtra("mode", mode)
                    )
                } catch (e: Exception) {
                }
            }
        }

        @JavascriptInterface
        fun httpGet(id: Int, url: String, headersJson: String) {
            thread {
                var status = 0
                var body = ""
                var err = ""
                try {
                    val h = JSONObject(headersJson)
                    val map = HashMap<String, String>()
                    val it = h.keys()
                    while (it.hasNext()) {
                        val k = it.next()
                        map[k] = h.optString(k)
                    }
                    val r = Http.request(url, headers = map)
                    status = r.code
                    body = r.body
                } catch (e: Exception) {
                    err = e.message ?: "network error"
                }
                callJs(
                    "window.__fetchDone($id,$status," + JSONObject.quote(body) + "," + JSONObject.quote(err) + ")"
                )
            }
        }
    }
}
