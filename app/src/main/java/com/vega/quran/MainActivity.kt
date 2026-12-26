package com.vega.quran

import android.content.Intent
import android.graphics.*
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.FragmentActivity
import java.util.Calendar
import kotlin.random.Random

/**
 * Vega Quran home: reading history first, then the 114 surahs.
 * Every card is a real focus target, so the whole screen works with a D-pad / remote.
 */
class MainActivity : FragmentActivity() {

    private data class Recent(val id: Int, val verse: Int)

    private val catalog = SurahCatalog.all
    private val arabicTypeface: Typeface by lazy(LazyThreadSafetyMode.NONE) {
        Typeface.createFromAsset(assets, "fonts/Amiri.ttf")
    }
    private lateinit var sky: CosmicView
    private lateinit var historyBox: LinearLayout
    private lateinit var surahGrid: GridLayout
    private lateinit var searchField: EditText
    private var gridColumns = 2
    private var isWide = false
    private var heroCard: View? = null
    private var shownHistory: List<Recent>? = null
    private val refreshTask = Runnable { refreshHistory() }
    private val d get() = resources.displayMetrics.density
    private fun dp(value: Float) = (value * d).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = VegaPalette.BACKGROUND
        window.navigationBarColor = VegaPalette.BACKGROUND
        window.decorView.systemUiVisibility = 0

        // Warm the endpoint chooser without delaying first paint.
        Thread { ServerSelector.ensureSelected() }.apply { isDaemon = true }.start()

        val widthDp = (resources.displayMetrics.widthPixels / d).toInt()
        isWide = widthDp >= 720 || packageManager.hasSystemFeature("android.software.leanback")
        gridColumns = when {
            widthDp >= 1500 -> 6
            widthDp >= 1100 -> 5
            widthDp >= 760 -> 4
            widthDp >= 520 -> 3
            else -> 2
        }
        setContentView(buildHome())
        refreshHistory()
        window.decorView.post { heroCard?.requestFocus() }
    }

    override fun onResume() {
        super.onResume()
        // The reader saves its record in onDestroy, which runs after this onResume.
        window.decorView.postDelayed(refreshTask, 250)
        window.decorView.postDelayed(refreshTask, 1500)
    }

    override fun onPause() {
        window.decorView.removeCallbacks(refreshTask)
        super.onPause()
    }

    override fun onDestroy() {
        sky.release()
        super.onDestroy()
    }

    // ============================== layout ==============================
    private fun buildHome(): View {
        val shell = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        sky = CosmicView(this)
        shell.addView(sky, FrameLayout.LayoutParams(-1, -1))
        sky.show(Calendar.getInstance().get(Calendar.DAY_OF_YEAR) * 37)   // هر روز یک آسمان تازه
        shell.addView(View(this).apply { setBackgroundColor(0x66040A14) }, FrameLayout.LayoutParams(-1, -1))

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
            descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
        }
        val content = column().apply {
            val side = dp(if (isWide) 48f else 16f)
            setPadding(side, dp(if (isWide) 24f else 14f), side, dp(44f))
            clipChildren = false
            clipToPadding = false
        }
        content.addView(buildTopBar(), matchWrap())
        content.addView(buildNavigation(), margins(top = 14, bottom = 22))
        historyBox = column().apply { clipChildren = false }
        content.addView(historyBox, margins(bottom = 30))
        content.addView(buildSurahSection(), matchWrap())
        content.addView(text("VEGA QURAN   ·   READ / LISTEN / REFLECT", 10f, 0xFF8FA3B8.toInt(), true).apply {
            letterSpacing = 0.18f
            gravity = Gravity.CENTER
            setPadding(0, dp(36f), 0, 0)
        }, matchWrap())
        scroll.addView(content)
        shell.addView(scroll, FrameLayout.LayoutParams(-1, -1))
        return shell
    }

    private fun buildTopBar(): View {
        val bar = row()
        bar.addView(VegaBrandMark(this), LinearLayout.LayoutParams(dp(50f), dp(50f)))
        val brand = column().apply { setPadding(dp(12f), 0, 0, 0) }
        brand.addView(text("VEGA", if (isWide) 25f else 22f, VegaPalette.GOLD_LIGHT, true).apply { letterSpacing = 0.22f })
        brand.addView(text("Q U R A N", 9f, VegaPalette.MUTED, true).apply { letterSpacing = 0.25f })
        bar.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        bar.addView(text("بِسْمِ اللَّهِ", if (isWide) 28f else 22f, VegaPalette.GOLD_LIGHT, false).apply {
            typeface = arabicTypeface
        })
        return bar
    }

    private fun buildNavigation(): View {
        val rail = row().apply { setPadding(0, dp(4f), 0, dp(4f)) }
        val items = listOf(
            "☰  Surahs" to { scrollToSurahs() },
            "◉  Audio library" to { openDownloads() },
            "▤  All history" to { openHistory() },
            "✧  Settings" to { startActivity(Intent(this, SettingsActivity::class.java)) },
            "❖  About" to { startActivity(Intent(this, AboutActivity::class.java)) }
        )
        items.forEach { (label, action) ->
            val chip = text(label, 12f, VegaPalette.TEXT, true).apply {
                setPadding(dp(16f), dp(9f), dp(16f), dp(9f))
                background = VegaPalette.focusedCard(this@MainActivity, 30f)
            }
            clickable(chip, 1.06f, action)
            rail.addView(chip, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(8f) })
        }
        return HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(rail)
        }
    }

    // ============================== history =============================
    private fun loadHistory(): List<Recent> {
        val store = getSharedPreferences("vega_home", MODE_PRIVATE)
        val last = HistoryActivity.getLastRecord(this)
        if (last == null) {                       // سابقه پاک شده است
            store.edit().remove("recent").apply()
            return emptyList()
        }
        val saved = store.getString("recent", "").orEmpty().split(';').mapNotNull {
            val p = it.split(':')
            val id = p.getOrNull(0)?.toIntOrNull()
            val verse = p.getOrNull(1)?.toIntOrNull()
            if (id != null && verse != null && id in 1..catalog.size) Recent(id, verse) else null
        }
        val newest = Recent(last.surahId.coerceIn(1, catalog.size), maxOf(1, last.verseNumber))
        val list = (listOf(newest) + saved.filter { it.id != newest.id }).take(10)
        store.edit().putString("recent", list.joinToString(";") { "${it.id}:${it.verse}" }).apply()
        return list
    }

    private fun refreshHistory() {
        val list = loadHistory()
        if (list == shownHistory) return
        val hadFocus = historyBox.hasFocus()
        shownHistory = list
        historyBox.removeAllViews()

        historyBox.addView(sectionHeading(if (list.isEmpty()) "Start your journey" else "Your reading history",
            if (list.isEmpty()) "Your recent surahs will appear here" else "Pick up exactly where you left off"),
            margins(bottom = 12))

        val first = list.firstOrNull() ?: Recent(1, 1)
        val hero = buildHero(first, list.isEmpty())
        heroCard = hero
        historyBox.addView(hero, matchWrap())

        if (list.size > 1) {
            val rail = row().apply {
                setPadding(dp(6f), dp(8f), dp(6f), dp(8f))
                clipToPadding = false
            }
            list.drop(1).forEach { r ->
                rail.addView(recentCard(r), LinearLayout.LayoutParams(dp(190f), dp(104f)).apply { marginEnd = dp(10f) })
            }
            historyBox.addView(HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
                clipToPadding = false
                addView(rail)
            }, margins(top = 8))
        }
        entrance(historyBox, 0)
        if (hadFocus) hero.post { hero.requestFocus() }
    }

    private fun buildHero(r: Recent, fresh: Boolean): View {
        val item = catalog[r.id - 1]
        val percent = if (fresh) 0 else (r.verse * 100 / item.second).coerceIn(0, 100)
        val hero = row().apply {
            background = ArtDrawable(r.id, dp(28f).toFloat(), d)
            setPadding(dp(if (isWide) 34f else 20f), dp(22f), dp(if (isWide) 34f else 20f), dp(22f))
            contentDescription = "Continue ${item.third}, verse ${r.verse}"
        }
        val copy = column()
        copy.addView(text(if (fresh) "BEGIN HERE" else "CONTINUE READING", 10f, VegaPalette.GOLD_LIGHT, true).apply {
            letterSpacing = 0.18f
        })
        copy.addView(text(item.third, if (isWide) 36f else 28f, Color.WHITE, true).apply { setPadding(0, dp(6f), 0, 0) })
        copy.addView(text("Surah ${r.id}  ·  Verse ${r.verse} of ${item.second}", 13f, 0xFFD3DEE6.toInt(), false))
        copy.addView(progressBar(percent), LinearLayout.LayoutParams(dp(if (isWide) 300f else 180f), dp(7f)).apply {
            topMargin = dp(14f)
        })
        copy.addView(text("▶  Read now", 14f, 0xFF152536.toInt(), true).apply {
            background = VegaPalette.goldButton(this@MainActivity, 30f)
            setPadding(dp(20f), dp(10f), dp(20f), dp(10f))
        }, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(16f) })
        hero.addView(copy, LinearLayout.LayoutParams(0, -2, 1f))
        hero.addView(text(item.first, if (isWide) 56f else 34f, VegaPalette.GOLD_LIGHT, false).apply {
            typeface = arabicTypeface
            textDirection = View.TEXT_DIRECTION_RTL
            gravity = Gravity.CENTER
        })
        clickable(hero, 1.015f) { read(r) }
        return hero
    }

    private fun recentCard(r: Recent): View {
        val item = catalog[r.id - 1]
        val card = column().apply {
            background = ArtDrawable(r.id, dp(18f).toFloat(), d)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14f), dp(10f), dp(14f), dp(12f))
            contentDescription = "${item.third}, verse ${r.verse}"
        }
        card.addView(text(item.third, 15f, Color.WHITE, true).apply { maxLines = 1 })
        card.addView(text("Verse ${r.verse} of ${item.second}", 11f, 0xFFD3DEE6.toInt(), false))
        card.addView(progressBar((r.verse * 100 / item.second).coerceIn(0, 100)),
            LinearLayout.LayoutParams(-1, dp(5f)).apply { topMargin = dp(10f) })
        clickable(card, 1.06f) { read(r) }
        return card
    }

    private fun progressBar(percent: Int): View {
        val bar = row().apply {
            weightSum = 100f
            background = rounded(0x55FFFFFF, 10f)
        }
        bar.addView(View(this).apply { background = rounded(VegaPalette.GOLD_LIGHT, 10f) },
            LinearLayout.LayoutParams(0, -1, percent.toFloat()))
        return bar
    }

    // ============================== surahs ==============================
    private fun buildSurahSection(): View {
        val section = column().apply { clipChildren = false }
        section.addView(sectionHeading("Explore the Surahs", "114 chapters · One timeless message"), margins(bottom = 14))
        searchField = EditText(this).apply {
            hint = "Search by Surah name or number"
            setHintTextColor(0xFF8FA3B8.toInt())
            setTextColor(VegaPalette.TEXT)
            textSize = 14f
            setSingleLine(true)
            setPadding(dp(20f), dp(11f), dp(20f), dp(11f))
            background = VegaPalette.focusedCard(this@MainActivity, 30f)
            isFocusableInTouchMode = true
        }
        section.addView(searchField, LinearLayout.LayoutParams(-1, dp(50f)).apply { bottomMargin = dp(12f) })
        surahGrid = GridLayout(this).apply {
            columnCount = gridColumns
            clipChildren = false
        }
        section.addView(surahGrid, matchWrap())
        populateSurahGrid("")
        searchField.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) =
                populateSurahGrid(s?.toString().orEmpty())
            override fun afterTextChanged(s: Editable?) {}
        })
        return section
    }

    private fun populateSurahGrid(query: String) {
        surahGrid.removeAllViews()
        val q = query.trim().lowercase()
        val matches = catalog.withIndex().filter { (index, value) ->
            q.isEmpty() || value.first.contains(q) || value.third.lowercase().contains(q) ||
                (index + 1).toString().contains(q)
        }
        matches.forEachIndexed { i, indexed ->
            val item = indexed.value
            val card = surahCard(indexed.index + 1, item.first, item.second, item.third)
            surahGrid.addView(card, GridLayout.LayoutParams(
                GridLayout.spec(i / gridColumns), GridLayout.spec(i % gridColumns, 1f)
            ).apply {
                width = 0
                height = dp(if (isWide) 122f else 112f)
                setMargins(dp(6f), dp(6f), dp(6f), dp(6f))
            })
            if (q.isEmpty() && i < 12) entrance(card, i + 1)
        }
        if (matches.isEmpty()) {
            val empty = text("No Surah found. Try another name.", 14f, VegaPalette.MUTED, false).apply {
                gravity = Gravity.CENTER
            }
            surahGrid.addView(empty, GridLayout.LayoutParams(GridLayout.spec(0), GridLayout.spec(0, gridColumns)).apply {
                width = -1
                height = dp(70f)
            })
        }
    }

    private fun surahCard(id: Int, arabic: String, verses: Int, english: String): View {
        val card = column().apply {
            background = ArtDrawable(id, dp(20f).toFloat(), d)
            setPadding(dp(13f), dp(9f), dp(13f), dp(10f))
            contentDescription = "Surah $id, $english, $verses verses"
        }
        card.addView(text(id.toString().padStart(3, '0'), 10f, VegaPalette.GOLD_LIGHT, true).apply { letterSpacing = 0.08f })
        card.addView(text(arabic, if (isWide) 25f else 22f, Color.WHITE, false).apply {
            typeface = arabicTypeface
            gravity = Gravity.CENTER
            textDirection = View.TEXT_DIRECTION_RTL
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        val bottom = row()
        bottom.addView(text(english, 11f, Color.WHITE, true).apply { maxLines = 1 }, LinearLayout.LayoutParams(0, -2, 1f))
        bottom.addView(text("$verses ayahs", 9f, 0xFFD3DEE6.toInt(), false))
        card.addView(bottom)
        clickable(card, 1.07f) {
            startActivity(Intent(this, DetailsActivity::class.java).apply {
                putExtra("SURAH_ID", id)
                putExtra("SURAH_NAME", english)
                putExtra("VERSE_COUNT", verses)
                putExtra("SURAH_ARABIC", arabic)
            })
        }
        return card
    }

    // ============================== helpers =============================
    /** طرح یکتای هر سوره: گرادیان، هاله، ستاره و تپه؛ هنگام فوکوس حاشیهٔ طلایی */
    private class ArtDrawable(seed: Int, private val radius: Float, private val density: Float) : Drawable() {
        private val r = Random(seed * 7919)
        private val hue = (seed * 137.508f + 190f) % 360f
        private val stars = FloatArray(36) { r.nextFloat() }
        private val orbX = 0.62f + r.nextFloat() * 0.3f
        private val hill = r.nextFloat()
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rect = RectF()
        private val clip = Path()
        private val hills = Path()
        private var fill: Shader? = null
        private var halo: Shader? = null
        private var focused = false

        private fun color(shift: Float, s: Float, v: Float) =
            Color.HSVToColor(floatArrayOf((hue + shift) % 360f, s, v))

        override fun onBoundsChange(b: Rect) {
            rect.set(b)
            val w = rect.width()
            val h = rect.height()
            clip.reset()
            clip.addRoundRect(rect, radius, radius, Path.Direction.CW)
            fill = LinearGradient(0f, 0f, w, h, color(0f, 0.75f, 0.34f), color(55f, 0.8f, 0.14f), Shader.TileMode.CLAMP)
            halo = RadialGradient(w * orbX, h * 0.25f, h * 0.8f,
                Color.argb(110, 255, 236, 190), Color.argb(0, 255, 236, 190), Shader.TileMode.CLAMP)
            hills.reset()
            hills.moveTo(0f, h)
            hills.lineTo(0f, h * 0.82f)
            hills.cubicTo(w * 0.25f, h * (0.6f + hill * 0.25f), w * 0.55f, h * (0.95f - hill * 0.2f), w, h * 0.72f)
            hills.lineTo(w, h)
            hills.close()
        }

        override fun draw(canvas: Canvas) {
            val w = rect.width()
            val h = rect.height()
            canvas.save()
            canvas.clipPath(clip)
            paint.style = Paint.Style.FILL
            paint.color = Color.BLACK
            paint.shader = fill
            canvas.drawRect(rect, paint)
            paint.shader = halo
            canvas.drawRect(rect, paint)
            paint.shader = null
            paint.color = Color.argb(170, 255, 255, 255)
            var i = 0
            while (i < stars.size) {
                canvas.drawCircle(stars[i] * w, stars[i + 1] * h * 0.65f, (0.4f + stars[i + 2]) * density, paint)
                i += 3
            }
            paint.color = Color.argb(75, 0, 0, 0)
            canvas.drawPath(hills, paint)
            canvas.restore()

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = (if (focused) 3f else 1f) * density
            paint.color = if (focused) VegaPalette.GOLD_LIGHT else Color.argb(70, 255, 255, 255)
            val inset = paint.strokeWidth / 2
            canvas.drawRoundRect(inset, inset, w - inset, h - inset, radius, radius, paint)
        }

        override fun isStateful() = true
        override fun onStateChange(state: IntArray): Boolean {
            val now = android.R.attr.state_focused in state
            if (now == focused) return false
            focused = now
            invalidateSelf()
            return true
        }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity() = PixelFormat.TRANSLUCENT
    }

    private fun clickable(view: View, zoom: Float, action: () -> Unit) {
        view.isFocusable = true
        view.isFocusableInTouchMode = true
        view.isClickable = true
        view.setOnClickListener { action() }
        view.setOnFocusChangeListener { v, focused ->
            val scale = if (focused) zoom else 1f
            v.animate().scaleX(scale).scaleY(scale).setDuration(160).start()
            v.elevation = if (focused) dp(10f).toFloat() else 0f
        }
    }

    private fun entrance(view: View, order: Int) {
        view.alpha = 0f
        view.translationY = dp(26f).toFloat()
        view.animate().alpha(1f).translationY(0f).setStartDelay(order * 45L)
            .setDuration(420).setInterpolator(DecelerateInterpolator(2f))
            .withEndAction { view.animate().setStartDelay(0) }.start()
    }

    private fun rounded(color: Int, radius: Float) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun row() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    private fun sectionHeading(title: String, subtitle: String): View {
        val box = column()
        box.addView(text(title, if (isWide) 22f else 20f, VegaPalette.TEXT, true))
        box.addView(text(subtitle, 11f, 0xFFB4C2CF.toInt(), false))
        return box
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean): TextView = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun matchWrap() = LinearLayout.LayoutParams(-1, -2)
    private fun margins(top: Int = 0, bottom: Int = 0) = matchWrap().apply {
        topMargin = dp(top.toFloat())
        bottomMargin = dp(bottom.toFloat())
    }

    private fun read(r: Recent) {
        val item = catalog[r.id - 1]
        startActivity(Intent(this, VerseDetailActivity::class.java).apply {
            putExtra("SURAH_ID", r.id)
            putExtra("SURAH_NAME", item.third)
            putExtra("VERSE_NUMBER", r.verse)
            putExtra("VERSE_COUNT", item.second)
        })
    }

    private fun openHistory() = startActivity(Intent(this, HistoryActivity::class.java))
    private fun openDownloads() = startActivity(Intent(this, DownloadActivity::class.java))

    private fun scrollToSurahs() {
        surahGrid.getChildAt(0)?.requestFocus()
    }
}
