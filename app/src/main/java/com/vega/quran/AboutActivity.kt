package com.vega.quran

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.FragmentActivity

class AboutActivity : FragmentActivity() {
    private val d get() = resources.displayMetrics.density
    private fun dp(v: Float) = (v * d).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = VegaPalette.BACKGROUND
        window.navigationBarColor = VegaPalette.BACKGROUND
        val scroll = ScrollView(this).apply { setBackgroundColor(VegaPalette.BACKGROUND) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24f), dp(28f), dp(24f), dp(28f))
        }
        root.addView(VegaBrandMark(this), LinearLayout.LayoutParams(dp(112f), dp(112f)))
        root.addView(TextView(this).apply {
            text = "VEGA QURAN"
            textSize = 25f; typeface = Typeface.DEFAULT_BOLD; letterSpacing = 0.17f
            setTextColor(VegaPalette.GOLD_LIGHT); gravity = Gravity.CENTER
            setPadding(0, dp(12f), 0, dp(5f))
        })
        root.addView(TextView(this).apply {
            text = "Read · Listen · Reflect"
            textSize = 13f; setTextColor(VegaPalette.MUTED); gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(22f))
        })
        addText(root, "A calm, beautiful home for the Holy Quran.", 19f, VegaPalette.TEXT, true)
        addText(root, "Vega Quran is a free, open-source project for Android phones, tablets and television. It brings Quran reading, recitation, translations and a deeply customizable reading canvas together in one place.", 14f, VegaPalette.MUTED, false)
        addText(root, "Made to travel across screens", 17f, VegaPalette.GOLD_LIGHT, true)
        addText(root, "•  Mobile, tablet, Android TV and Google TV\n•  Four reciters and offline audio downloads\n•  More than 240 translation languages\n•  A wide collection of reading styles and backgrounds\n•  Free to use, with no advertising or subscription", 13f, VegaPalette.MUTED, false)
        addText(root, "With gratitude", 17f, VegaPalette.GOLD_LIGHT, true)
        addText(root, "Our thanks to the Quran data, translation, typography and open-source communities whose work makes this project possible, including Zekr Foundation, Quran.com, the King Fahd Complex, Amiri, Shahrzad and Noor font projects.", 13f, VegaPalette.MUTED, false)
        addText(root, "Source code", 17f, VegaPalette.GOLD_LIGHT, true)
        addText(root, "github.com/hatefali128-tech/Rigel-Quran", 13f, 0xFF9FC6D2.toInt(), false)
        val back = TextView(this).apply {
            text = "←   Back to Vega Quran"; gravity = Gravity.CENTER
            textSize = 14f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(VegaPalette.GOLD_LIGHT); background = VegaPalette.focusedCard(this@AboutActivity)
            setPadding(dp(22f), dp(14f), dp(22f), dp(14f))
            isFocusable = true; isFocusableInTouchMode = true; isClickable = true
            setOnClickListener { finish() }
        }
        root.addView(back, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(15f) })
        scroll.addView(root, ViewGroup.LayoutParams(-1, -2))
        setContentView(scroll)
    }

    private fun addText(root: LinearLayout, value: String, size: Float, color: Int, bold: Boolean) {
        root.addView(TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            gravity = Gravity.CENTER
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setLineSpacing(dp(4f).toFloat(), 1f)
            setPadding(dp(4f), dp(8f), dp(4f), dp(8f))
        }, LinearLayout.LayoutParams(-1, -2))
    }
}
