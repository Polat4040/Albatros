package com.polat.albatros40

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.graphics.Color
import android.widget.Button
import android.widget.FrameLayout
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.HorizontalScrollView
import android.widget.ProgressBar
import android.widget.Toast
import java.io.ByteArrayInputStream
import java.net.URLEncoder

/** Lightweight in-app browser; only web URLs are loaded in the embedded WebView. */
class WebBrowserActivity : Activity() {
    private lateinit var browser: WebView
    private lateinit var address: EditText
    private lateinit var progress: ProgressBar
    private lateinit var adBlockButton: Button
    private var adBlockingEnabled = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val browserPreferences = getSharedPreferences("browser_settings", MODE_PRIVATE)
        adBlockingEnabled = browserPreferences.getBoolean("ad_blocking_enabled", true)
        val navy = Color.rgb(10, 31, 55)
        val white = Color.WHITE
        window.statusBarColor = navy
        window.navigationBarColor = navy
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density + 0.5f).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(6))
            setBackgroundColor(navy)
            clipToPadding = false
        }
        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        address = EditText(this).apply {
            hint = "Adres veya arama yaz"
            setSingleLine(true)
            setTextColor(white)
            setHintTextColor(Color.LTGRAY)
            imeOptions = EditorInfo.IME_ACTION_GO
            setBackgroundColor(Color.rgb(28, 48, 70))
            setPadding(dp(12), 0, dp(12), 0)
            textSize = 16f
            setOnEditorActionListener { _, actionId, event ->
                if (actionId == EditorInfo.IME_ACTION_GO ||
                    (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)) {
                    loadAddress(text.toString())
                    true
                } else false
            }
        }
        val go = Button(this).apply {
            text = "GİT"
            minWidth = dp(64)
            setOnClickListener { loadAddress(address.text.toString()) }
        }
        toolbar.addView(address, LinearLayout.LayoutParams(0, dp(48), 1f))
        toolbar.addView(go)
        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        fun action(label: String, onClick: () -> Unit) = Button(this).apply {
            text = label
            textSize = 12f
            minWidth = dp(82)
            minHeight = dp(44)
            setPadding(dp(8), 0, dp(8), 0)
            setOnClickListener { onClick() }
        }
        actions.addView(action("GERİ") { if (browser.canGoBack()) browser.goBack() })
        actions.addView(action("İLERİ") { if (browser.canGoForward()) browser.goForward() })
        actions.addView(action("YENİLE") { browser.reload() })
        actions.addView(action("YOUTUBE") { browser.loadUrl("https://www.youtube.com") })
        actions.addView(action("ANA SAYFA") { browser.loadUrl("https://www.google.com") })
        adBlockButton = action(if (adBlockingEnabled) "REKLAM ENGELLEME: AÇIK" else "REKLAM ENGELLEME: KAPALI") {
            adBlockingEnabled = !adBlockingEnabled
            browserPreferences.edit().putBoolean("ad_blocking_enabled", adBlockingEnabled).apply()
            adBlockButton.text = if (adBlockingEnabled) "REKLAM ENGELLEME: AÇIK" else "REKLAM ENGELLEME: KAPALI"
            browser.reload()
        }
        actions.addView(adBlockButton)
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            visibility = View.GONE
        }
        browser = WebView(this).apply {
            setBackgroundColor(Color.WHITE)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setSupportMultipleWindows(false)
            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                    if (adBlockingEnabled && !request.isForMainFrame &&
                        BrowserAdBlockPolicy.shouldBlockHost(request.url.host)) {
                        return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                    }
                    return super.shouldInterceptRequest(view, request)
                }
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    return !BrowserUrlPolicy.isAllowed(request.url.toString())
                }
                override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                    address.setText(url)
                    this@WebBrowserActivity.progress.visibility = View.VISIBLE
                }
                override fun onPageFinished(view: WebView, url: String) {
                    address.setText(url)
                    this@WebBrowserActivity.progress.visibility = View.GONE
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView, newProgress: Int) {
                    this@WebBrowserActivity.progress.progress = newProgress
                    this@WebBrowserActivity.progress.visibility = if (newProgress >= 100) View.GONE else View.VISIBLE
                }
            }
        }
        root.addView(toolbar, LinearLayout.LayoutParams(-1, dp(52)))
        val actionScroller = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            isFillViewport = false
            addView(actions, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                dp(52)
            ))
        }
        root.addView(actionScroller, LinearLayout.LayoutParams(-1, dp(52)))
        root.addView(progress, LinearLayout.LayoutParams(-1, dp(3)))
        root.addView(browser, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        val startUrl = intent.getStringExtra(EXTRA_START_URL)
            ?.let { BrowserUrlPolicy.normalize(it) }
            ?: "https://www.google.com"
        browser.loadUrl(startUrl)
    }

    private fun loadAddress(raw: String) {
        val value = raw.trim()
        if (value.isEmpty()) return
        val candidate = if (value.contains(' ') || !value.contains('.')) {
            "https://www.google.com/search?q=" + URLEncoder.encode(value, "UTF-8")
        } else if (value.startsWith("http://", true) || value.startsWith("https://", true)) {
            value
        } else {
            "https://$value"
        }
        val safeUrl = BrowserUrlPolicy.normalize(candidate)
        if (safeUrl == null) {
            Toast.makeText(this, "Yalnızca güvenli biçimli HTTP ve HTTPS adresleri açılabilir.", Toast.LENGTH_SHORT).show()
            return
        }
        browser.loadUrl(safeUrl)
    }

    @Deprecated("Deprecated in Android API")
    override fun onBackPressed() {
        if (::browser.isInitialized && browser.canGoBack()) browser.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        if (::browser.isInitialized) {
            browser.stopLoading()
            browser.webChromeClient = null
            browser.webViewClient = WebViewClient()
            browser.destroy()
        }
        super.onDestroy()
    }

    companion object {
        const val EXTRA_START_URL = "com.polat.albatros40.extra.START_URL"
    }
}
