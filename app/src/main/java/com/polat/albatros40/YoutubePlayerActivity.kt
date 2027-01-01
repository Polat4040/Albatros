package com.polat.albatros40

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowInsets
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.graphics.Color
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import java.net.URLEncoder
import java.util.Locale

/** YouTube playback through the official embedded player. */
class YoutubePlayerActivity : Activity() {
    private lateinit var web: WebView
    private lateinit var address: EditText
    private lateinit var repeatButton: Button
    private lateinit var captionsButton: Button
    private lateinit var speedButton: Button
    private lateinit var timerButton: Button
    private lateinit var qualityButton: Button
    private lateinit var status: TextView
    private var repeatEnabled = false
    private var captionsEnabled = false
    private var speedIndex = 0
    private var qualityMode = "auto"
    private var musicMode = false
    private val qualityModes = arrayOf("auto", "hd1080", "hd720", "large", "medium", "small")
    private val qualityLabels = arrayOf("Otomatik", "1080p", "720p", "480p", "360p", "240p")
    private val speeds = floatArrayOf(1f, 1.25f, 1.5f, 1.75f, 2f)
    private val handler = Handler(Looper.getMainLooper())
    private var timerDeadline = 0L
    private val timerTick = object : Runnable {
        override fun run() {
            val remaining = timerDeadline - System.currentTimeMillis()
            if (timerDeadline <= 0L) return
            if (remaining <= 0L) {
                timerDeadline = 0L
                getSharedPreferences("youtube_player_settings", MODE_PRIVATE)
                    .edit().remove("sleep_timer_deadline").apply()
                web.evaluateJavascript("if(window.player){player.pauseVideo();}", null)
                timerButton.text = "UYKU ZAMANLAYICI"
                status.text = "Uyku zamanlayıcısı oynatmayı durdurdu."
                return
            }
            val mins = (remaining + 59_999L) / 60_000L
            timerButton.text = "UYKU: ${mins} DK"
            handler.postDelayed(this, 15_000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val preferences = getSharedPreferences("youtube_player_settings", MODE_PRIVATE)
        musicMode = intent.getBooleanExtra(EXTRA_MUSIC_MODE, false)
        repeatEnabled = preferences.getBoolean("repeat_enabled", false)
        captionsEnabled = preferences.getBoolean("captions_enabled", false)
        speedIndex = preferences.getInt("speed_index", 0).coerceIn(0, speeds.lastIndex)
        qualityMode = preferences.getString("quality_mode", "auto")
            ?.takeIf { it in qualityModes } ?: "auto"
        window.statusBarColor = Color.rgb(10, 31, 55)
        window.navigationBarColor = Color.rgb(10, 31, 55)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundColor(Color.rgb(10, 31, 55))
        }
        // Keep the title, player and bottom controls clear of system bars,
        // including Android 15 devices that enforce edge-to-edge layout.
        val baseLeft = root.paddingLeft
        val baseTop = root.paddingTop
        val baseRight = root.paddingRight
        val baseBottom = root.paddingBottom
        root.setOnApplyWindowInsetsListener { view, insets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bars = insets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                view.setPadding(
                    baseLeft + bars.left,
                    baseTop + bars.top,
                    baseRight + bars.right,
                    baseBottom + bars.bottom
                )
            }
            insets
        }
        val heading = TextView(this).apply {
            text = if (musicMode) "ALBATROS • YOUTUBE MÜZİK" else "ALBATROS • YOUTUBE"
            textSize = 19f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(4, 8, 4, 12)
        }
        val searchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        address = EditText(this).apply {
            hint = "YouTube bağlantısı veya arama"
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            setBackgroundColor(Color.rgb(28, 48, 70))
        }
        val go = Button(this).apply {
            text = "ARA / AÇ"
            setOnClickListener { openInput(address.text.toString()) }
        }
        searchRow.addView(address, LinearLayout.LayoutParams(0, 52, 1f))
        searchRow.addView(go)
        status = TextView(this).apply {
            text = "YouTube'da video ara veya video bağlantısı yapıştır."
            setTextColor(Color.LTGRAY)
            textSize = 12f
            setPadding(4, 6, 4, 6)
        }
        web = WebView(this)
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.mediaPlaybackRequiresUserGesture = true
        web.settings.allowFileAccess = false
        web.settings.allowContentAccess = false
        web.settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
        web.webChromeClient = WebChromeClient()
        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String) {
                super.onPageFinished(view, url)
                if (url.contains("youtube.com")) status.text = "YouTube hazır."
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: android.webkit.WebResourceError
            ) {
                super.onReceivedError(view, request, error)
                if (request.isForMainFrame) {
                    status.text = "YouTube yüklenemedi. İnternet bağlantını kontrol edip tekrar dene."
                }
            }

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val uri = request.url
                val host = uri.host?.lowercase(Locale.ROOT).orEmpty()
                if (host == "youtube.com" || host.endsWith(".youtube.com") || host == "youtu.be") {
                    val id = videoId(uri.toString())
                    if (id != null) {
                        playVideo(id)
                        return true
                    }
                }
                return host != "youtube.com" && !host.endsWith(".youtube.com") && host != "youtu.be"
            }
        }
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val play = Button(this).apply {
            text = "OYNAT / DURAKLAT"
            setOnClickListener {
                web.evaluateJavascript("if(window.player){if(player.getPlayerState()===1){player.pauseVideo();}else{player.playVideo();}}", null)
            }
        }
        speedButton = Button(this).apply {
            text = "HIZ: ${speeds[speedIndex]}x"
            setOnClickListener {
                speedIndex = (speedIndex + 1) % speeds.size
                preferences.edit().putInt("speed_index", speedIndex).apply()
                val speed = speeds[speedIndex]
                text = "HIZ: ${speed}x"
                web.evaluateJavascript("window.albatrosSpeed=$speed;if(window.player){player.setPlaybackRate(window.albatrosSpeed);}", null)
            }
        }
        repeatButton = Button(this).apply {
            text = if (repeatEnabled) "TEKRAR: AÇIK" else "TEKRAR: KAPALI"
            setOnClickListener {
                repeatEnabled = !repeatEnabled
                preferences.edit().putBoolean("repeat_enabled", repeatEnabled).apply()
                text = if (repeatEnabled) "TEKRAR: AÇIK" else "TEKRAR: KAPALI"
                web.evaluateJavascript("window.albatrosRepeat=$repeatEnabled;", null)
            }
        }
        controls.addView(play, LinearLayout.LayoutParams(0, -2, 1f))
        controls.addView(speedButton, LinearLayout.LayoutParams(0, -2, 1f))
        controls.addView(repeatButton, LinearLayout.LayoutParams(0, -2, 1f))
        val seekControls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val seekBack = Button(this).apply {
            text = "−10 SN"
            setOnClickListener {
                web.evaluateJavascript("if(window.player){player.seekTo(Math.max(0,player.getCurrentTime()-10),true);}", null)
            }
        }
        val seekForward = Button(this).apply {
            text = "+10 SN"
            setOnClickListener {
                web.evaluateJavascript("if(window.player){var d=player.getDuration();player.seekTo(Math.min(d,player.getCurrentTime()+10),true);}", null)
            }
        }
        seekControls.addView(seekBack, LinearLayout.LayoutParams(0, -2, 1f))
        seekControls.addView(seekForward, LinearLayout.LayoutParams(0, -2, 1f))
        val extras = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        captionsButton = Button(this).apply {
            text = if (captionsEnabled) "ALTYAZI: TÜRKÇE" else "ALTYAZI: KAPALI"
            setOnClickListener {
                captionsEnabled = !captionsEnabled
                preferences.edit().putBoolean("captions_enabled", captionsEnabled).apply()
                text = if (captionsEnabled) "ALTYAZI: TÜRKÇE" else "ALTYAZI: KAPALI"
                val js = if (captionsEnabled) {
                    "if(window.player){player.loadModule('captions');player.setOption('captions','track',{languageCode:'tr'});}"
                } else {
                    "if(window.player){player.unloadModule('captions');}"
                }
                web.evaluateJavascript(js, null)
            }
        }
        qualityButton = Button(this).apply {
            text = "KALİTE: ${qualityLabels[qualityModes.indexOf(qualityMode)]}"
            setOnClickListener { showQualityOptions() }
        }
        timerButton = Button(this).apply {
            text = "UYKU ZAMANLAYICI"
            setOnClickListener { showTimerOptions() }
        }
        extras.addView(captionsButton, LinearLayout.LayoutParams(0, -2, 1f))
        extras.addView(qualityButton, LinearLayout.LayoutParams(0, -2, 1f))
        extras.addView(timerButton, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(heading)
        root.addView(searchRow)
        root.addView(status)
        root.addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(controls)
        root.addView(seekControls)
        root.addView(extras)
        setContentView(root)
        timerDeadline = preferences.getLong("sleep_timer_deadline", 0L)
        if (timerDeadline > System.currentTimeMillis()) {
            timerTick.run()
        } else if (timerDeadline != 0L) {
            timerDeadline = 0L
            preferences.edit().remove("sleep_timer_deadline").apply()
        }
        openInput(intent.getStringExtra(EXTRA_VIDEO_URL) ?: if (musicMode) "https://music.youtube.com/" else "https://m.youtube.com/")
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun openInput(raw: String) {
        val value = raw.trim()
        if (value.isEmpty()) return
        val id = videoId(value)
        if (id != null) {
            playVideo(id)
            return
        }
        val parsed = runCatching { android.net.Uri.parse(value) }.getOrNull()
        val host = parsed?.host?.lowercase(Locale.ROOT).orEmpty()
        if (host == "youtube.com" || host == "www.youtube.com" ||
            host == "m.youtube.com" || host == "music.youtube.com" || host == "youtu.be") {
            val homeUrl = if (musicMode) "https://music.youtube.com/" else "https://m.youtube.com/"
            web.loadUrl(homeUrl)
            status.text = if (musicMode) "YouTube Müzik açılıyor." else "YouTube açılıyor."
            return
        }
        val query = URLEncoder.encode(value, "UTF-8")
        if (musicMode) web.loadUrl("https://music.youtube.com/search?q=$query")
        else web.loadUrl("https://m.youtube.com/results?search_query=$query")
        status.text = if (musicMode) "YouTube Müzik'te aranıyor…" else "YouTube arama sonuçları yükleniyor…"
    }

    private fun videoId(raw: String): String? = YouTubeUrlPolicy.videoId(raw)

    private fun playVideo(id: String) {
        status.text = "YouTube gömülü oynatıcı yükleniyor…"
        val html = """
            <!doctype html><html><head><meta name="viewport" content="width=device-width, initial-scale=1">
            <style>html,body,#player{margin:0;width:100%;height:100%;background:#000;overflow:hidden}</style>
            </head><body><div id="player"></div>
            <script>
            var tag=document.createElement('script');tag.src='https://www.youtube.com/iframe_api';
            document.head.appendChild(tag);
            var player;window.albatrosRepeat=$repeatEnabled;window.albatrosCaptions=$captionsEnabled;window.albatrosSpeed=${speeds[speedIndex]};window.albatrosQuality='$qualityMode';
            function onYouTubeIframeAPIReady(){
              player=new YT.Player('player',{width:'100%',height:'100%',videoId:'$id',
                playerVars:{playsinline:1,controls:1,rel:0,enablejsapi:1},
                events:{onReady:function(){
                  player.setPlaybackRate(window.albatrosSpeed);
                  if(window.albatrosQuality!=='auto'){player.setPlaybackQuality(window.albatrosQuality);}
                  if(window.albatrosCaptions){player.loadModule('captions');player.setOption('captions','track',{languageCode:'tr'});}
                },
                  onStateChange:function(e){if(e.data===0&&window.albatrosRepeat){player.seekTo(0,true);player.playVideo();}}}});
            }
            </script></body></html>
        """.trimIndent()
        web.loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "UTF-8", null)
        address.setText("https://www.youtube.com/watch?v=$id")
    }

    private fun showQualityOptions() {
        val selected = qualityModes.indexOf(qualityMode).coerceAtLeast(0)
        AlertDialog.Builder(this).setTitle("Video kalitesi")
            .setSingleChoiceItems(qualityLabels, selected) { dialog, which ->
                qualityMode = qualityModes[which]
                getSharedPreferences("youtube_player_settings", MODE_PRIVATE)
                    .edit().putString("quality_mode", qualityMode).apply()
                qualityButton.text = "KALİTE: ${qualityLabels[which]}"
                web.evaluateJavascript(
                    if (qualityMode == "auto") "if(window.player){player.setPlaybackQuality('default');}"
                    else "if(window.player){player.setPlaybackQuality('$qualityMode');}", null
                )
                dialog.dismiss()
            }.setNegativeButton("Kapat", null).show()
    }

    private fun showTimerOptions() {
        val labels = arrayOf("15 dakika", "30 dakika", "45 dakika", "60 dakika", "90 dakika", "120 dakika", "Zamanlayıcıyı kapat")
        val values = intArrayOf(15, 30, 45, 60, 90, 120, 0)
        AlertDialog.Builder(this).setTitle("Uyku zamanlayıcısı")
            .setItems(labels) { _, which ->
                handler.removeCallbacks(timerTick)
                if (values[which] == 0) {
                    timerDeadline = 0L
                    getSharedPreferences("youtube_player_settings", MODE_PRIVATE)
                        .edit().remove("sleep_timer_deadline").apply()
                    timerButton.text = "UYKU ZAMANLAYICI"
                } else {
                    timerDeadline = System.currentTimeMillis() + values[which] * 60_000L
                    getSharedPreferences("youtube_player_settings", MODE_PRIVATE)
                        .edit().putLong("sleep_timer_deadline", timerDeadline).apply()
                    timerTick.run()
                }
            }.show()
    }

    override fun onDestroy() {
        handler.removeCallbacks(timerTick)
        if (::web.isInitialized) {
            web.stopLoading()
            web.destroy()
        }
        super.onDestroy()
    }

    companion object {
        const val EXTRA_VIDEO_URL = "com.polat.albatros40.extra.YOUTUBE_URL"
        const val EXTRA_MUSIC_MODE = "com.polat.albatros40.extra.YOUTUBE_MUSIC_MODE"
    }
}
