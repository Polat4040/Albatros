package com.polat.albatros40

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val navy = Color.rgb(10, 31, 55)
        val turquoise = Color.rgb(31, 190, 184)
        val white = Color.WHITE

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
            setBackgroundColor(navy)
        }

        val title = TextView(this).apply {
            text = "ALBATROS40"
            textSize = 32f
            setTextColor(white)
            gravity = Gravity.CENTER
            letterSpacing = 0.12f
        }

        val accent = TextView(this).apply {
            text = "●"
            textSize = 28f
            setTextColor(turquoise)
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 12)
        }

        val subtitle = TextView(this).apply {
            text = "Yeni uygulama altyapısı"
            textSize = 18f
            setTextColor(white)
            gravity = Gravity.CENTER
        }

        val note = TextView(this).apply {
            text = "Albatros40 projesi hazırlanıyor."
            textSize = 14f
            setTextColor(Color.rgb(190, 205, 218))
            gravity = Gravity.CENTER
            setPadding(0, 18, 0, 0)
        }

        root.addView(title)
        root.addView(accent)
        root.addView(subtitle)
        root.addView(note)
        setContentView(root)
    }
}
