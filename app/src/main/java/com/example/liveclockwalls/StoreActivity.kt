package com.example.liveclockwalls

import android.app.Activity
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

class StoreActivity : Activity() {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private var items: List<Store.Item> = emptyList()
    private var status = "Loading\u2026"
    private var cat = "All"
    private var catX = 0
    private val busy = HashSet<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        Theme.setup(this)
        super.onCreate(savedInstanceState)
        Fonts.init(this)
        build()
        load()
    }

    private fun load() {
        status = "Loading\u2026"; build()
        Store.loadCatalog(this, { items = it; status = if (it.isEmpty()) "The store is empty." else ""; build() },
            { status = "Couldn't reach the store ($it).\nCheck your internet or the store address in Settings."; build() })
    }

    private fun bundled(): Set<String> = try {
        (assets.list("wallpapers") ?: emptyArray()).toSet()
    } catch (e: Exception) { emptySet() }

    private fun build() {
        val P = Theme.get(this)
        val have = bundled()
        val pad = dp(12); val margin = dp(4)
        val colW = (resources.displayMetrics.widthPixels - 2 * pad - 4 * margin) / 2
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(pad, dp(8), pad, dp(24)); setBackgroundColor(P.bg) }

        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(TextView(this).apply {
            text = "\u2039"; textSize = 36f; setTextColor(P.text); setPadding(dp(8), 0, dp(12), dp(4)); setOnClickListener { finish() }
        })
        top.addView(TextView(this).apply { text = "Wallpaper store"; textSize = 20f; setTextColor(P.text); gravity = Gravity.CENTER },
            LinearLayout.LayoutParams(0, -2, 1f))
        val todo = items.filter { it.dir !in have && !Store.installed(this, it.dir) }
        top.addView(TextView(this).apply {
            text = if (todo.isEmpty()) "" else "Get all"; textSize = 14f; setTextColor(P.selText)
            if (todo.isNotEmpty()) {
                setPadding(dp(14), dp(8), dp(14), dp(8))
                background = GradientDrawable().apply { setColor(P.sel); cornerRadius = dp(20).toFloat() }
                setOnClickListener { todo.forEach { startDownload(it) } }
            }
        }, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(4) })
        root.addView(top)

        if (status.isNotEmpty()) {
            root.addView(TextView(this).apply {
                text = status; setTextColor(P.sub); textSize = 15f; setPadding(dp(8), dp(24), dp(8), dp(12))
            })
            if (status.startsWith("Couldn't")) root.addView(TextView(this).apply {
                text = "Try again"; setTextColor(P.selText); textSize = 14f; setPadding(dp(16), dp(8), dp(16), dp(8))
                background = GradientDrawable().apply { setColor(P.sel); cornerRadius = dp(20).toFloat() }
                setOnClickListener { load() }
            }, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(8) })
        } else {
            val cats = listOf("All") + items.map { it.cat }.distinct()
            val sc = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(6), 0, dp(6)) }
            cats.forEach { c ->
                row.addView(TextView(this).apply {
                    text = c; textSize = 14f
                    setTextColor(if (c == cat) P.selText else P.chipText)
                    background = GradientDrawable().apply { setColor(if (c == cat) P.sel else P.chip); cornerRadius = dp(18).toFloat() }
                    setPadding(dp(16), dp(8), dp(16), dp(8))
                    setOnClickListener { cat = c; catX = sc.scrollX; build() }
                }, LinearLayout.LayoutParams(-2, -2).apply { setMargins(margin, 0, margin, 0) })
            }
            sc.addView(row); root.addView(sc)
            sc.post { sc.scrollTo(catX, 0) }

            val grid = GridLayout(this).apply { columnCount = 2 }
            items.filter { cat == "All" || it.cat == cat }.forEach { it0 ->
                val cell = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = GridLayout.LayoutParams().apply { width = colW; setMargins(margin, margin, margin, margin) }
                }
                val iv = ImageView(this).apply {
                    scaleType = ImageView.ScaleType.FIT_XY; setBackgroundColor(P.card); tag = it0.dir
                }
                cell.addView(iv, LinearLayout.LayoutParams(colW, (colW * Screen.ratio(this)).toInt()))
                Store.loadThumb(it0) { b -> if (iv.tag == it0.dir) iv.setImageBitmap(b) }
                cell.addView(TextView(this).apply {
                    text = it0.name; setTextColor(P.text); gravity = Gravity.CENTER; setPadding(0, margin, 0, margin)
                })
                val inApp = it0.dir in have
                val got = Store.installed(this, it0.dir)
                val working = it0.dir in busy
                cell.addView(TextView(this).apply {
                    textSize = 13f; gravity = Gravity.CENTER; setPadding(dp(10), dp(8), dp(10), dp(8))
                    when {
                        inApp -> { text = "In the app"; setTextColor(P.sub) }
                        working -> { text = "Downloading\u2026"; setTextColor(P.sub) }
                        got -> {
                            text = "Installed \u00B7 Remove"; setTextColor(P.chipText)
                            background = GradientDrawable().apply { setColor(P.chip); cornerRadius = dp(16).toFloat() }
                            setOnClickListener { Store.remove(this@StoreActivity, it0.dir); build() }
                        }
                        else -> {
                            text = "Download" + if (it0.kb > 0) " \u00B7 " + sizeText(it0.kb) else ""
                            setTextColor(P.selText)
                            background = GradientDrawable().apply { setColor(P.sel); cornerRadius = dp(16).toFloat() }
                            setOnClickListener { startDownload(it0) }
                        }
                    }
                }, LinearLayout.LayoutParams(-1, -2))
                grid.addView(cell)
            }
            root.addView(grid)
        }
        setContentView(ScrollView(this).apply { setBackgroundColor(P.bg); addView(root) })
        Theme.bars(this)
    }

    private fun sizeText(kb: Int) = if (kb >= 1024) String.format("%.1f MB", kb / 1024f) else "$kb KB"

    private fun startDownload(it: Store.Item) {
        if (!busy.add(it.dir)) return
        build()
        Store.download(this, it, {
            busy.remove(it.dir); Toast.makeText(this, it.name + " added to your gallery", Toast.LENGTH_SHORT).show(); build()
        }, { err ->
            busy.remove(it.dir); Toast.makeText(this, "Couldn't download " + it.name + ": " + err, Toast.LENGTH_LONG).show(); build()
        })
    }
}
