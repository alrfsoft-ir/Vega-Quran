package com.vega.quran

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.util.TypedValue
import android.view.View

/** Shared visual language for Vega Quran: midnight blue, warm gold and quiet emerald. */
internal object VegaPalette {
    const val BACKGROUND = 0xFF071321.toInt()
    const val SURFACE = 0xFF101F30.toInt()
    const val SURFACE_RAISED = 0xFF172A3E.toInt()
    const val GOLD = 0xFFD8B36A.toInt()
    const val GOLD_LIGHT = 0xFFF2D99D.toInt()
    const val EMERALD = 0xFF2C7568.toInt()
    const val TEXT = 0xFFF4F0E7.toInt()
    const val MUTED = 0xFF9CAABD.toInt()
    const val LINE = 0xFF304257.toInt()

    fun dp(context: Context, value: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, context.resources.displayMetrics).toInt()

    fun panel(context: Context, radius: Float = 24f, fill: Int = SURFACE): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(context, radius).toFloat()
            setColor(fill)
            setStroke(dp(context, 1f), 0x664A627B)
        }

    fun focusedCard(context: Context, radius: Float = 20f): StateListDrawable {
        fun shape(fill: Int, stroke: Int, width: Float) = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(context, radius).toFloat()
            setColor(fill)
            setStroke(dp(context, width), stroke)
        }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_focused), shape(0xFF1D3447.toInt(), GOLD_LIGHT, 2.5f))
            addState(intArrayOf(android.R.attr.state_pressed), shape(0xFF243C4D.toInt(), GOLD, 2f))
            addState(intArrayOf(), shape(SURFACE, 0xFF304257.toInt(), 1f))
        }
    }

    fun goldButton(context: Context, radius: Float = 18f): GradientDrawable =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(GOLD_LIGHT, GOLD)).apply {
            cornerRadius = dp(context, radius).toFloat()
        }
}

/** A restrained, custom-drawn Islamic geometric backdrop. No bitmap or network asset required. */
internal class VegaBackdropView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val density = resources.displayMetrics.density

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        paint.shader = android.graphics.LinearGradient(
            0f, 0f, w, h,
            intArrayOf(0xFF071321.toInt(), 0xFF0A1926.toInt(), 0xFF071321.toInt()),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = RadialGradient(w * 0.78f, h * 0.08f, w * 0.72f,
            intArrayOf(0x182F8B77, 0x002F8B77), null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.8f * density
        paint.color = 0x0DDFC58B
        val step = 76f * density
        var y = -step
        while (y < h + step) {
            var x = -step
            while (x < w + step) {
                drawEightfold(canvas, x + step / 2f, y + step / 2f, step * 0.34f)
                x += step
            }
            y += step
        }
        paint.style = Paint.Style.FILL
    }

    private fun drawEightfold(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
        val path = Path()
        for (i in 0 until 8) {
            val a = Math.PI * i / 4.0 - Math.PI / 2.0
            val x = cx + kotlin.math.cos(a).toFloat() * radius
            val y = cy + kotlin.math.sin(a).toFloat() * radius
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        canvas.drawPath(path, paint)
        canvas.drawCircle(cx, cy, radius * 0.28f, paint)
    }
}

/** The Vega star/book seal, drawn as vector strokes so it stays crisp at phone and TV sizes. */
internal class VegaBrandMark(context: Context) : View(context) {
    private val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = VegaPalette.GOLD_LIGHT
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x22F2D99D }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val side = minOf(width, height).toFloat()
        val cx = width / 2f
        val cy = height / 2f
        val r = side * 0.43f
        canvas.drawCircle(cx, cy, r, glow)
        gold.strokeWidth = side * 0.025f
        canvas.drawCircle(cx, cy, r * 0.92f, gold)
        val star = Path()
        for (i in 0 until 16) {
            val radius = if (i % 2 == 0) r * 0.57f else r * 0.22f
            val angle = Math.PI * i / 8.0 - Math.PI / 2.0
            val x = cx + kotlin.math.cos(angle).toFloat() * radius
            val y = cy + kotlin.math.sin(angle).toFloat() * radius
            if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
        }
        star.close()
        canvas.drawPath(star, gold)

        val book = Path().apply {
            moveTo(cx, cy + r * 0.49f)
            cubicTo(cx - r * 0.28f, cy + r * 0.20f, cx - r * 0.57f, cy + r * 0.24f, cx - r * 0.62f, cy + r * 0.37f)
            lineTo(cx - r * 0.62f, cy + r * 0.58f)
            cubicTo(cx - r * 0.36f, cy + r * 0.45f, cx - r * 0.16f, cy + r * 0.55f, cx, cy + r * 0.68f)
            moveTo(cx, cy + r * 0.49f)
            cubicTo(cx + r * 0.28f, cy + r * 0.20f, cx + r * 0.57f, cy + r * 0.24f, cx + r * 0.62f, cy + r * 0.37f)
            lineTo(cx + r * 0.62f, cy + r * 0.58f)
            cubicTo(cx + r * 0.36f, cy + r * 0.45f, cx + r * 0.16f, cy + r * 0.55f, cx, cy + r * 0.68f)
        }
        canvas.drawPath(book, gold)
    }
}
