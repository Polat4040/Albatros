package com.polat.albatros40

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Mola-style home dashboard based on the supplied Mola Plus home-screen reference.
 * Existing playback and feature activities remain the functional destinations.
 */
class MolaHomeActivity : Activity() {
    private val pageBackground = Color.rgb(9, 10, 13)
    private val card = Color.rgb(29, 28, 31)
    private val peach = Color.rgb(232, 190, 160)
    private val muted = Color.rgb(190, 178, 169)

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = pageBackground
        window.navigationBarColor = pageBackground

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(pageBackground)
            setPadding(dp(18), dp(18), dp(18), dp(10))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val greeting = TextView(this).apply {
            text = "İyi günler"
            textSize = 29f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.WHITE)
        }
        header.addView(greeting, LinearLayout.LayoutParams(0, dp(54), 1f))
        val carButton = pillButton("✓ Arabada aç") {
            startActivity(Intent(this@MolaHomeActivity, MainActivity::class.java))
        }
        header.addView(carButton)
        root.addView(header)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val radioCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.BOTTOM
            setPadding(dp(22), dp(20), dp(22), dp(20))
            background = rounded(Color.rgb(24, 19, 17), dp(28))
        }
        val radioLabel = label("RADYO", peach, 14f, true)
        val radioTitle = label("Radyo ve müzik", Color.WHITE, 28f, true)
        val radioStatus = label("●  LİSTELERİNİ AÇ", muted, 14f, true)
        radioCard.addView(radioLabel)
        radioCard.addView(radioTitle)
        radioCard.addView(radioStatus)
        val radioActions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(14), 0, 0)
        }
        radioActions.addView(circleButton("◀") { openPlayer(radioMode = true) })
        radioActions.addView(circleButton("▶") { openPlayer(radioMode = true) }, LinearLayout.LayoutParams(dp(64), dp(64)).apply { leftMargin = dp(14); rightMargin = dp(14) })
        radioActions.addView(circleButton("▶|") { openPlayer(radioMode = true) })
        radioCard.addView(radioActions)
        content.addView(radioCard, LinearLayout.LayoutParams(-1, dp(226)).apply { topMargin = dp(14) })

        val quickTitle = label("Hızlı erişim", Color.WHITE, 21f, true)
        quickTitle.setPadding(0, dp(22), 0, dp(12))
        content.addView(quickTitle)

        val rows = listOf(
            listOf(Triple("▶", "YouTube", "YouTube"), Triple("♫", "Türkçe", "Müzik")),
            listOf(Triple("▣", "Telefon", "Medya"), Triple("◖))", "İnternet", "Radyo")),
            listOf(Triple("⌁", "Yol arkadaşı", "Yolculuk"), Triple("◎", "İnternet", "Web"))
        )
        rows.forEachIndexed { index, row ->
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.forEachIndexed { itemIndex, item ->
                val tile = shortcut(item.first, item.second, item.third) {
                    when (index * 2 + itemIndex) {
                        0 -> startActivity(Intent(this@MolaHomeActivity, YoutubePlayerActivity::class.java))
                        1, 3 -> openPlayer(radioMode = true)
                        2 -> openPlayer()
                        4 -> startActivity(Intent(this@MolaHomeActivity, MapActivity::class.java))
                        else -> startActivity(Intent(this@MolaHomeActivity, WebBrowserActivity::class.java))
                    }
                }
                line.addView(tile, LinearLayout.LayoutParams(0, dp(108), 1f).apply {
                    if (itemIndex == 1) leftMargin = dp(8) else rightMargin = dp(4)
                })
            }
            content.addView(line, LinearLayout.LayoutParams(-1, dp(108)).apply {
                topMargin = if (index == 0) 0 else dp(8)
            })
        }

        val scroll = android.widget.ScrollView(this).apply {
            isFillViewport = true
            addView(content)
        }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = rounded(Color.rgb(27, 26, 29), dp(30))
            setPadding(dp(4), dp(6), dp(4), dp(6))
        }
        val navItems = listOf("⌂", "▣", "▶", "♫", "▤", "◖", "⚙", "🎙")
        navItems.forEachIndexed { index, glyph ->
            val nav = TextView(this).apply {
                text = glyph
                textSize = if (index == 0 || index == 7) 25f else 22f
                gravity = Gravity.CENTER
                setTextColor(if (index == 0 || index == 7) pageBackground else muted)
                if (index == 0 || index == 7) background = rounded(peach, dp(22))
                setOnClickListener {
                    when (index) {
                        0 -> Unit
                        1, 2, 4 -> openPlayer()
                        3, 5 -> openPlayer(radioMode = true)
                        6 -> openPlayer()
                        7 -> startActivity(Intent(this@MolaHomeActivity, MainActivity::class.java).apply {
                            putExtra(MainActivity.EXTRA_STEERING_VOICE_ASSISTANT, true)
                        })
                    }
                }
            }
            bottom.addView(nav, LinearLayout.LayoutParams(0, dp(54), 1f).apply {
                leftMargin = dp(2); rightMargin = dp(2)
            })
        }
        root.addView(bottom, LinearLayout.LayoutParams(-1, dp(62)).apply { topMargin = dp(8) })
        setContentView(root)
    }

    private fun openPlayer(radioMode: Boolean = false) {
        startActivity(Intent(this, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_RADIO_MODE, radioMode)
        })
    }

    private fun label(value: String, color: Int, size: Float, bold: Boolean): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
    }

    private fun pillButton(value: String, action: () -> Unit) = TextView(this).apply {
        text = value
        textSize = 13f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(Color.BLACK)
        gravity = Gravity.CENTER
        setPadding(dp(16), 0, dp(16), 0)
        background = rounded(peach, dp(30))
        setOnClickListener { action() }
    }

    private fun circleButton(value: String, action: () -> Unit) = TextView(this).apply {
        text = value
        textSize = 22f
        gravity = Gravity.CENTER
        setTextColor(if (value == "▶") Color.BLACK else peach)
        background = rounded(if (value == "▶") peach else Color.rgb(57, 48, 43), dp(40))
        setOnClickListener { action() }
    }

    private fun shortcut(symbol: String, category: String, title: String, action: () -> Unit): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(15), dp(10), dp(12), dp(10))
            background = rounded(card, dp(24))
            setOnClickListener { action() }
            val top = LinearLayout(this@MolaHomeActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val icon = TextView(this@MolaHomeActivity).apply {
                text = symbol
                textSize = 18f
                gravity = Gravity.CENTER
                setTextColor(Color.BLACK)
                background = rounded(peach, dp(24))
            }
            top.addView(icon, LinearLayout.LayoutParams(dp(34), dp(34)))
            val categoryText = label(category, muted, 13f, true)
            categoryText.setPadding(dp(10), 0, 0, 0)
            top.addView(categoryText)
            addView(top)
            val titleText = label(title, Color.WHITE, 18f, true)
            titleText.setPadding(0, dp(5), 0, 0)
            addView(titleText)
        }
}
