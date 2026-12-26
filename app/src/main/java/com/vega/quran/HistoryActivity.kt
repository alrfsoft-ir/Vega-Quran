package com.vega.quran

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.FragmentActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryActivity : FragmentActivity() {

    private val historyList = mutableListOf<HistoryRecord>()
    private val d get() = resources.displayMetrics.density
    private fun dp(value: Float) = (value * d).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = VegaPalette.BACKGROUND
        window.navigationBarColor = VegaPalette.BACKGROUND
        migrateHistoryIfNeeded()
        loadHistory()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(VegaPalette.BACKGROUND)
            setPadding(dp(20f), dp(23f), dp(20f), dp(12f))
        }
        root.addView(TextView(this).apply {
            text = "YOUR READING JOURNEY"
            textSize = 10f
            letterSpacing = 0.18f
            setTextColor(VegaPalette.GOLD)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(this).apply {
            text = "Pick up where your heart left off."
            textSize = 23f
            setTextColor(VegaPalette.TEXT)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(0, dp(7f), 0, dp(3f))
        })
        root.addView(TextView(this).apply {
            text = "Your recently opened verses are kept on this device."
            textSize = 12f
            setTextColor(VegaPalette.MUTED)
            setPadding(0, 0, 0, dp(17f))
        })
        val recyclerView = RecyclerView(this).apply {
            layoutParams = ViewGroup.LayoutParams(-1, 0)
            setBackgroundColor(VegaPalette.BACKGROUND)
            layoutManager = LinearLayoutManager(this@HistoryActivity)
            adapter = HistoryAdapter()
            isFocusable = false
            clipToPadding = false
            setPadding(0, dp(5f), 0, dp(18f))
            addItemDecoration(object : RecyclerView.ItemDecoration() {
                override fun getItemOffsets(outRect: android.graphics.Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
                    outRect.bottom = dp(9f)
                }
            })
        }
        root.addView(recyclerView, LinearLayout.LayoutParams(-1, 0, 1f))
        val back = TextView(this).apply {
            text = "←   Back to Vega Quran"
            textSize = 14f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(VegaPalette.GOLD_LIGHT)
            gravity = Gravity.CENTER
            setPadding(dp(18f), dp(13f), dp(18f), dp(13f))
            background = VegaPalette.focusedCard(this@HistoryActivity, 15f)
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            setOnClickListener { finish() }
        }
        root.addView(back, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(9f) })
        setContentView(root)
    }

    private fun migrateHistoryIfNeeded() {
        // Bump the schema marker without discarding the user's existing reading history.
        try {
            val p = getSharedPreferences("quran_history", MODE_PRIVATE)
            if (p.getInt("_v", 1) < 2) p.edit().putInt("_v", 2).apply()
        } catch (_: Exception) {}
    }

    private fun loadHistory() {
        historyList.clear()
        try {
            val prefs = getSharedPreferences("quran_history", MODE_PRIVATE)
            val arr = JSONArray(prefs.getString("history_list", "[]") ?: "[]")
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                historyList.add(HistoryRecord(
                    obj.getInt("surahId"), obj.getString("surahName"), obj.getInt("verseNumber"),
                    obj.getInt("totalVerses"), obj.getLong("timestamp")
                ))
            }
            historyList.reverse()
        } catch (_: Exception) {}
    }

    inner class HistoryAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemViewType(position: Int) = if (historyList.isEmpty()) 1 else 0

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val tv = TextView(parent.context).apply {
                layoutParams = ViewGroup.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT)
                setPadding(dp(20f), dp(18f), dp(20f), dp(18f))
                textSize = 15f
                setTextColor(VegaPalette.TEXT)
                background = VegaPalette.focusedCard(parent.context, 17f)
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                minHeight = dp(76f)
                gravity = Gravity.CENTER_VERTICAL
            }
            return object : RecyclerView.ViewHolder(tv) {}
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val tv = holder.itemView as TextView
            if (historyList.isEmpty()) {
                tv.text = "Begin your journey\nStart reading from Al-Fātiḥah · Verse 1"
                tv.setOnClickListener {
                    startActivity(Intent(this@HistoryActivity, VerseDetailActivity::class.java).apply {
                        putExtra("SURAH_ID", 1); putExtra("SURAH_NAME", "Al-Fatiha")
                        putExtra("VERSE_NUMBER", 1); putExtra("VERSE_COUNT", 7)
                    })
                }
            } else {
                val record = historyList[position]
                val df = SimpleDateFormat("yyyy/MM/dd  ·  HH:mm", Locale.getDefault())
                tv.text = "${record.surahName}  ·  Verse ${record.verseNumber}\n${df.format(Date(record.timestamp))}"
                tv.setOnClickListener {
                    startActivity(Intent(this@HistoryActivity, VerseDetailActivity::class.java).apply {
                        putExtra("SURAH_ID", record.surahId); putExtra("SURAH_NAME", record.surahName)
                        putExtra("VERSE_NUMBER", record.verseNumber); putExtra("VERSE_COUNT", record.totalVerses)
                    })
                }
            }
        }

        override fun getItemCount() = if (historyList.isEmpty()) 1 else historyList.size
    }

    data class HistoryRecord(
        val surahId: Int,
        val surahName: String,
        val verseNumber: Int,
        val totalVerses: Int,
        val timestamp: Long
    )

    companion object {
        fun addRecord(context: Context, surahId: Int, surahName: String, verseNumber: Int, totalVerses: Int) {
            try {
                val prefs = context.getSharedPreferences("quran_history", Context.MODE_PRIVATE)
                val arr = JSONArray(prefs.getString("history_list", "[]") ?: "[]")
                arr.put(JSONObject().apply {
                    put("surahId", surahId); put("surahName", surahName); put("verseNumber", verseNumber)
                    put("totalVerses", totalVerses); put("timestamp", System.currentTimeMillis())
                })
                while (arr.length() > 1001) arr.remove(0)
                prefs.edit().putString("history_list", arr.toString()).apply()
            } catch (_: Exception) {}
        }

        fun getLastRecord(context: Context): HistoryRecord? {
            return try {
                val arr = JSONArray(context.getSharedPreferences("quran_history", Context.MODE_PRIVATE)
                    .getString("history_list", "[]") ?: "[]")
                if (arr.length() == 0) null else {
                    val obj = arr.getJSONObject(arr.length() - 1)
                    HistoryRecord(obj.getInt("surahId"), obj.getString("surahName"), obj.getInt("verseNumber"),
                        obj.getInt("totalVerses"), obj.getLong("timestamp"))
                }
            } catch (_: Exception) { null }
        }
    }
}
