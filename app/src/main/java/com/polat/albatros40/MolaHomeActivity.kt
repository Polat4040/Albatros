package com.polat.albatros40

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.os.Build
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.TextClock
import android.widget.Toast

/** Albatros branded home screen. Responsive dark dashboard with a Turkish-flag hero. */
class MolaHomeActivity : Activity() {
    private val bg = Color.rgb(3, 9, 20)
    private val panel = Color.rgb(10, 25, 45)
    private val white = Color.rgb(246, 250, 255)
    private val cyan = Color.rgb(0, 196, 255)
    private val muted = Color.rgb(161, 184, 207)
    private fun dp(v: Int) = (v * resources.displayMetrics.density + 0.5f).toInt()
    private val screenPrefs by lazy { getSharedPreferences("albatros_screen_layout", MODE_PRIVATE) }

    private fun showScreenLayoutSettings() {
        val options = arrayOf("Otomatik", "Normal", "Geniş")
        val keys = arrayOf("auto", "normal", "wide")
        val current = screenPrefs.getString("mode", "auto") ?: "auto"
        val selected = keys.indexOf(current).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle("Ekran yerleşimi")
            .setSingleChoiceItems(options, selected) { dialog, which ->
                screenPrefs.edit().putString("mode", keys[which]).apply()
                dialog.dismiss()
                recreate()
            }
            .setNegativeButton("Kapat", null)
            .show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val requestedMode = screenPrefs.getString("mode", "auto") ?: "auto"
        val screenWidthDp = resources.configuration.screenWidthDp
        val landscape = resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        // Never force three cramped columns on a phone-sized display.
        val columns = when (requestedMode) {
            "normal" -> if (screenWidthDp >= 600) 3 else 2
            "wide" -> if (screenWidthDp >= 600) 4 else 2
            else -> if (screenWidthDp >= 720) 4 else if (screenWidthDp >= 480) 3 else 2
        }
        val wideLayout = landscape && screenWidthDp >= 600
        val horizontalPadding = when (requestedMode) {
            "normal" -> 18
            "wide" -> 10
            else -> if (screenWidthDp < 400) 12 else 18
        }
        val heroHeight = if (wideLayout) 150 else 170
        val shortcutHeight = if (wideLayout) 72 else 80
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(horizontalPadding), dp(8), dp(horizontalPadding), dp(8))
        }


        // Respect system bars so the fixed bottom menu is never hidden behind Android navigation.
        root.setOnApplyWindowInsetsListener { view, insets ->
            val topInset: Int
            val bottomInset: Int
            if (Build.VERSION.SDK_INT >= 30) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars())
                topInset = bars.top
                bottomInset = bars.bottom
            } else {
                @Suppress("DEPRECATION")
                run {
                    topInset = insets.systemWindowInsetTop
                    bottomInset = insets.systemWindowInsetBottom
                }
            }
            view.setPadding(dp(horizontalPadding), topInset + dp(8), dp(horizontalPadding), bottomInset + dp(8))
            insets
        }

        // Brand header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val crest = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(8, 63, 105), Color.rgb(3, 17, 38))).apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(2), cyan)
            }
            elevation = dp(5).toFloat()
        }
        crest.addView(label("🦅", 36f, Color.rgb(255, 222, 155), true), LinearLayout.LayoutParams(dp(38), dp(38)))
        header.addView(crest, LinearLayout.LayoutParams(dp(46), dp(46)))
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        brand.addView(label("ALBATROS", 25f, white, true))
        brand.addView(label("MEDYA MERKEZİ", 11f, cyan, true).apply { letterSpacing = .24f })
        header.addView(brand, LinearLayout.LayoutParams(0, -1, 1f))
        val live = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = pill(Color.rgb(8, 24, 42), Color.rgb(0, 130, 190), 14)
            setPadding(dp(12), dp(5), dp(12), dp(5))
        }
        val clock = TextClock(this).apply {
            format24Hour = "HH:mm"
            format12Hour = "h:mm a"
            timeZone = java.util.TimeZone.getDefault().id
            textSize = 21f
            setTextColor(white)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER
            setFormat12Hour("h:mm a")
        }
        val date = TextClock(this).apply {
            format24Hour = "EEE, d MMM"
            format12Hour = "EEE, d MMM"
            timeZone = java.util.TimeZone.getDefault().id
            textSize = 10f
            setTextColor(cyan)
            gravity = Gravity.CENTER
        }
        live.addView(clock)
        live.addView(date)
        header.addView(live)
        val screenSettings = label("⚙", 23f, cyan, true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(8), 0, dp(2), 0)
            setOnClickListener { showScreenLayoutSettings() }
        }
        header.addView(screenSettings, LinearLayout.LayoutParams(dp(34), dp(42)))
        root.addView(header, LinearLayout.LayoutParams(-1, dp(54)))

        val scroll = ScrollView(this).apply {
            isFillViewport = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        // Full-width cinematic hero above a single row of large media tiles.
        val body = LinearLayout(this).apply { orientation = if (wideLayout) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL }
        val heroColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val cardsColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // Cinematic eagle-and-flag hero artwork, drawn natively so it scales on every screen.
        val hero = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setStroke(dp(2), Color.rgb(0, 170, 245))
            }
            clipToOutline = true
            elevation = dp(7).toFloat()
        }
        hero.addView(CinematicHeroArtView(), FrameLayout.LayoutParams(-1, -1))
        val welcome = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(5), dp(5), dp(5))
        }
        welcome.addView(label("İYİ GÜNLER", 11f, white, true))
        welcome.addView(label("Albatros", 30f, white, true).apply {
            setShadowLayer(dp(16).toFloat(), 0f, 0f, Color.rgb(0, 155, 255))
        })
        welcome.addView(label("Birlikte daha güzel…", 11f, white, false).apply {
            typeface = Typeface.create("cursive", Typeface.ITALIC)
            setShadowLayer(dp(6).toFloat(), 0f, 1f, Color.BLACK)
        })
        hero.addView(welcome, FrameLayout.LayoutParams(-1, -1))
        heroColumn.addView(hero, LinearLayout.LayoutParams(-1, dp(heroHeight)).apply { topMargin = dp(8) })

        val section = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(12), 0, dp(6))
        }
        section.addView(View(this).apply { background = pill(cyan, cyan, 5) },
            LinearLayout.LayoutParams(dp(3), dp(18)))
        section.addView(label("HIZLI ERİŞİM", 15f, white, true).apply {
            setPadding(dp(10), 0, 0, 0)
            letterSpacing = .08f
        })
        section.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        section.addView(label("Favori özellikleriniz", 10f, muted, false))
        cardsColumn.addView(section)

        val entries = listOf(
            Triple("▣", "TV", "Canlı kanallar"),
            Triple("♫", "RADYO", "Müzik ve yayınlar"),
            Triple("▶", "YOUTUBE", "Video dünyası"),
            Triple("▤", "TELEFON", "Ekran yansıtma"),
            Triple("⌖", "HARİTA", "Yol tarifi"),
            Triple("♫", "MÜZİK", "Ses arşivin")
        )
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        entries.chunked(columns).forEachIndexed { rowIndex, items ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            items.forEachIndexed { index, item ->
                row.addView(shortcut(item.first, item.second, item.third, rowIndex * columns + index),
                    LinearLayout.LayoutParams(0, dp(shortcutHeight), 1f).apply {
                        if (index > 0) leftMargin = dp(5)
                    })
            }
            repeat((columns - items.size).coerceAtLeast(0)) {
                row.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f).apply {
                    leftMargin = dp(9)
                })
            }
            grid.addView(row, LinearLayout.LayoutParams(-1, dp(shortcutHeight)).apply {
                if (rowIndex > 0) topMargin = dp(5)
            })
        }
        cardsColumn.addView(grid, LinearLayout.LayoutParams(-1, -2))

        if (wideLayout) {
            body.addView(heroColumn, LinearLayout.LayoutParams(0, -2, 1.05f))
            body.addView(cardsColumn, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(12) })
        } else {
            body.addView(heroColumn, LinearLayout.LayoutParams(-1, -2))
            body.addView(cardsColumn, LinearLayout.LayoutParams(-1, -2))
        }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        // Floating navigation dock: distinct active tab, luminous upper edge and larger touch targets.
        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.rgb(13, 35, 59), Color.rgb(4, 12, 27))).apply {
                cornerRadius = dp(22).toFloat()
                setStroke(dp(1), Color.rgb(0, 130, 190))
            }
            elevation = dp(12).toFloat()
            setPadding(dp(2), dp(2), dp(2), dp(2))
        }
        val navs = listOf("⌂" to "ANASAYFA", "🎙" to "SES", "▣" to "TV", "▶" to "YOUTUBE", "♫" to "RADYO")
        navs.forEachIndexed { index, pair ->
            val selected = index == 0
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = if (selected) GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(Color.rgb(0, 104, 158), Color.rgb(7, 48, 82))).apply {
                    cornerRadius = dp(16).toFloat()
                    setStroke(dp(1), Color.rgb(0, 205, 255))
                } else null
                setPadding(dp(3), dp(4), dp(3), dp(4))
                setOnClickListener {
                    when (index) {
                        0 -> Unit
                        1 -> openMain(voice = true)
                        2 -> openAlbatrosMedia(false)
                        3 -> openAlbatrosYouTube(false)
                        4 -> openAlbatrosMedia(true)
                    }
                }
            }
            val icon = label(pair.first, if (selected) 24f else 21f,
                if (selected) Color.WHITE else Color.rgb(135, 170, 202), true).apply {
                gravity = Gravity.CENTER
                setShadowLayer(if (selected) dp(12).toFloat() else 0f, 0f, 0f, cyan)
            }
            cell.addView(icon, LinearLayout.LayoutParams(-1, dp(23)))
            cell.addView(label(pair.second, 9f,
                if (selected) Color.WHITE else Color.rgb(135, 170, 202), true).apply {
                gravity = Gravity.CENTER
                letterSpacing = .04f
            }, LinearLayout.LayoutParams(-1, dp(12)))
            bottom.addView(cell, LinearLayout.LayoutParams(0, dp(48), 1f))
        }
        root.addView(bottom, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(6) })

        val footer = label("—  İYİ GÜNLER ALBATROS  —", 10f, muted, true).apply {
            gravity = Gravity.CENTER
            letterSpacing = .12f
        }
        root.addView(footer, LinearLayout.LayoutParams(-1, dp(18)))
        setContentView(root)
        root.requestApplyInsets()
    }

    private fun actionPill(symbol: String, title: String, primary: Boolean, action: () -> Unit): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(if (primary) Color.rgb(0, 91, 145) else Color.rgb(5, 13, 29))
                cornerRadius = dp(28).toFloat()
                setStroke(dp(if (primary) 3 else 1), if (primary) cyan else Color.rgb(115, 145, 185))
            }
            elevation = if (primary) dp(6).toFloat() else 0f
            addView(label(symbol, 25f, white, true))
            addView(label(title, 12f, white, true).apply { setPadding(dp(9), 0, 0, 0) })
            setOnClickListener { action() }
        }

    private fun shortcut(symbol: String, title: String, subtitle: String, index: Int): View {
        val accents = listOf(Color.rgb(0, 210, 255), Color.rgb(65, 155, 255), Color.rgb(255, 65, 75),
            Color.rgb(0, 190, 255), Color.rgb(30, 145, 245), Color.rgb(120, 155, 255),
            Color.rgb(0, 210, 255), Color.rgb(65, 155, 255))
        val accent = accents[index]
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(7), dp(5), dp(6), dp(5))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.argb(190, Color.red(accent), Color.green(accent), Color.blue(accent)),
                    Color.rgb(5, 43, 73),
                    Color.rgb(3, 13, 31)
                )).apply {
                cornerRadius = dp(22).toFloat()
                setStroke(dp(2), accent)
            }
            elevation = dp(9).toFloat()
            setOnClickListener {
                when (index) {
                    0 -> openAlbatrosMedia(false) // Albatros player-first TV screen
                    1 -> openAlbatrosMedia(true) // Albatros player-first radio screen
                    2 -> openAlbatrosYouTube(false) // Albatros YouTube
                    3 -> openScreenMirroring() // Screen mirroring
                    4 -> startActivity(Intent(this@MolaHomeActivity, MapActivity::class.java)) // Map
                    5 -> openAlbatrosYouTube(true) // Albatros YouTube Music
                }
            }
            val iconBadge = FrameLayout(this@MolaHomeActivity).apply {
                background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    intArrayOf(Color.argb(48, Color.red(accent), Color.green(accent), Color.blue(accent)), Color.rgb(5, 23, 42))).apply {
                    shape = GradientDrawable.OVAL
                    setStroke(dp(1), Color.argb(190, Color.red(accent), Color.green(accent), Color.blue(accent)))
                }
                addView(label(symbol, 22f, accent, true), FrameLayout.LayoutParams(-1, -1).apply {
                    gravity = Gravity.CENTER
                })
            }
            val iconSize = if (resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) 42 else 46
            addView(iconBadge, LinearLayout.LayoutParams(dp(iconSize), dp(iconSize)))
            val labels = LinearLayout(this@MolaHomeActivity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
            }
            labels.addView(label(title, 13f, white, true).apply {
                setShadowLayer(dp(5).toFloat(), 0f, 0f, accent)
            })
            labels.addView(label(subtitle, 10f, Color.rgb(205, 222, 239), false).apply {
                setPadding(0, dp(3), 0, 0)
            })
            addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        }
    }

    private fun openAlbatrosMedia(radio: Boolean) {
        startActivity(Intent(this, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_MEDIA_SCREEN, true)
            putExtra(MainActivity.EXTRA_OPEN_RADIO_MODE, radio)
        })
    }
    private fun openManOs(screen: String) {
        try {
            startActivity(Intent().setClassName(packageName, "tr.hizli.tv.MainActivity").putExtra("mode", screen))
        } catch (_: Exception) {
            Toast.makeText(this, "Medya motoru henüz yüklenemedi.", Toast.LENGTH_LONG).show()
        }
    }

    private fun openAlbatrosYouTube(music: Boolean) {
        startActivity(Intent(this, YoutubePlayerActivity::class.java)
            .putExtra(YoutubePlayerActivity.EXTRA_MUSIC_MODE, music))
    }

    private fun openScreenMirroring() {
        try { startActivity(Intent(Settings.ACTION_CAST_SETTINGS)) }
        catch (_: Exception) { Toast.makeText(this, "Ekran yansıtma ayarları açılamadı.", Toast.LENGTH_LONG).show() }
    }

    private fun openMain(radio: Boolean = false, media: Boolean = false, voice: Boolean = false) {
        if (voice) {
            startActivity(Intent(this, VoiceAssistantActivity::class.java))
            return
        }
        startActivity(Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(MainActivity.EXTRA_OPEN_RADIO_MODE, radio)
            putExtra(MainActivity.EXTRA_OPEN_MEDIA_SCREEN, media)
        })
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER_VERTICAL
            maxLines = 2
        }

    private fun pill(fill: Int, stroke: Int, radius: Int) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), stroke)
    }

    private inner class CinematicHeroArtView : View(this) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(c: Canvas) {
            super.onDraw(c)
            val w = width.toFloat(); val h = height.toFloat()
            // Deep midnight-blue sky with a subtle Bosphorus glow.
            p.shader = android.graphics.LinearGradient(0f, 0f, w, h,
                intArrayOf(Color.rgb(2, 8, 24), Color.rgb(5, 28, 57), Color.rgb(7, 45, 70)),
                null, android.graphics.Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, h, p); p.shader = null
            // Fine stars and distant city glow.
            for (i in 0..34) {
                val x = ((i * 73) % 997) / 997f * w
                val y = ((i * 41) % 389) / 1000f * h
                p.color = Color.argb(95 + (i % 5) * 24, 205, 225, 255)
                c.drawCircle(x, y, if (i % 4 == 0) dp(1).toFloat() else dp(0.6f.toInt()).toFloat(), p)
            }
            p.shader = android.graphics.RadialGradient(w*.78f, h*.70f, h*.58f,
                intArrayOf(Color.argb(90, 0, 170, 255), Color.argb(28, 0, 105, 190), Color.TRANSPARENT),
                null, android.graphics.Shader.TileMode.CLAMP)
            c.drawCircle(w*.78f, h*.70f, h*.58f, p); p.shader = null
            // Bosphorus water and far shoreline.
            p.color = Color.rgb(5, 24, 43)
            c.drawRect(0f, h*.79f, w, h, p)
            p.color = Color.rgb(12, 39, 61)
            c.drawRect(0f, h*.86f, w, h, p)
            // Istanbul skyline: layered silhouettes and warm window lights.
            val skyline = listOf(
                floatArrayOf(.00f,.70f,.055f,.91f), floatArrayOf(.06f,.64f,.105f,.91f),
                floatArrayOf(.12f,.72f,.16f,.91f), floatArrayOf(.17f,.61f,.225f,.91f),
                floatArrayOf(.23f,.69f,.275f,.91f), floatArrayOf(.29f,.65f,.34f,.91f),
                floatArrayOf(.35f,.73f,.40f,.91f), floatArrayOf(.41f,.62f,.47f,.91f),
                floatArrayOf(.48f,.70f,.53f,.91f), floatArrayOf(.54f,.66f,.59f,.91f),
                floatArrayOf(.60f,.72f,.65f,.91f), floatArrayOf(.66f,.63f,.72f,.91f),
                floatArrayOf(.73f,.71f,.78f,.91f), floatArrayOf(.80f,.66f,.85f,.91f),
                floatArrayOf(.87f,.72f,.92f,.91f), floatArrayOf(.94f,.65f,1f,.91f)
            )
            p.color = Color.rgb(7, 17, 34)
            skyline.forEachIndexed { index, b ->
                c.drawRect(w*b[0], h*b[1], w*b[2], h*b[3], p)
                p.color = Color.rgb(7, 17, 34)
                if (index % 3 == 0) {
                    val cx = w * (b[0] + b[2]) / 2f
                    c.drawRect(cx-dp(2), h*b[1]-dp(5), cx+dp(2), h*b[1], p)
                }
                p.color = Color.rgb(7, 17, 34)
            }
            p.color = Color.argb(185, 255, 190, 92)
            skyline.forEachIndexed { i, b ->
                for (r in 0..2) for (col in 0..1) {
                    val x = w*b[0] + dp(5) + col*dp(9)
                    val y = h*b[1] + dp(8) + r*dp(11)
                    if (x < w*b[2]-dp(2) && y < h*b[3]-dp(3))
                        c.drawRect(x, y, x+dp(2), y+dp(3), p)
                }
            }
            // Illuminated suspension bridge across the Bosphorus.
            p.style = Paint.Style.STROKE
            p.strokeWidth = dp(1).toFloat()
            p.color = Color.rgb(105, 176, 218)
            val bridge = Path().apply {
                moveTo(w*.04f,h*.77f); lineTo(w*.96f,h*.77f)
                moveTo(w*.29f,h*.77f); lineTo(w*.29f,h*.57f)
                moveTo(w*.70f,h*.77f); lineTo(w*.70f,h*.57f)
                moveTo(w*.29f,h*.59f); cubicTo(w*.40f,h*.76f,w*.59f,h*.76f,w*.70f,h*.59f)
            }
            c.drawPath(bridge,p)
            p.style = Paint.Style.FILL
            p.color = Color.rgb(0, 195, 255)
            for (i in 0..24) c.drawCircle(w*(.05f+i*.0375f), h*.765f, dp(1).toFloat(), p)
            // Soft reflections on the dark water.
            p.color = Color.argb(65, 0, 177, 255)
            for (i in 0..12) {
                val x = w*(.18f+i*.052f)
                c.drawRoundRect(x, h*(.88f+(i%3)*.025f), x+w*.025f, h*(.89f+(i%3)*.025f), dp(2).toFloat(), dp(2).toFloat(), p)
            }
            // Animated Turkish flag: a continuous cloth wave, not a static ribbon.
            val phase = (android.os.SystemClock.uptimeMillis() % 3600L) / 3600f * (Math.PI * 2.0).toFloat()
            val flagLeft = w * .60f
            val flagRight = w * .985f
            val flagTop = h * .07f
            val flagBottom = h * .77f
            fun wave(x: Float): Float = kotlin.math.sin((x / w * 3.2f) + phase) * h * .028f
            val flag = Path()
            for (i in 0..28) {
                val x = flagLeft + (flagRight - flagLeft) * i / 28f
                val y = flagTop + wave(x)
                if (i == 0) flag.moveTo(x, y) else flag.lineTo(x, y)
            }
            for (i in 28 downTo 0) {
                val x = flagLeft + (flagRight - flagLeft) * i / 28f
                flag.lineTo(x, flagBottom + wave(x) + h * .025f)
            }
            flag.close()
            p.color = Color.rgb(205, 15, 38)
            c.drawPath(flag, p)
            // Fine highlight and shadow folds follow the moving fabric.
            p.style = Paint.Style.STROKE
            p.strokeWidth = dp(1.5f.toInt()).toFloat()
            p.color = Color.argb(95, 255, 170, 175)
            for (fold in 0..2) {
                val path = Path()
                for (i in 0..20) {
                    val x = flagLeft + (flagRight - flagLeft) * i / 20f
                    val y = flagTop + h * (.16f + fold * .22f) + wave(x) * (1f + fold * .15f)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                c.drawPath(path, p)
            }
            p.style = Paint.Style.FILL
            // Crescent and star ride the same wave as the cloth.
            val fx = w * .79f
            val fy = h * .40f + wave(fx)
            val r = h * .145f
            p.color = Color.WHITE
            c.drawCircle(fx, fy, r, p)
            p.color = Color.rgb(205, 15, 38)
            c.drawCircle(fx + r * .34f, fy - r * .04f, r * .80f, p)
            val star = Path()
            for (i in 0 until 10) {
                val rr = if (i % 2 == 0) r * .62f else r * .27f
                val a = Math.toRadians(-90.0 + i * 36.0)
                val x = fx + r * 1.35f + kotlin.math.cos(a).toFloat() * rr
                val y = fy + kotlin.math.sin(a).toFloat() * rr
                if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
            }
            star.close()
            p.color = Color.WHITE
            c.drawPath(star, p)
            postInvalidateOnAnimation()
            // Detailed soaring eagle emblem: layered wings, feather cuts, body and hooked head.
            val ink = Color.rgb(104, 145, 184)
            // Soft halo separates the eagle from the night-blue skyline.
            p.shader = android.graphics.RadialGradient(w*.30f, h*.39f, w*.34f,
                intArrayOf(Color.argb(105, 0, 190, 255), Color.argb(34, 0, 120, 220), Color.TRANSPARENT),
                null, android.graphics.Shader.TileMode.CLAMP)
            c.drawCircle(w*.30f, h*.39f, w*.34f, p)
            p.shader = null
            p.color = Color.argb(120, 0, 0, 0)
            c.drawOval(w*.075f,h*.49f,w*.49f,h*.66f,p)
            // Metallic feather gradient: crisp at phone density and large head-unit resolutions.
            p.shader = android.graphics.LinearGradient(0f, h*.12f, w*.52f, h*.62f,
                intArrayOf(Color.rgb(220, 235, 250), Color.rgb(104, 145, 184), Color.rgb(35, 65, 96)),
                null, android.graphics.Shader.TileMode.CLAMP)
            p.color = ink
            val leftWing = Path().apply {
                moveTo(w*.045f,h*.39f)
                cubicTo(w*.105f,h*.17f,w*.205f,h*.12f,w*.365f,h*.335f)
                cubicTo(w*.295f,h*.305f,w*.235f,h*.325f,w*.185f,h*.405f)
                lineTo(w*.145f,h*.515f); lineTo(w*.132f,h*.435f)
                lineTo(w*.092f,h*.505f); lineTo(w*.105f,h*.405f)
                close()
            }
            c.drawPath(leftWing,p)
            val rightWing = Path().apply {
                moveTo(w*.345f,h*.34f)
                cubicTo(w*.405f,h*.245f,w*.475f,h*.235f,w*.535f,h*.285f)
                lineTo(w*.465f,h*.365f); lineTo(w*.515f,h*.355f)
                lineTo(w*.445f,h*.415f); lineTo(w*.475f,h*.425f)
                lineTo(w*.385f,h*.465f); close()
            }
            c.drawPath(rightWing,p)
            // Individual feather tips create a recognizable layered wing silhouette.
            for (i in 0..5) {
                val x = w*(.105f + i*.043f)
                val feather = Path().apply {
                    moveTo(x,h*(.29f+i*.012f))
                    cubicTo(x+w*.025f,h*.34f,x+w*.018f,h*.405f,x-w*.012f,h*(.49f+i*.006f))
                    lineTo(x+w*.012f,h*(.405f+i*.008f))
                    close()
                }
                c.drawPath(feather,p)
            }
            val body = Path().apply {
                moveTo(w*.265f,h*.365f)
                cubicTo(w*.31f,h*.325f,w*.385f,h*.34f,w*.415f,h*.405f)
                cubicTo(w*.395f,h*.49f,w*.335f,h*.535f,w*.275f,h*.495f)
                lineTo(w*.235f,h*.575f); lineTo(w*.245f,h*.475f)
                cubicTo(w*.215f,h*.435f,w*.225f,h*.395f,w*.265f,h*.365f)
                close()
            }
            c.drawPath(body,p)
            // Head, neck and hooked golden beak.
            c.drawOval(w*.365f,h*.315f,w*.445f,h*.405f,p)
            p.shader = null
            c.drawPath(Path().apply {
                moveTo(w*.405f,h*.345f); cubicTo(w*.435f,h*.325f,w*.465f,h*.345f,w*.452f,h*.37f)
                cubicTo(w*.442f,h*.392f,w*.425f,h*.382f,w*.43f,h*.365f); close()
            },p)
            p.color = Color.rgb(244, 190, 65)
            c.drawPath(Path().apply {
                moveTo(w*.442f,h*.35f); lineTo(w*.49f,h*.365f)
                lineTo(w*.452f,h*.39f); lineTo(w*.46f,h*.37f); close()
            },p)
            p.color = Color.rgb(245, 248, 255)
            c.drawCircle(w*.422f,h*.348f,h*.008f,p)
            p.color = ink
            // Tail feathers and talons.
            c.drawPath(Path().apply {
                moveTo(w*.275f,h*.49f); lineTo(w*.235f,h*.64f)
                lineTo(w*.285f,h*.555f); lineTo(w*.31f,h*.635f)
                lineTo(w*.33f,h*.535f); lineTo(w*.36f,h*.61f)
                lineTo(w*.37f,h*.49f); close()
            },p)
            // subtle dark veil under title for legibility
            p.shader=android.graphics.LinearGradient(0f,0f,w*.72f,0f,
                intArrayOf(0x99000A20.toInt(),0x22000A20,Color.TRANSPARENT),null,android.graphics.Shader.TileMode.CLAMP)
            c.drawRect(0f,0f,w*.76f,h,p); p.shader=null
        }
    }

    private inner class TurkishFlagView : View(this) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            val left = dp(7).toFloat()
            val top = dp(8).toFloat()
            val right = w - dp(7)
            val bottom = h - dp(8)
            val flag = GradientDrawable().apply {
                setColor(Color.rgb(205, 25, 43))
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), Color.rgb(255, 115, 125))
            }
            flag.setBounds(left.toInt(), top.toInt(), right.toInt(), bottom.toInt())
            flag.draw(canvas)
            val cx = left + (right-left)*.43f
            val cy = (top+bottom)/2f
            val radius = h*.27f
            paint.color = Color.WHITE
            paint.style = Paint.Style.FILL
            canvas.drawCircle(cx, cy, radius, paint)
            paint.color = Color.rgb(205, 25, 43)
            canvas.drawCircle(cx + radius*.34f, cy-radius*.03f, radius*.79f, paint)
            val sx = cx + radius*1.35f
            val sy = cy
            val outer = radius*.62f
            val inner = outer*.43f
            val path = Path()
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) outer else inner
                val a = Math.toRadians(-90.0 + i*36.0)
                val x = sx + (kotlin.math.cos(a)*r).toFloat()
                val y = sy + (kotlin.math.sin(a)*r).toFloat()
                if (i == 0) path.moveTo(x,y) else path.lineTo(x,y)
            }
            path.close()
            paint.color = Color.WHITE
            canvas.drawPath(path, paint)
        }
    }
}