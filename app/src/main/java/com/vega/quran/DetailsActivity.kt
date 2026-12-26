package com.vega.quran

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class DetailsActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_details)
        if (savedInstanceState == null) {
            val fragment = VerseSelectionFragment().apply {
                arguments = intent.extras
            }
            supportFragmentManager.beginTransaction()
                .replace(R.id.details_fragment, fragment)
                .commitNow()
        }
    }

    companion object {
        const val SHARED_ELEMENT_NAME = "hero"
        const val MOVIE = "Movie"
    }

    class VerseSelectionFragment : Fragment() {

        private var surahId: Int = 0
        private var surahName: String = ""
        private var verseCount: Int = 0
        private var surahArabic: String = ""

        override fun onCreateView(
            inflater: android.view.LayoutInflater,
            container: ViewGroup?,
            savedInstanceState: Bundle?
        ): View {
            surahName = arguments?.getString("SURAH_NAME") ?: ""
            verseCount = arguments?.getInt("VERSE_COUNT") ?: 0
            surahId = arguments?.getInt("SURAH_ID") ?: 0
            surahArabic = arguments?.getString("SURAH_ARABIC") ?: ""

            val widthDp = (resources.displayMetrics.widthPixels / resources.displayMetrics.density).toInt()
            val wide = widthDp >= 720
            val spanCount = when {
                widthDp >= 1500 -> 9
                widthDp >= 1100 -> 7
                widthDp >= 760 -> 6
                widthDp >= 520 -> 4
                else -> 3
            }
            fun dp(value: Float) = (value * resources.displayMetrics.density).toInt()
            val root = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(VegaPalette.BACKGROUND)
                setPadding(dp(if (wide) 34f else 17f), dp(if (wide) 28f else 18f),
                    dp(if (wide) 34f else 17f), dp(14f))
                gravity = Gravity.CENTER_HORIZONTAL
            }

            val header = TextView(requireContext()).apply {
                text = "${surahName}"
                textSize = if (wide) 29f else 24f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(VegaPalette.GOLD_LIGHT)
                setPadding(0, 0, 0, dp(7f))
                gravity = Gravity.CENTER
            }
            root.addView(header, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ))
            if (surahArabic.isNotBlank()) {
                root.addView(TextView(requireContext()).apply {
                    text = surahArabic
                    textSize = if (wide) 31f else 27f
                    typeface = Typeface.createFromAsset(requireContext().assets, "fonts/Amiri.ttf")
                    setTextColor(VegaPalette.GOLD)
                    gravity = Gravity.CENTER
                    textDirection = View.TEXT_DIRECTION_RTL
                    setPadding(0, 0, 0, dp(9f))
                }, LinearLayout.LayoutParams(-1, -2))
            }

            val subHeader = TextView(requireContext()).apply {
                text = "${verseCount} verses   ·   Select a verse"
                textSize = if (wide) 16f else 14f
                setTextColor(VegaPalette.MUTED)
                setPadding(0, 0, 0, dp(15f))
                gravity = Gravity.CENTER
            }
            root.addView(subHeader, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ))

            val spacingPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 12f, resources.displayMetrics
            ).toInt()

            val recyclerView = RecyclerView(requireContext()).apply {
                layoutManager = GridLayoutManager(context, spanCount)
                adapter = VerseAdapter(verseCount, surahName, surahId, if (wide) 100 else 76, if (wide) 27f else 21f)
                isFocusable = true
                descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
                setPadding(spacingPx, spacingPx, spacingPx, spacingPx)
                clipToPadding = false
                addItemDecoration(GridSpacingDecoration(spanCount, spacingPx))
            }

            root.addView(recyclerView, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            ))
            recyclerView.post {
                recyclerView.getChildAt(0)?.requestFocus()
            }

            return root
        }
    }

    class VerseAdapter(
        private val verseCount: Int,
        private val surahName: String,
        private val surahId: Int,
        private val cardHeightDp: Int,
        private val numberTextSize: Float
    ) : RecyclerView.Adapter<VerseAdapter.ButtonHolder>() {

        private var selectedPosition = -1

        class ButtonHolder(view: View) : RecyclerView.ViewHolder(view) {
            val textView: TextView = view as TextView
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ButtonHolder {
            val context = parent.context
            val button = TextView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP, cardHeightDp.toFloat(), context.resources.displayMetrics
                    ).toInt()
                )
                gravity = Gravity.CENTER
                textSize = numberTextSize
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                isFocusable = true
                isClickable = true
            }
            return ButtonHolder(button)
        }

        override fun onBindViewHolder(holder: ButtonHolder, position: Int) {
            val verseNumber = position + 1
            holder.textView.text = verseNumber.toString()

            holder.textView.background = createButtonBackground(position == selectedPosition)

            holder.textView.setOnClickListener {
                val previousSelected = selectedPosition
                selectedPosition = holder.adapterPosition
                if (previousSelected != -1) {
                    notifyItemChanged(previousSelected)
                }
                notifyItemChanged(selectedPosition)

                // باز کردن اکتیویتی سوم به جای Toast
                val intent = Intent(holder.itemView.context, VerseDetailActivity::class.java).apply {
                    putExtra("SURAH_NAME", surahName)
                    putExtra("SURAH_ID", surahId)
                    putExtra("VERSE_NUMBER", verseNumber)
                    putExtra("VERSE_COUNT", verseCount)
                }
                holder.itemView.context.startActivity(intent)
            }
        }

        override fun getItemCount() = verseCount

        private fun createButtonBackground(isSelected: Boolean): StateListDrawable {
            val stateList = StateListDrawable()

            val selectedDrawable = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 20f
                setColor(0xFF20384A.toInt())
                setStroke(4, VegaPalette.GOLD_LIGHT)
            }

            val focusedDrawable = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 20f
                setColor(VegaPalette.SURFACE_RAISED)
                setStroke(3, VegaPalette.GOLD_LIGHT)
            }

            val normalDrawable = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 20f
                setColor(VegaPalette.SURFACE)
                setStroke(1, VegaPalette.LINE)
            }

            stateList.addState(intArrayOf(android.R.attr.state_selected), selectedDrawable)
            stateList.addState(intArrayOf(android.R.attr.state_focused), focusedDrawable)
            stateList.addState(intArrayOf(), normalDrawable)

            if (isSelected) {
                stateList.state = intArrayOf(android.R.attr.state_selected)
            }

            return stateList
        }
    }

    class GridSpacingDecoration(
        private val spanCount: Int,
        private val spacing: Int
    ) : RecyclerView.ItemDecoration() {
        override fun getItemOffsets(
            outRect: android.graphics.Rect,
            view: View,
            parent: RecyclerView,
            state: RecyclerView.State
        ) {
            val position = parent.getChildAdapterPosition(view)
            if (position == RecyclerView.NO_POSITION) return
            val column = position % spanCount
            outRect.left = spacing - column * spacing / spanCount
            outRect.right = (column + 1) * spacing / spanCount
            if (position < spanCount) outRect.top = spacing
            outRect.bottom = spacing
        }
    }
}