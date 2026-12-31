package com.polat.albatros40

import android.app.Activity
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
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Albatros branded home screen. Responsive dark dashboard with a Turkish-flag hero. */
class MolaHomeActivity : Activity() {
    private val bg = Color.rgb(3, 9, 20)
    private val panel = Color.rgb(10, 25, 45)
    private val white = Color.rgb(246, 250, 255)
    private val cyan = Color.rgb(0, 196, 255)
    private val muted = Color.rgb(161, 184, 207)
    private fun dp(v: Int) = (v * resources.displayMetrics.density + 0.5f).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(18), dp(8), dp(18), dp(4))
        }

        // Brand header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val crest = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(12, 49, 79), Color.rgb(7, 23, 43))).apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(1), cyan)
            }
            elevation = dp(5).toFloat()
        }
        crest.addView(label("🦅", 31f, white, true), LinearLayout.LayoutParams(dp(54), dp(54)))
        header.addView(crest, LinearLayout.LayoutParams(dp(60), dp(60)))
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        brand.addView(label("ALBATROS", 25f, white, true))
        brand.addView(label("MEDYA MERKEZİ", 11f, cyan, true).apply { letterSpacing = .24f })
        header.addView(brand, LinearLayout.LayoutParams(0, -1, 1f))
        val live = label("●  SİSTEM HAZIR", 10f, Color.rgb(95, 220, 180), true).apply {
            gravity = Gravity.CENTER
            background = pill(Color.rgb(8, 39, 43), Color.rgb(28, 120, 110), 18)
            setPadding(dp(10), dp(7), dp(10), dp(7))
        }
        header.addView(live)
        root.addView(header, LinearLayout.LayoutParams(-1, dp(66)))

        val scroll = ScrollView(this).apply {
            isFillViewport = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        // Main welcome panel with a custom Turkish flag emblem
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(22), dp(16), dp(22), dp(16))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(12, 37, 65), Color.rgb(13, 30, 52), Color.rgb(61, 17, 30))).apply {
                cornerRadius = dp(24).toFloat()
                setStroke(dp(1), Color.rgb(34, 111, 157))
            }
            elevation = dp(5).toFloat()
        }
        val welcome = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        welcome.addView(label("İYİ GÜNLER", 13f, white, true).apply { letterSpacing = .12f })
        welcome.addView(label("Albatros", 39f, white, true).apply {
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setShadowLayer(dp(9).toFloat(), 0f, 0f, Color.rgb(0, 130, 210))
        })
        welcome.addView(label("Birlikte daha güzel…", 16f, white, false).apply {
            typeface = Typeface.create("cursive", Typeface.ITALIC)
            setPadding(0, dp(4), 0, 0)
        })
        hero.addView(welcome, LinearLayout.LayoutParams(0, -2, 1f))
        hero.addView(TurkishFlagView(), LinearLayout.LayoutParams(dp(126), dp(106)))
        body.addView(hero, LinearLayout.LayoutParams(-1, dp(236)).apply { topMargin = dp(8) })

        val heroActions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        heroActions.addView(actionPill("▶", "Şimdi Oynat", true) { openMain(media = true) }, LinearLayout.LayoutParams(0, dp(54), 1f))
        heroActions.addView(View(this), LinearLayout.LayoutParams(dp(10), 1))
        heroActions.addView(actionPill("◷", "Son İzlenenler", false) { openMain(media = true) }, LinearLayout.LayoutParams(0, dp(54), 1f))
        body.addView(heroActions, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(10) })

        val section = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(15), 0, dp(9))
        }
        section.addView(View(this).apply { background = pill(cyan, cyan, 5) },
            LinearLayout.LayoutParams(dp(4), dp(25)))
        section.addView(label("HIZLI ERİŞİM", 16f, white, true).apply {
            setPadding(dp(10), 0, 0, 0)
            letterSpacing = .08f
        })
        section.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        section.addView(label("Favori özellikleriniz", 10f, muted, false))
        body.addView(section)

        val entries = listOf(
            Triple("▣", "CANLI TV", "Kanal listesi"),
            Triple("▤", "TELEFON EKRAN YANSITMA", "Telefonunu ekrana yansıt"),
            Triple("♫", "MÜZİK & RADYO", "Dinle ve keşfet"),
            Triple("▶", "YOUTUBE", "Video dünyası"),
            Triple("➤", "NAVİGASYON", "Yolunu bul"),
            Triple("☀", "HAVA DURUMU", "Güncel durum"),
            Triple("◎", "İNTERNET", "Web tarayıcısı"),
            Triple("🎙", "MOLA", "Sesli asistan")
        )
        entries.chunked(2).forEachIndexed { rowIndex, rowItems ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            rowItems.forEachIndexed { col, item ->
                val index = rowIndex * 3 + col
                row.addView(shortcut(item.first, item.second, item.third, index),
                    LinearLayout.LayoutParams(0, dp(104), 1f).apply {
                        if (col > 0) leftMargin = dp(7)
                    })
            }
            body.addView(row, LinearLayout.LayoutParams(-1, dp(104)).apply {
                topMargin = if (rowIndex == 0) 0 else dp(7)
            })
        }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = pill(Color.rgb(7, 20, 37), Color.rgb(24, 91, 135), 20)
            setPadding(dp(4), dp(3), dp(4), dp(3))
        }
        val navs = listOf("⌂" to "ANASAYFA", "🎙" to "SES", "▣" to "TV", "▶" to "YOUTUBE", "♫" to "RADYO")
        navs.forEachIndexed { index, pair ->
            val selected = index == 0
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                if (selected) background = pill(Color.rgb(10, 64, 105), cyan, 16)
                setPadding(dp(2), dp(3), dp(2), dp(3))
                setOnClickListener {
                    when (index) {
                        0 -> Unit
                        1 -> openMain(media = true, voice = true)
                        2 -> openMain(media = true)
                        3 -> startActivity(Intent(this@MolaHomeActivity, YoutubePlayerActivity::class.java))
                        4 -> openMain(radio = true, media = true)
                    }
                }
            }
            cell.addView(label(pair.first, 20f, if (selected) white else muted, true))
            cell.addView(label(pair.second, 9f, if (selected) white else muted, true))
            bottom.addView(cell, LinearLayout.LayoutParams(0, dp(52), 1f))
        }
        root.addView(bottom, LinearLayout.LayoutParams(-1, dp(58)).apply { topMargin = dp(7) })

        val footer = label("—  İYİ GÜNLER ALBATROS  —", 10f, muted, true).apply {
            gravity = Gravity.CENTER
            letterSpacing = .12f
        }
        root.addView(footer, LinearLayout.LayoutParams(-1, dp(22)))
        setContentView(root)
    }

    private fun actionPill(symbol: String, title: String, primary: Boolean, action: () -> Unit): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(if (primary) Color.rgb(0, 71, 112) else Color.rgb(7, 13, 27))
                cornerRadius = dp(28).toFloat()
                setStroke(dp(if (primary) 2 else 1), if (primary) cyan else Color.rgb(100, 120, 155))
            }
            elevation = if (primary) dp(6).toFloat() else 0f
            addView(label(symbol, 25f, white, true))
            addView(label(title, 14f, white, true).apply { setPadding(dp(9), 0, 0, 0) })
            setOnClickListener { action() }
        }

    private fun shortcut(symbol: String, title: String, subtitle: String, index: Int): View {
        val accents = listOf(Color.rgb(0, 190, 255), Color.rgb(0, 213, 190), Color.rgb(0, 190, 255),
            Color.rgb(255, 65, 76), Color.rgb(0, 170, 240), Color.rgb(74, 205, 154))
        val accent = accents[index]
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(8), dp(6), dp(8))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(14, 34, 56), Color.rgb(8, 20, 37))).apply {
                cornerRadius = dp(17).toFloat()
                setStroke(dp(1), accent)
            }
            elevation = dp(3).toFloat()
            setOnClickListener {
                when (index) {
                    0 -> openMain(media = true)
                    1 -> openScreenMirroring()
                    2 -> openMain(radio = true, media = true)
                    3 -> startActivity(Intent(this@MolaHomeActivity, YoutubePlayerActivity::class.java))
                    4 -> startActivity(Intent(this@MolaHomeActivity, WebBrowserActivity::class.java))
                    4 -> startActivity(Intent(this@MolaHomeActivity, MapActivity::class.java))
                    5 -> Toast.makeText(this@MolaHomeActivity, "Hava durumu yakında açılacak.", Toast.LENGTH_SHORT).show()
                    6 -> startActivity(Intent(this@MolaHomeActivity, WebBrowserActivity::class.java))
                    7 -> openMain(media = true, voice = true)
                }
            }
            val icon = label(symbol, 27f, accent, true).apply { gravity = Gravity.CENTER }
            addView(icon, LinearLayout.LayoutParams(dp(38), -1))
            val labels = LinearLayout(this@MolaHomeActivity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
            }
            labels.addView(label(title, 11f, white, true))
            labels.addView(label(subtitle, 9f, muted, false).apply { setPadding(0, dp(3), 0, 0) })
            addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        }
    }

    private fun openScreenMirroring() {
        try { startActivity(Intent(Settings.ACTION_CAST_SETTINGS)) }
        catch (_: Exception) { Toast.makeText(this, "Ekran yansıtma ayarları açılamadı.", Toast.LENGTH_LONG).show() }
    }

    private fun openMain(radio: Boolean = false, media: Boolean = false, voice: Boolean = false) {
        startActivity(Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(MainActivity.EXTRA_OPEN_RADIO_MODE, radio)
            putExtra(MainActivity.EXTRA_OPEN_MEDIA_SCREEN, media || voice)
            if (voice) putExtra(MainActivity.EXTRA_STEERING_VOICE_ASSISTANT, true)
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
