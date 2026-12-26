package com.vega.quran

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.FragmentActivity

class ContactActivity : FragmentActivity() {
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
            setPadding(dp(24f), dp(32f), dp(24f), dp(26f))
        }
        root.addView(VegaBrandMark(this), LinearLayout.LayoutParams(dp(100f), dp(100f)))
        root.addView(TextView(this).apply {
            text = "Let’s make Vega better, together."
            textSize = 23f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(VegaPalette.TEXT); gravity = Gravity.CENTER
            setPadding(0, dp(18f), 0, dp(10f))
        })
        root.addView(TextView(this).apply {
            text = "Questions, suggestions or a problem to report? We would be glad to hear from you."
            textSize = 14f; setTextColor(VegaPalette.MUTED); gravity = Gravity.CENTER
            setLineSpacing(dp(4f).toFloat(), 1f)
            setPadding(0, 0, 0, dp(22f))
        })
        val email = TextView(this).apply {
            text = "✉   hosein7hosein@gmail.com"
            textSize = 17f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(VegaPalette.GOLD_LIGHT); gravity = Gravity.CENTER
            background = VegaPalette.panel(this@ContactActivity, 18f)
            setPadding(dp(18f), dp(19f), dp(18f), dp(19f))
            isFocusable = true; isFocusableInTouchMode = true; isClickable = true
            setOnClickListener {
                val intent = android.content.Intent(android.content.Intent.ACTION_SENDTO,
                    android.net.Uri.parse("mailto:hosein7hosein@gmail.com"))
                runCatching { startActivity(intent) }
            }
        }
        root.addView(email, LinearLayout.LayoutParams(-1, -2))
        root.addView(TextView(this).apply {
            text = "Vega Quran is free and open source. Thank you for helping it grow with care."
            textSize = 12f; setTextColor(VegaPalette.MUTED); gravity = Gravity.CENTER
            setPadding(dp(8f), dp(22f), dp(8f), dp(22f))
        })
        val back = TextView(this).apply {
            text = "←   Back to Vega Quran"; gravity = Gravity.CENTER
            textSize = 14f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(VegaPalette.GOLD_LIGHT); background = VegaPalette.focusedCard(this@ContactActivity)
            setPadding(dp(18f), dp(14f), dp(18f), dp(14f))
            isFocusable = true; isFocusableInTouchMode = true; isClickable = true
            setOnClickListener { finish() }
        }
        root.addView(back, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10f) })
        scroll.addView(root)
        setContentView(scroll)
    }
}
