package com.vega.quran

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.FragmentActivity
import kotlin.math.max

/**
 * Vega Quran home. One native, responsive experience for touch devices and Android TV.
 * Every card is a real focus target so the entire interface is operable with a D-pad / remote.
 */
class MainActivity : FragmentActivity() {

    private val catalog = SurahCatalog.all
    private val arabicTypeface: Typeface by lazy(LazyThreadSafetyMode.NONE) {
        Typeface.createFromAsset(assets, "fonts/Amiri.ttf")
    }
    private lateinit var surahGrid: GridLayout
    private lateinit var searchField: EditText
    private var gridColumns = 2
    private var isWide = false
    private var homeEntryFocus: View? = null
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
        setContentView(buildHome(widthDp))
        window.decorView.post { homeEntryFocus?.requestFocus() }
    }

    private fun buildHome(widthDp: Int): View {
        val shell = FrameLayout(this)
        shell.addView(VegaBackdropView(this), FrameLayout.LayoutParams(-1, -1))

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
            descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
            clipToPadding = false
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(if (isWide) 54f else 20f), dp(if (isWide) 26f else 15f),
                dp(if (isWide) 54f else 20f), dp(44f))
        }
        content.addView(buildTopBar(), matchWrap())
        content.addView(buildNavigation(), margins(top = if (isWide) 22 else 14, bottom = 22))
        content.addView(buildHero(), margins(bottom = 26))
        content.addView(buildLibraryTools(), margins(bottom = 30))
        content.addView(buildSurahSection(), matchWrap())

        val footer = text("VEGA QURAN     ·     READ  /  LISTEN  /  REFLECT", 10f, 0xFF73869A.toInt(), true).apply {
            letterSpacing = 0.18f
            gravity = Gravity.CENTER
            setPadding(0, dp(36f), 0, 0)
        }
        content.addView(footer, matchWrap())
        scroll.addView(content)
        shell.addView(scroll, FrameLayout.LayoutParams(-1, -1))
        return shell
    }

    private fun buildTopBar(): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val mark = VegaBrandMark(this)
        bar.addView(mark, LinearLayout.LayoutParams(dp(54f), dp(54f)))

        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(13f), 0, 0, 0)
        }
        brand.addView(text("VEGA", if (isWide) 25f else 22f, VegaPalette.GOLD_LIGHT, true).apply {
            letterSpacing = 0.22f
        })
        brand.addView(text("Q U R A N", 9f, VegaPalette.MUTED, true).apply { letterSpacing = 0.25f })
        bar.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))

        if (isWide) {
            bar.addView(topAction("HISTORY") { openHistory() }, wrapMargins(start = 8))
            bar.addView(topAction("AUDIO") { openDownloads() }, wrapMargins(start = 8))
            bar.addView(topAction("ABOUT") { startActivity(Intent(this, AboutActivity::class.java)) }, wrapMargins(start = 8))
        } else {
            bar.addView(topAction("⋯") { openHistory() }, wrapMargins(start = 5))
        }
        return bar
    }

    private fun buildNavigation(): View {
        val rail = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val navItems = listOf(
            "Discover" to { scrollToSurahs() },
            "Continue" to { continueReading() },
            "Audio library" to { openDownloads() },
            "Reading history" to { openHistory() },
            "Settings" to { startActivity(Intent(this, SettingsActivity::class.java)) }
        )
        navItems.forEachIndexed { index, item ->
            val chip = navChip(item.first, selected = index == 0, action = item.second)
            rail.addView(chip, wrapMargins(end = 8))
        }
        return HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            isFillViewport = false
            addView(rail)
        }
    }

    private fun buildHero(): View {
        val hero = LinearLayout(this).apply {
            orientation = if (isWide) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF142C3B.toInt(), 0xFF12392F.toInt(), 0xFF102536.toInt())
            ).apply {
                cornerRadius = dp(30f).toFloat()
                setStroke(dp(1f), 0x886E8065.toInt())
            }
            setPadding(dp(if (isWide) 36f else 24f), dp(if (isWide) 31f else 25f),
                dp(if (isWide) 36f else 24f), dp(if (isWide) 31f else 25f))
        }

        val copy = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = if (isWide) Gravity.CENTER_VERTICAL else Gravity.CENTER_HORIZONTAL
        }
        copy.addView(text("A QUIETER SPACE FOR THE WORDS THAT MATTER", 10f, VegaPalette.GOLD, true).apply {
            letterSpacing = 0.13f
            gravity = if (isWide) Gravity.START else Gravity.CENTER
        }, matchWrap())
        copy.addView(text("The Qur’an,\ncloser to your heart.", if (isWide) 37f else 31f,
            VegaPalette.TEXT, true).apply {
            setLineSpacing(dp(2f).toFloat(), 1.02f)
            gravity = if (isWide) Gravity.START else Gravity.CENTER
            setPadding(0, dp(14f), 0, dp(10f))
        }, matchWrap())
        copy.addView(text("Read with presence. Listen with wonder.\nA complete Quran experience, beautifully at home on every screen.",
            14f, 0xFFC0CDD5.toInt(), false).apply {
            gravity = if (isWide) Gravity.START else Gravity.CENTER
            setLineSpacing(dp(4f).toFloat(), 1f)
        }, matchWrap())

        val bismillah = text("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", if (isWide) 27f else 24f,
            VegaPalette.GOLD_LIGHT, false).apply {
            typeface = arabicTypeface
            gravity = if (isWide) Gravity.START else Gravity.CENTER
            textDirection = View.TEXT_DIRECTION_RTL
            setPadding(0, dp(16f), 0, dp(15f))
        }
        copy.addView(bismillah, matchWrap())

        val recent = HistoryActivity.getLastRecord(this)
        val resumeTitle = if (recent != null) "Continue · ${recent.surahName}" else "Begin with Al-Fātiḥah"
        val resumeSub = if (recent != null) "Surah ${recent.surahId}  ·  Verse ${recent.verseNumber}" else "Your journey begins here · 7 verses"
        val resume = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            background = VegaPalette.goldButton(this@MainActivity, 17f)
            setPadding(dp(20f), dp(13f), dp(20f), dp(13f))
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            contentDescription = "Continue Quran reading"
            setOnClickListener { continueReading() }
            setOnFocusChangeListener { view, hasFocus ->
                view.scaleX = if (hasFocus) 1.035f else 1f
                view.scaleY = if (hasFocus) 1.035f else 1f
                view.elevation = if (hasFocus) dp(9f).toFloat() else 0f
            }
        }
        resume.addView(text(resumeTitle, 16f, 0xFF152536.toInt(), true))
        resume.addView(text(resumeSub, 11f, 0xFF3B4D54.toInt(), false).apply { setPadding(0, dp(2f), 0, 0) })
        val resumeParams = LinearLayout.LayoutParams(if (isWide) dp(275f) else -1, -2).apply {
            topMargin = dp(17f)
        }
        copy.addView(resume, resumeParams)
        homeEntryFocus = resume
        hero.addView(copy, LinearLayout.LayoutParams(if (isWide) 0 else -1, -2, if (isWide) 1.5f else 0f))

        val artwork = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(16f), dp(14f), dp(16f), dp(8f))
        }
        val sealFrame = FrameLayout(this)
        sealFrame.addView(VegaBrandMark(this), FrameLayout.LayoutParams(dp(if (isWide) 190f else 134f), dp(if (isWide) 190f else 134f), Gravity.CENTER))
        artwork.addView(sealFrame, LinearLayout.LayoutParams(-1, dp(if (isWide) 210f else 146f)))
        artwork.addView(text("A LIGHT THAT TRAVELS WITH YOU", 9f, 0xFFC3D1D1.toInt(), true).apply {
            gravity = Gravity.CENTER
            letterSpacing = 0.16f
            setPadding(0, dp(7f), 0, 0)
        })
        if (isWide) hero.addView(artwork, LinearLayout.LayoutParams(0, -1, 0.72f))
        else hero.addView(artwork, matchWrap())
        return hero
    }

    private fun buildLibraryTools(): View {
        val section = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        section.addView(sectionHeading("A world of ways to connect", "Your reading space"), margins(bottom = 13))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val tools = listOf(
            Triple("◉", "Listen", "Four reciters") to { openDownloads() },
            Triple("▤", "Your journey", "Reading history") to { openHistory() },
            Triple("✧", "Make it yours", "Styles & settings") to { startActivity(Intent(this, SettingsActivity::class.java)) },
            Triple("❖", "The project", "About Vega") to { startActivity(Intent(this, AboutActivity::class.java)) }
        )
        tools.forEachIndexed { index, pair ->
            val tile = actionTile(pair.first.first, pair.first.second, pair.first.third, pair.second)
            val p = LinearLayout.LayoutParams(if (isWide) 0 else dp(190f), dp(104f))
            if (isWide) p.weight = 1f
            if (index > 0) p.leftMargin = dp(9f)
            row.addView(tile, p)
        }
        if (isWide) section.addView(row)
        else section.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
        })
        return section
    }

    private fun buildSurahSection(): View {
        val section = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        section.addView(sectionHeading("Explore the Surahs", "114 chapters · One timeless message"), margins(bottom = 14))

        searchField = EditText(this).apply {
            hint = "Search by Surah name or number"
            setHintTextColor(0xFF8495A8.toInt())
            setTextColor(VegaPalette.TEXT)
            textSize = 14f
            setSingleLine(true)
            setPadding(dp(17f), dp(11f), dp(17f), dp(11f))
            background = GradientDrawable().apply {
                cornerRadius = dp(15f).toFloat()
                setColor(0xDD102033.toInt())
                setStroke(dp(1f), 0x99506A7C.toInt())
            }
            isFocusable = true
            isFocusableInTouchMode = true
        }
        section.addView(searchField, LinearLayout.LayoutParams(-1, dp(49f)).apply {
            bottomMargin = dp(14f)
        })

        surahGrid = GridLayout(this).apply {
            columnCount = gridColumns
            useDefaultMargins = false
            alignmentMode = GridLayout.ALIGN_BOUNDS
        }
        section.addView(surahGrid, matchWrap())
        populateSurahGrid("")
        searchField.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = populateSurahGrid(s?.toString().orEmpty())
            override fun afterTextChanged(s: Editable?) {}
        })
        return section
    }

    private fun populateSurahGrid(query: String) {
        if (!::surahGrid.isInitialized) return
        surahGrid.removeAllViews()
        val q = query.trim().lowercase()
        val matches = catalog.withIndex().filter { indexed ->
            val value = indexed.value
            q.isEmpty() || value.first.lowercase().contains(q) || value.third.lowercase().contains(q) ||
                (indexed.index + 1).toString().contains(q)
        }
        matches.forEachIndexed { visibleIndex, indexed ->
            val surahId = indexed.index + 1
            val item = indexed.value
            val card = surahCard(surahId, item.first, item.second, item.third)
            val params = GridLayout.LayoutParams(
                GridLayout.spec(visibleIndex / gridColumns),
                GridLayout.spec(visibleIndex % gridColumns, 1f)
            ).apply {
                width = 0
                height = dp(if (isWide) 112f else 105f)
                setMargins(dp(5f), dp(5f), dp(5f), dp(5f))
            }
            surahGrid.addView(card, params)
        }
        if (matches.isEmpty()) {
            val empty = text("No Surah found. Try another name.", 14f, VegaPalette.MUTED, false).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(24f), 0, dp(24f))
            }
            surahGrid.addView(empty, GridLayout.LayoutParams(GridLayout.spec(0), GridLayout.spec(0, gridColumns)).apply {
                width = -1
                height = dp(70f)
            })
        }
    }

    private fun surahCard(id: Int, arabic: String, verses: Int, english: String): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            background = VegaPalette.focusedCard(this@MainActivity, 17f)
            setPadding(dp(12f), dp(10f), dp(12f), dp(9f))
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            contentDescription = "Surah $id, $english, $verses verses"
            setOnClickListener { openSurah(id, arabic, verses, english) }
            setOnFocusChangeListener { view, focused ->
                view.scaleX = if (focused) 1.035f else 1f
                view.scaleY = if (focused) 1.035f else 1f
                view.elevation = if (focused) dp(8f).toFloat() else 0f
            }
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val number = text(id.toString().padStart(3, '0'), 10f, VegaPalette.GOLD, true).apply { letterSpacing = 0.08f }
        top.addView(number, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(text("✦", 10f, 0xFF7E9B91.toInt(), false))
        card.addView(top)
        card.addView(text(arabic, if (isWide) 23f else 21f, VegaPalette.TEXT, false).apply {
            typeface = arabicTypeface
            gravity = Gravity.CENTER
            textDirection = View.TEXT_DIRECTION_RTL
            setPadding(0, dp(1f), 0, dp(1f))
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        val bottom = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        bottom.addView(text(english, 11f, 0xFFC2CFD7.toInt(), true), LinearLayout.LayoutParams(0, -2, 1f))
        bottom.addView(text("$verses ayahs", 9f, VegaPalette.MUTED, false))
        card.addView(bottom)
        return card
    }

    private fun sectionHeading(titleText: String, subtitle: String): View {
        val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val copy = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        copy.addView(text(titleText, if (isWide) 22f else 20f, VegaPalette.TEXT, true))
        copy.addView(text(subtitle, 11f, VegaPalette.MUTED, false).apply { setPadding(0, dp(3f), 0, 0) })
        line.addView(copy, LinearLayout.LayoutParams(0, -2, 1f))
        line.addView(text("✧", 24f, VegaPalette.GOLD, false))
        return line
    }

    private fun actionTile(icon: String, title: String, subtitle: String, action: () -> Unit): View {
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            background = VegaPalette.focusedCard(this@MainActivity, 18f)
            setPadding(dp(15f), dp(13f), dp(15f), dp(12f))
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            setOnClickListener { action() }
            setOnFocusChangeListener { view, focused ->
                view.scaleX = if (focused) 1.025f else 1f
                view.scaleY = if (focused) 1.025f else 1f
            }
        }
        tile.addView(text(icon, 19f, VegaPalette.GOLD, true))
        tile.addView(text(title, 14f, VegaPalette.TEXT, true).apply { setPadding(0, dp(4f), 0, 0) })
        tile.addView(text(subtitle, 10f, VegaPalette.MUTED, false).apply { setPadding(0, dp(2f), 0, 0) })
        return tile
    }

    private fun navChip(label: String, selected: Boolean, action: () -> Unit): View = TextView(this).apply {
        text = label
        textSize = 12f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(if (selected) 0xFF172636.toInt() else 0xFFBAC6CE.toInt())
        gravity = Gravity.CENTER
        setPadding(dp(16f), dp(9f), dp(16f), dp(9f))
        background = if (selected) VegaPalette.goldButton(this@MainActivity, 30f) else GradientDrawable().apply {
            cornerRadius = dp(30f).toFloat()
            setColor(0x331A2D3F)
            setStroke(dp(1f), 0x66465C70)
        }
        isFocusable = true
        isFocusableInTouchMode = true
        isClickable = true
        setOnClickListener { action() }
    }

    private fun topAction(label: String, action: () -> Unit): View = TextView(this).apply {
        text = label
        textSize = 10f
        letterSpacing = 0.06f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        setTextColor(VegaPalette.TEXT)
        setPadding(dp(13f), dp(10f), dp(13f), dp(10f))
        background = VegaPalette.focusedCard(this@MainActivity, 13f)
        isFocusable = true
        isFocusableInTouchMode = true
        isClickable = true
        setOnClickListener { action() }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean): TextView = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        includeFontPadding = true
    }

    private fun matchWrap() = LinearLayout.LayoutParams(-1, -2)
    private fun margins(start: Int = 0, top: Int = 0, end: Int = 0, bottom: Int = 0) =
        LinearLayout.LayoutParams(-1, -2).apply {
            if (start != 0) marginStart = dp(start.toFloat())
            if (top != 0) topMargin = dp(top.toFloat())
            if (end != 0) marginEnd = dp(end.toFloat())
            if (bottom != 0) bottomMargin = dp(bottom.toFloat())
        }
    private fun wrapMargins(start: Int = 0, top: Int = 0, end: Int = 0, bottom: Int = 0) =
        LinearLayout.LayoutParams(-2, -2).apply {
            if (start != 0) marginStart = dp(start.toFloat())
            if (top != 0) topMargin = dp(top.toFloat())
            if (end != 0) marginEnd = dp(end.toFloat())
            if (bottom != 0) bottomMargin = dp(bottom.toFloat())
        }

    private fun openSurah(id: Int, arabic: String, verses: Int, english: String) {
        startActivity(Intent(this, DetailsActivity::class.java).apply {
            putExtra("SURAH_ID", id)
            putExtra("SURAH_NAME", english)
            putExtra("VERSE_COUNT", verses)
            putExtra("SURAH_ARABIC", arabic)
        })
    }

    private fun continueReading() {
        val record = HistoryActivity.getLastRecord(this)
        val surahId = record?.surahId ?: 1
        val surahName = record?.surahName ?: "Al-Fatiha"
        val verse = max(1, record?.verseNumber ?: 1)
        val total = record?.totalVerses ?: 7
        startActivity(Intent(this, VerseDetailActivity::class.java).apply {
            putExtra("SURAH_ID", surahId)
            putExtra("SURAH_NAME", surahName)
            putExtra("VERSE_NUMBER", verse)
            putExtra("VERSE_COUNT", total)
        })
    }

    private fun openHistory() = startActivity(Intent(this, HistoryActivity::class.java))
    private fun openDownloads() = startActivity(Intent(this, DownloadActivity::class.java))

    private fun scrollToSurahs() {
        if (::surahGrid.isInitialized && surahGrid.childCount > 0) {
            surahGrid.getChildAt(0)?.requestFocus()
        }
    }
}
