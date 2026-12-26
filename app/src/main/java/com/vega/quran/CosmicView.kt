package com.vega.quran

import android.content.Context
import android.graphics.*
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import java.util.concurrent.Executors
import kotlin.math.*
import kotlin.random.Random

/**
 * موتور آسمان و طبیعت: هر عدد طرح، یک منظرهٔ یکتا می‌سازد.
 * نقاشی سنگین یک بار در رشتهٔ پس‌زمینه انجام می‌شود؛ در هر فریم فقط چند بیت‌مپ و ذره کشیده می‌شود.
 */
class CosmicView(context: Context) : View(context) {

    private companion object {
        const val W = 960
        const val H = 540
        const val FRAME_MS = 33L          // حدود ۳۰ فریم
        const val FADE_MS = 900f
        const val TAU = 6.2831855f

        const val GALAXY = 0
        const val NEBULA = 1
        const val AURORA = 2
        const val SEA = 3
        const val MOUNTAINS = 4
        const val FOREST = 5
        const val DESERT = 6
        const val TWILIGHT = 7
        const val TYPES = 8
    }

    private class Scene(
        val design: Int,
        val type: Int,
        val base: Bitmap,
        val fx: Bitmap?,       // لایهٔ متحرک: کهکشان، شفق یا ابر
        val front: Bitmap?,    // سایهٔ کوه و درخت، فقط نیمهٔ پایین
        val frontTop: Float,
        val stars: FloatArray, // x, y, اندازه, فاز
        val dots: FloatArray,  // x, y, سرعت, فاز
        val accent: Int,
        val seed: Float
    )

    private val worker = Executors.newSingleThreadExecutor()
    private val ui = Handler(Looper.getMainLooper())
    private val cache = object : LinkedHashMap<Int, Scene>(8, 0.75f, true) {
        override fun removeEldestEntry(e: MutableMap.MutableEntry<Int, Scene>?) = size > 3
    }
    private val pending = HashSet<Int>()
    private var wanted = -1
    private var current: Scene? = null
    private var previous: Scene? = null
    private var fadeStart = 0L

    private val bmpPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val glowPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val matrix2 = Matrix()
    private val dst = RectF()
    private val glow: Bitmap = makeGlow()
    private var tint: ColorFilter? = null
    private var tintColor = 0

    private val tick = Runnable { invalidate() }

    // ============================ API ============================
    fun show(design: Int) {
        wanted = design
        val ready = cache[design]
        if (ready != null) swap(ready) else request(design)
    }

    /** ساخت پیشاپیش طرح بعدی تا عوض شدن صفحه بدون مکث باشد */
    fun prepare(design: Int) {
        if (design != wanted && !cache.containsKey(design)) request(design)
    }

    fun release() {
        ui.removeCallbacksAndMessages(null)
        removeCallbacks(tick)
        worker.shutdownNow()
    }

    private fun request(design: Int) {
        if (worker.isShutdown || !pending.add(design)) return
        worker.execute {
            val scene = try { render(design) } catch (_: Throwable) { null }
            ui.post {
                pending.remove(design)
                if (scene != null) {
                    cache[design] = scene
                    if (design == wanted) swap(scene)
                }
            }
        }
    }

    private fun swap(scene: Scene) {
        if (scene === current) return
        previous = current
        current = scene
        fadeStart = SystemClock.uptimeMillis()
        invalidate()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        removeCallbacks(tick)
        if (visibility == VISIBLE) invalidate()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(tick)
        super.onDetachedFromWindow()
    }

    // ========================= فریم زنده =========================
    override fun onDraw(canvas: Canvas) {
        val scene = current
        if (scene == null) { canvas.drawColor(Color.BLACK); return }
        val now = SystemClock.uptimeMillis()
        val t = (now % 3_600_000L) / 1000f
        val old = previous
        var alpha = 1f
        if (old != null) {
            alpha = ((now - fadeStart) / FADE_MS).coerceIn(0f, 1f)
            if (alpha < 1f) drawScene(canvas, old, t, 1f) else previous = null
        }
        drawScene(canvas, scene, t, alpha)
        removeCallbacks(tick)
        if (windowVisibility == VISIBLE) postDelayed(tick, FRAME_MS)
    }

    private fun drawScene(c: Canvas, s: Scene, t: Float, a: Float) {
        val w = width.toFloat()
        val h = height.toFloat()
        val unit = h / H
        bmpPaint.alpha = (a * 255).toInt()
        dst.set(0f, 0f, w, h)
        c.drawBitmap(s.base, null, dst, bmpPaint)

        // ستاره‌های چشمک‌زن
        var i = 0
        while (i < s.stars.size) {
            val tw = 0.55f + 0.45f * sin(t * (0.8f + s.stars[i + 3] % 1.7f) + s.stars[i + 3])
            starPaint.alpha = (a * tw * 235).toInt()
            c.drawCircle(s.stars[i] * w, s.stars[i + 1] * h, s.stars[i + 2] * unit * (0.7f + 0.3f * tw), starPaint)
            i += 4
        }

        s.fx?.let { fx ->
            when (s.type) {
                GALAXY -> {
                    val k = h * 1.25f / fx.height
                    matrix2.reset()
                    matrix2.postTranslate(-fx.width / 2f, -fx.height / 2f)
                    matrix2.postRotate((t * 0.9f + s.seed * 360f) % 360f)
                    matrix2.postScale(k, k * 0.62f)
                    matrix2.postRotate(s.seed * 50f - 25f)
                    matrix2.postTranslate(w * 0.5f, h * 0.46f)
                    c.drawBitmap(fx, matrix2, bmpPaint)
                }
                AURORA -> {
                    bmpPaint.alpha = (a * (190 + 65 * sin(t * 0.45f))).toInt()
                    val dx = sin(t * 0.13f + s.seed * TAU) * w * 0.07f
                    dst.set(dx - w * 0.09f, 0f, dx + w * 1.09f, h * (0.74f + 0.04f * sin(t * 0.31f)))
                    c.drawBitmap(fx, null, dst, bmpPaint)
                }
                else -> {   // ابرهای روان، بی‌درز تکرار می‌شوند
                    val off = (t * w * 0.006f + s.seed * w) % w
                    dst.set(off - w, 0f, off, h * 0.7f)
                    c.drawBitmap(fx, null, dst, bmpPaint)
                    dst.set(off, 0f, off + w, h * 0.7f)
                    c.drawBitmap(fx, null, dst, bmpPaint)
                }
            }
        }

        shootingStar(c, s, t, a, w, h, unit)

        s.front?.let {
            bmpPaint.alpha = (a * 255).toInt()
            dst.set(0f, s.frontTop * h, w, h)
            c.drawBitmap(it, null, dst, bmpPaint)
        }

        if (s.type == SEA) waves(c, s, t, a, w, h, unit)
        particles(c, s, t, a, w, h, unit)
    }

    private fun shootingStar(c: Canvas, s: Scene, t: Float, a: Float, w: Float, h: Float, unit: Float) {
        val period = 7f + s.seed * 6f
        val p = (t % period) / 1.1f
        if (p > 1f) return
        val n = (t / period).toInt() * 0.6180339f + s.seed
        val x = w * (0.15f + 0.7f * (n % 1f)) + p * w * 0.22f
        val y = h * (0.05f + 0.25f * ((n * 7.3f) % 1f)) + p * h * 0.16f
        val fade = sin(p * Math.PI.toFloat())
        for (j in 0 until 6) {
            linePaint.color = Color.WHITE
            linePaint.alpha = (a * fade * (220 - j * 36)).toInt()
            linePaint.strokeWidth = (3.2f - j * 0.45f) * unit
            c.drawLine(x - j * w * 0.012f, y - j * h * 0.0087f,
                x - (j + 1) * w * 0.012f, y - (j + 1) * h * 0.0087f, linePaint)
        }
    }

    private fun waves(c: Canvas, s: Scene, t: Float, a: Float, w: Float, h: Float, unit: Float) {
        val mx = w * (0.2f + s.seed * 0.6f)
        linePaint.color = s.accent
        for (j in 0 until 22) {
            val f = j / 22f
            val y = h * (0.69f + f * 0.29f)
            val x = mx + sin(t * (0.7f + f) + j * 2.4f) * w * (0.008f + f * 0.05f)
            val half = w * (0.012f + f * 0.07f) * (0.6f + 0.4f * sin(t * 1.3f + j))
            linePaint.alpha = (a * (150 - f * 90) * (0.6f + 0.4f * sin(t * 2f + j * 1.7f))).toInt()
            linePaint.strokeWidth = (1.5f + f * 3f) * unit
            c.drawLine(x - half, y, x + half, y, linePaint)
        }
    }

    /** کرم شب‌تاب در جنگل، برف در کوهستان، غبار نور در بقیه */
    private fun particles(c: Canvas, s: Scene, t: Float, a: Float, w: Float, h: Float, unit: Float) {
        if (tint == null || tintColor != s.accent) {
            tintColor = s.accent
            tint = PorterDuffColorFilter(s.accent, PorterDuff.Mode.SRC_IN)
        }
        glowPaint.colorFilter = tint
        var i = 0
        while (i < s.dots.size) {
            val sp = s.dots[i + 2]
            val ph = s.dots[i + 3]
            var x = s.dots[i] * w
            var y = s.dots[i + 1] * h
            var r = (3f + sp * 6f) * unit
            var al = 0.5f + 0.5f * sin(t * (0.6f + sp) + ph)
            when (s.type) {
                FOREST -> {
                    x += sin(t * 0.25f * (0.5f + sp) + ph) * w * 0.04f
                    y = h * (0.52f + s.dots[i + 1] * 0.45f) + cos(t * 0.4f + ph * 2f) * h * 0.025f
                    r *= 1.4f
                }
                MOUNTAINS -> {
                    y = ((s.dots[i + 1] + t * (0.025f + sp * 0.04f)) % 1f) * h
                    x += sin(t * 0.6f + ph) * w * 0.012f
                    r *= 0.7f
                    al = 0.7f
                }
                else -> {
                    y = ((s.dots[i + 1] - t * (0.004f + sp * 0.01f)) % 1f + 1f) % 1f * h
                    x += sin(t * 0.2f + ph) * w * 0.02f
                    al *= 0.55f
                }
            }
            glowPaint.alpha = (a * al * 230).toInt()
            dst.set(x - r, y - r, x + r, y + r)
            c.drawBitmap(glow, null, dst, glowPaint)
            i += 4
        }
    }

    // ===================== ساخت منظره (پس‌زمینه) =====================
    private fun hsv(h: Float, s: Float, v: Float, a: Int = 255) =
        Color.HSVToColor(a, floatArrayOf(((h % 360f) + 360f) % 360f, s.coerceIn(0f, 1f), v.coerceIn(0f, 1f)))

    private fun alpha(color: Int, a: Int) = (color and 0x00FFFFFF) or (a shl 24)

    private fun makeGlow(): Bitmap {
        val b = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val p = Paint().apply {
            shader = RadialGradient(32f, 32f, 32f,
                intArrayOf(Color.WHITE, 0x66FFFFFF, 0x00FFFFFF),
                floatArrayOf(0f, 0.3f, 1f), Shader.TileMode.CLAMP)
        }
        Canvas(b).drawCircle(32f, 32f, 32f, p)
        return b
    }

    private fun blob(c: Canvas, p: Paint, x: Float, y: Float, r: Float, color: Int) {
        p.shader = RadialGradient(x, y, r, color, alpha(color, 0), Shader.TileMode.CLAMP)
        c.drawCircle(x, y, r, p)
        p.shader = null
    }

    private fun render(design: Int): Scene {
        val r = Random(design.toLong() * 2654435761L + 17L)
        val type = Math.floorMod(design / 10 + design, TYPES)
        val hue = r.nextFloat() * 360f
        val hue2 = hue + 30f + r.nextFloat() * 120f
        val seed = r.nextFloat()

        val base = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(base)
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)

        // آسمان
        val top = hsv(hue, 0.8f, 0.07f)
        val mid = hsv(hue + 20f, 0.75f, 0.17f)
        val low = when (type) {
            TWILIGHT -> hsv(10f + r.nextFloat() * 35f, 0.8f, 0.55f)
            DESERT -> hsv(hue2, 0.65f, 0.38f)
            GALAXY, NEBULA -> hsv(hue2, 0.8f, 0.09f)
            else -> hsv(hue2, 0.7f, 0.30f)
        }
        p.shader = LinearGradient(0f, 0f, 0f, H.toFloat(), intArrayOf(top, mid, low),
            floatArrayOf(0f, 0.45f, 0.85f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), p)
        p.shader = null

        // ابرهای گازی و راه شیری
        val clouds = if (type == NEBULA) 90 else 24
        for (i in 0 until clouds) {
            val h = if (r.nextBoolean()) hue2 else hue + 60f
            blob(c, p, r.nextFloat() * W, r.nextFloat() * H * 0.75f,
                30f + r.nextFloat() * if (type == NEBULA) 190f else 110f,
                hsv(h + r.nextFloat() * 40f, 0.75f, 0.9f, if (type == NEBULA) 26 else 12))
        }
        val tilt = r.nextFloat() * 0.6f - 0.3f
        val dust = if (type == TWILIGHT) 500 else 2600
        for (i in 0 until dust) {
            val x = r.nextFloat() * W
            val spread = (r.nextFloat() + r.nextFloat() + r.nextFloat() - 1.5f) * 130f
            val y = H * 0.3f + (x - W / 2f) * tilt + spread
            val far = i % 3 == 0
            p.color = hsv(hue2 + r.nextFloat() * 60f, r.nextFloat() * 0.3f, 1f, 30 + r.nextInt(120))
            c.drawCircle(if (far) r.nextFloat() * W else x, if (far) r.nextFloat() * H * 0.8f else y,
                0.3f + r.nextFloat() * r.nextFloat() * 1.3f, p)
        }

        // ماه یا خورشید
        if (type == SEA || type == DESERT || type == TWILIGHT || (type == MOUNTAINS && r.nextBoolean())) {
            val mx = W * if (type == SEA) 0.2f + seed * 0.6f else if (r.nextBoolean()) 0.12f else 0.88f
            val my = H * if (type == TWILIGHT) 0.66f else 0.16f + r.nextFloat() * 0.08f
            val warm = if (type == TWILIGHT) hsv(35f, 0.55f, 1f) else hsv(48f, 0.12f, 1f)
            val rad = 24f + r.nextFloat() * 18f
            blob(c, p, mx, my, rad * 6f, alpha(warm, 75))
            p.color = warm
            c.drawCircle(mx, my, rad, p)
            if (type != TWILIGHT && r.nextBoolean()) {       // هلال
                p.color = mid
                c.drawCircle(mx + rad * 0.45f, my - rad * 0.2f, rad * 0.9f, p)
            }
        }

        var fx: Bitmap? = null
        var front: Bitmap? = null
        var frontTop = 1f
        when (type) {
            GALAXY -> fx = galaxy(r, hue2)
            AURORA -> { fx = aurora(r, 100f + r.nextFloat() * 200f); frontTop = 0.6f
                front = ridges(r, hue, 2, 0.35f, snow = false) }
            SEA -> sea(c, p, r, hue)
            MOUNTAINS -> { frontTop = 0.52f; front = ridges(r, hue, 3, 0.55f, snow = true) }
            FOREST -> { frontTop = 0.55f; front = forest(r, hue) }
            DESERT -> { frontTop = 0.65f; front = ridges(r, 25f + r.nextFloat() * 20f, 3, 0.18f, snow = false) }
            TWILIGHT -> { fx = cloudLayer(r, hue2); frontTop = 0.72f; front = ridges(r, hue, 2, 0.3f, snow = false) }
        }

        // تیرگی نرم پشت متن برای خوانایی
        p.shader = RadialGradient(W / 2f, H * 0.46f, W * 0.52f,
            intArrayOf(0x73000000, 0x40000000, 0x00000000), floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), p)
        p.shader = null

        val starCount = if (type == TWILIGHT) 25 else 70 + r.nextInt(50)
        val skyLimit = if (type == GALAXY || type == NEBULA) 1f else 0.6f
        val stars = FloatArray(starCount * 4)
        for (i in 0 until starCount) {
            stars[i * 4] = r.nextFloat()
            stars[i * 4 + 1] = r.nextFloat() * skyLimit
            stars[i * 4 + 2] = 0.6f + r.nextFloat() * r.nextFloat() * 2f
            stars[i * 4 + 3] = r.nextFloat() * TAU
        }
        val dotCount = when (type) { MOUNTAINS -> 60; FOREST -> 32; else -> 20 }
        val dots = FloatArray(dotCount * 4) { if (it % 4 == 3) r.nextFloat() * TAU else r.nextFloat() }
        val accent = when (type) {
            FOREST -> hsv(65f, 0.6f, 1f)
            MOUNTAINS -> Color.WHITE
            SEA -> hsv(48f, 0.3f, 1f)
            else -> hsv(hue2, 0.35f, 1f)
        }
        return Scene(design, type, base, fx, front, frontTop, stars, dots, accent, seed)
    }

    private fun galaxy(r: Random, hue: Float): Bitmap {
        val n = 640
        val b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val m = n / 2f
        val arms = 2 + r.nextInt(4)
        val twist = 2.5f + r.nextFloat() * 3.5f
        blob(c, p, m, m, m * 0.95f, hsv(hue, 0.7f, 0.8f, 55))
        for (i in 0 until 9000) {
            val d = r.nextFloat().pow(1.5f)
            val spread = (r.nextFloat() - 0.5f) * (r.nextFloat() - 0.5f) * 2.6f
            val ang = (i % arms) * TAU / arms + d * twist + spread
            val x = m + cos(ang) * d * m * 0.94f
            val y = m + sin(ang) * d * m * 0.94f
            if (i % 70 == 0) blob(c, p, x, y, 14f + r.nextFloat() * 26f, hsv(hue + 90f * d, 0.8f, 1f, 45))
            p.color = hsv(hue + 120f * d + r.nextFloat() * 30f, d * 0.6f, 1f, (230 - d * 150).toInt())
            c.drawCircle(x, y, 0.5f + r.nextFloat() * r.nextFloat() * 1.8f, p)
        }
        blob(c, p, m, m, m * 0.28f, hsv(40f, 0.25f, 1f, 210))
        return b
    }

    private fun aurora(r: Random, hue: Float): Bitmap {
        val w = 480
        val h = 270
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 4f }
        for (band in 0 until 2 + r.nextInt(2)) {
            val y0 = h * (0.3f + r.nextFloat() * 0.3f)
            val f1 = 0.008f + r.nextFloat() * 0.02f
            val f2 = 0.03f + r.nextFloat() * 0.05f
            val ph = r.nextFloat() * TAU
            val bh = hue + band * 55f
            var x = 0
            while (x < w) {
                val y = y0 + sin(x * f1 + ph) * h * 0.14f + sin(x * f2 + ph * 2f) * h * 0.035f
                val len = h * (0.22f + 0.16f * sin(x * f2 * 1.7f + ph))
                val edge = sin(Math.PI.toFloat() * x / w)
                p.shader = LinearGradient(0f, y - len, 0f, y + 14f,
                    intArrayOf(hsv(bh + 80f, 0.8f, 1f, 0), hsv(bh, 0.85f, 1f, (105 * edge).toInt()), hsv(bh, 0.7f, 1f, 0)),
                    floatArrayOf(0f, 0.85f, 1f), Shader.TileMode.CLAMP)
                c.drawLine(x.toFloat(), y - len, x.toFloat(), y + 14f, p)
                x += 3
            }
        }
        return b
    }

    private fun cloudLayer(r: Random, hue: Float): Bitmap {
        val w = 480
        val h = 190
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 9) {
            val cx = r.nextFloat() * w
            val cy = h * (0.3f + r.nextFloat() * 0.6f)
            val color = hsv(hue + r.nextFloat() * 40f, 0.45f, 0.95f, 34)
            for (j in 0 until 14) {
                val x = cx + (r.nextFloat() - 0.5f) * 140f
                val y = cy + (r.nextFloat() - 0.5f) * 18f
                val rad = 12f + r.nextFloat() * 26f
                for (dx in intArrayOf(-w, 0, w)) blob(c, p, x + dx, y, rad, color)
            }
        }
        return b
    }

    private fun ridges(r: Random, hue: Float, layers: Int, rough: Float, snow: Boolean): Bitmap {
        val h = 270
        val b = Bitmap.createBitmap(W, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (l in 0 until layers) {
            var pts = floatArrayOf(r.nextFloat(), r.nextFloat(), r.nextFloat())
            var amp = rough * 1.4f
            repeat(6) {
                val next = FloatArray(pts.size * 2 - 1)
                for (i in next.indices) next[i] = if (i % 2 == 0) pts[i / 2]
                    else (pts[i / 2] + pts[i / 2 + 1]) / 2 + (r.nextFloat() - 0.5f) * amp
                pts = next
                amp *= 0.55f
            }
            val base = h * (0.34f + l * 0.22f)
            val path = Path().apply {
                moveTo(0f, h.toFloat())
                for (i in pts.indices) lineTo(i * W / (pts.size - 1f), base + (pts[i] - 0.5f) * h * 0.55f)
                lineTo(W.toFloat(), h.toFloat())
                close()
            }
            val v = 0.22f - l * 0.07f
            p.shader = LinearGradient(0f, base - h * 0.2f, 0f, h.toFloat(),
                if (snow && l == 0) hsv(hue, 0.2f, 0.75f) else hsv(hue, 0.6f, v + 0.07f),
                hsv(hue, 0.75f, v * 0.5f), Shader.TileMode.CLAMP)
            c.drawPath(path, p)
        }
        return b
    }

    private fun forest(r: Random, hue: Float): Bitmap {
        val h = 243
        val b = Bitmap.createBitmap(W, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path()
        for (l in 0 until 3) {
            p.color = hsv(hue + 10f * l, 0.65f, 0.17f - l * 0.055f)
            var x = -20f
            while (x < W + 20) {
                // کناره‌ها بلندتر، وسط کوتاه‌تر تا متن باز بماند
                val side = 0.55f + 0.45f * abs(x / W - 0.5f) * 2f
                val th = h * (0.25f + r.nextFloat() * 0.4f) * side
                val foot = h * (0.62f + l * 0.17f) + r.nextFloat() * 10f
                val half = th * 0.24f
                path.reset()
                for (k in 0 until 4) {
                    val ty = foot - th + k * th * 0.2f
                    val wd = half * (0.45f + k * 0.2f)
                    path.moveTo(x, ty)
                    path.lineTo(x + wd, ty + th * 0.36f)
                    path.lineTo(x - wd, ty + th * 0.36f)
                    path.close()
                }
                c.drawPath(path, p)
                x += 14f + r.nextFloat() * 26f
            }
            c.drawRect(0f, h * (0.62f + l * 0.17f), W.toFloat(), h.toFloat(), p)
        }
        return b
    }

    private fun sea(c: Canvas, p: Paint, r: Random, hue: Float) {
        val top = H * 0.67f
        p.shader = LinearGradient(0f, top, 0f, H.toFloat(),
            hsv(hue + 25f, 0.7f, 0.24f), hsv(hue, 0.85f, 0.04f), Shader.TileMode.CLAMP)
        c.drawRect(0f, top, W.toFloat(), H.toFloat(), p)
        p.shader = null
        for (i in 0 until 240) {
            val f = r.nextFloat()
            val y = top + f * (H - top)
            val x = r.nextFloat() * W
            p.color = hsv(hue + 40f, 0.3f, 1f, 14 + r.nextInt(30))
            c.drawRect(x, y, x + 8f + f * 50f, y + 0.8f + f * 1.6f, p)
        }
    }
}
