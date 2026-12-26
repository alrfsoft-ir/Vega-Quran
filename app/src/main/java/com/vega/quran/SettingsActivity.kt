package com.vega.quran

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

class SettingsActivity : Activity() {
    private val d get() = resources.displayMetrics.density
    private fun dp(v: Float) = (v * d).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = VegaPalette.BACKGROUND
        window.navigationBarColor = VegaPalette.BACKGROUND
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22f), dp(26f), dp(22f), dp(20f))
            setBackgroundColor(VegaPalette.BACKGROUND)
        }
        root.addView(TextView(this).apply {
            text = "VEGA QURAN  /  READING STUDIO"
            textSize = 10f; letterSpacing = 0.15f
            setTextColor(VegaPalette.GOLD); setTypeface(null, android.graphics.Typeface.BOLD)
        })
        root.addView(TextView(this).apply {
            text = "A reading space that feels like yours."
            textSize = 23f; setTextColor(VegaPalette.TEXT); setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, dp(9f), 0, dp(20f))
        })
        addInfo(root, "01  ·  Navigation", "Use the remote’s directional ring to move between controls. Press OK / Select to open a Surah, verse or action.")
        addInfo(root, "02  ·  Playback", "While reading, use the on-screen controls to play or pause, move between verses, change reciters, and adjust repeat and speed.")
        addInfo(root, "03  ·  Reading design", "The reading screen includes a collection of backgrounds, typography options, visual effects and translation settings.")
        addInfo(root, "04  ·  Your history", "Recently opened verses are stored locally on this device, so you can continue where you left off.")
        val back = TextView(this).apply {
            text = "←   Back"
            textSize = 15f; gravity = Gravity.CENTER
            setTextColor(VegaPalette.GOLD_LIGHT); background = VegaPalette.focusedCard(this@SettingsActivity)
            setPadding(dp(20f), dp(14f), dp(20f), dp(14f))
            isFocusable = true; isFocusableInTouchMode = true; isClickable = true
            setOnClickListener { finish() }
        }
        root.addView(back, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14f) })
        setContentView(root)
    }

    private fun addInfo(root: LinearLayout, title: String, body: String) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = VegaPalette.panel(this@SettingsActivity, 17f)
            setPadding(dp(17f), dp(15f), dp(17f), dp(15f))
        }
        card.addView(TextView(this).apply {
            text = title; textSize = 15f; setTextColor(VegaPalette.GOLD_LIGHT)
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        card.addView(TextView(this).apply {
            text = body; textSize = 13f; setTextColor(VegaPalette.MUTED)
            setPadding(0, dp(6f), 0, 0)
        })
        root.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10f) })
    }
}
