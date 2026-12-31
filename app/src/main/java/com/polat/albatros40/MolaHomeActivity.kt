package com.polat.albatros40

import android.app.Activity
import android.content.Intent
import android.graphics.Color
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

/** Albatros branded home screen. Layout follows the user's supplied Albatros reference. */
class MolaHomeActivity : Activity() {
    private val bg = Color.rgb(3, 10, 22)
    private val panel = Color.rgb(12, 27, 47)
    private val white = Color.rgb(245, 249, 255)
    private val cyan = Color.rgb(0, 195, 255)
    private val muted = Color.rgb(190, 207, 225)

    private fun dp(v: Int) = (v * resources.displayMetrics.density + 0.5f).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(3, 8, 18)
        window.navigationBarColor = Color.rgb(3, 8, 18)
        window.decorView.systemUiVisibility = 0

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(16), dp(12), dp(16), dp(8))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val eagle = text("🦅", 34f, white, true)
        header.addView(eagle, LinearLayout.LayoutParams(dp(54), dp(56)))
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brand.addView(text("ALBATROS", 25f, white, true))
        brand.addView(text("M E D Y A   M E R K E Z İ", 10f, cyan, true))
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        val status = text("21:47   ◉   ⚙", 15f, white, true).apply {
            gravity = Gravity.CENTER
            background = rounded(Color.rgb(28, 35, 51), 0x99000000.toInt(), 28)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setOnClickListener { openMain() }
        }
        header.addView(status)
        root.addView(header, LinearLayout.LayoutParams(-1, dp(64)))

        val scroll = ScrollView(this).apply { isFillViewport = false }
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.BOTTOM
            setPadding(dp(22), dp(20), dp(18), dp(18))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(10, 38, 72), Color.rgb(17, 40, 70), Color.rgb(90, 22, 30), Color.rgb(9, 20, 38))
            ).apply {
                cornerRadius = dp(28).toFloat()
                setStroke(dp(1), Color.rgb(55, 119, 165))
            }
        }
        hero.addView(text("İyi akşamlar", 20f, white, true))
        hero.addView(text("Albatros", 39f, white, true).apply {
            setTypeface(Typeface.create("sans-serif", Typeface.BOLD_ITALIC))
            setPadding(0, dp(3), 0, 0)
        })
        hero.addView(text("Birlikte daha güzel...", 23f, Color.rgb(228, 235, 245), false).apply {
            setTypeface(Typeface.create("cursive", Typeface.NORMAL))
            setPadding(0, dp(2), 0, dp(14))
        })
        val heroActions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        heroActions.addView(actionPill("▶  Şimdi Oynat", cyan) { openMain() }, LinearLayout.LayoutParams(0, dp(48), 1f))
        heroActions.addView(actionPill("◷  Son İzlenenler", Color.rgb(100, 65, 60)) {
            Toast.makeText(this@MolaHomeActivity, "Son izlenenler yakında", Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { leftMargin = dp(8) })
        hero.addView(heroActions)
        body.addView(hero, LinearLayout.LayoutParams(-1, dp(248)).apply { topMargin = dp(10) })

        val quickHeading = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(18), 0, dp(10))
        }
        quickHeading.addView(View(this).apply { background = rounded(cyan, cyan, 5) },
            LinearLayout.LayoutParams(dp(4), dp(30)))
        quickHeading.addView(text("Hızlı Erişim", 22f, white, true).apply {
            setPadding(dp(10), 0, 0, 0)
        })
        body.addView(quickHeading)

        val items = listOf(
            Triple("📺", "Canlı TV", "Kanal listesi"),
            Triple("📱", "Telefon Yansıtma", "Ekranını yansıt"),
            Triple("🎵", "Müzik & Radyo", "Dinle ve keşfet"),
            Triple("▶", "YouTube", "Video dünyası"),
            Triple("🌐", "İnternet", "Web tarayıcısı"),
            Triple("🧭", "Navigasyon", "Yolunu bul"),
            Triple("🌤", "Hava Durumu", "Güncel durum")
        )
        items.chunked(2).forEachIndexed { rowIndex, rowItems ->
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            rowItems.forEachIndexed { col, item ->
                val card = shortcut(item.first, item.second, item.third, rowIndex * 2 + col)
                line.addView(card, LinearLayout.LayoutParams(0, dp(112), 1f).apply {
                    if (col == 0) rightMargin = dp(6) else leftMargin = dp(6)
                })
            }
            if (rowItems.size == 1) line.addView(View(this), LinearLayout.LayoutParams(0, dp(112), 1f))
            body.addView(line, LinearLayout.LayoutParams(-1, dp(112)).apply {
                topMargin = if (rowIndex == 0) 0 else dp(8)
            })
        }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = rounded(Color.rgb(8, 22, 40), Color.rgb(38, 100, 145), 26)
            setPadding(dp(4), dp(5), dp(4), dp(5))
        }
        val navs = listOf("⌂" to "Ana Sayfa", "★" to "Favoriler", "🎙" to "Mola", "🚘" to "Araç Modu", "⚙" to "Ayarlar", "🇹🇷" to "")
        navs.forEachIndexed { index, pair ->
            val selected = index == 0
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                if (selected) background = rounded(Color.rgb(13, 61, 104), cyan, 20)
                setPadding(dp(2), dp(5), dp(2), dp(4))
                setOnClickListener {
                    when (index) {
                        0 -> Unit
                        1 -> Toast.makeText(this@MolaHomeActivity, "Favoriler", Toast.LENGTH_SHORT).show()
                        2, 3, 4 -> openMain()
                        5 -> Toast.makeText(this@MolaHomeActivity, "Albatros 🇹🇷", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            cell.addView(text(pair.first, 22f, if (selected) white else muted, true))
            if (pair.second.isNotEmpty()) cell.addView(text(pair.second, 10f, if (selected) white else muted, false))
            bottom.addView(cell, LinearLayout.LayoutParams(0, dp(62), 1f))
        }
        root.addView(bottom, LinearLayout.LayoutParams(-1, dp(68)).apply { topMargin = dp(8) })

        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(5), 0, 0)
        }
        footer.addView(View(this).apply { background = rounded(cyan, cyan, 2) }, LinearLayout.LayoutParams(0, dp(1), 1f))
        footer.addView(text("İyi günler Albatros", 20f, white, false).apply {
            setTypeface(Typeface.create("cursive", Typeface.NORMAL))
            setPadding(dp(10), 0, dp(10), 0)
        })
        footer.addView(View(this).apply { background = rounded(cyan, cyan, 2) }, LinearLayout.LayoutParams(0, dp(1), 1f))
        root.addView(footer, LinearLayout.LayoutParams(-1, dp(34)))
        root.addView(text("🦅", 16f, muted, false).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(-1, dp(18)))
        setContentView(root)
    }

    private fun shortcut(symbol: String, title: String, subtitle: String, index: Int): View {
        val accents = listOf(Color.rgb(0, 174, 255), Color.rgb(0, 190, 255), Color.rgb(0, 220, 180),
            Color.rgb(255, 55, 55), Color.rgb(0, 160, 255), Color.rgb(70, 220, 140), Color.rgb(70, 155, 255))
        val accent = accents[index.coerceIn(0, accents.lastIndex)]
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(8), dp(10))
            background = rounded(Color.rgb(13, 29, 48), accent, 22)
            elevation = dp(3).toFloat()
            setOnClickListener {
                when (index) {
                    0 -> openMain()
                    1 -> openScreenMirroring()
                    2 -> openMain(true)
                    3 -> startActivity(Intent(this@MolaHomeActivity, YoutubePlayerActivity::class.java))
                    4 -> startActivity(Intent(this@MolaHomeActivity, WebBrowserActivity::class.java))
                    5 -> startActivity(Intent(this@MolaHomeActivity, MapActivity::class.java))
                    else -> Toast.makeText(this@MolaHomeActivity, "Hava durumu, konum izniyle açılacak", Toast.LENGTH_SHORT).show()
                }
            }
            addView(text(symbol, 34f, accent, true), LinearLayout.LayoutParams(dp(62), -2))
            val labels = LinearLayout(this@MolaHomeActivity).apply { orientation = LinearLayout.VERTICAL }
            labels.addView(text(title, 16f, white, true))
            labels.addView(text(subtitle, 12f, muted, false).apply { setPadding(0, dp(3), 0, 0) })
            addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        }
    }

    private fun openScreenMirroring() {
        try {
            startActivity(Intent(Settings.ACTION_CAST_SETTINGS))
        } catch (_: Exception) {
            Toast.makeText(this, "Telefonun ekran yansıtma ayarlarını açamadım.", Toast.LENGTH_LONG).show()
        }
    }

    private fun openMain(radio: Boolean = false) {
        startActivity(Intent(this, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_RADIO_MODE, radio)
        })
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER_VERTICAL
            maxLines = 2
        }

    private fun rounded(fill: Int, stroke: Int, radius: Int) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), stroke)
    }

    private fun actionPill(value: String, accent: Int, action: () -> Unit) =
        TextView(this).apply {
            text = value
            textSize = 13f
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            background = rounded(Color.rgb(16, 38, 59), accent, 28)
            setOnClickListener { action() }
        }
}
