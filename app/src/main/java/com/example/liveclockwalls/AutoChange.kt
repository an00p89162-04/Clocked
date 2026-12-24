package com.example.liveclockwalls

import android.app.Activity
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

/** Rotates the lock / home wallpaper by itself. The live wallpaper service calls [maybeAdvance] when the screen comes on. */
object AutoChange {
    const val K_ON = "auto_on"
    const val K_MIN = "auto_min"          // 0 = every unlock, else minutes
    const val K_SRC = "auto_src"          // "all" | "favs" | "cat:<name>"
    const val K_TARGET = "auto_target"    // 0 lock, 1 home, 2 both
    const val K_SHUF = "auto_shuffle"
    const val K_LAST = "auto_last"

    val INTERVAL_NAMES = listOf("Every unlock", "1 hour", "3 hours", "6 hours", "Daily")
    val INTERVAL_MIN = listOf(0, 60, 180, 360, 1440)
    val TARGETS = listOf("Lock screen", "Home screen", "Both")

    private fun pool(ctx: Context): List<Wall> {
        val src = Prefs.sp(ctx).getString(K_SRC, "all") ?: "all"
        val all = Walls.all(ctx)
        return when {
            src == "favs" -> all.filter { Prefs.isFav(ctx, it.id) }
            src.startsWith("cat:") -> all.filter { it.cat == src.substring(4) }
            else -> all
        }
    }

    /** Switches to the next wallpaper when it is due. Returns true when something changed. */
    fun maybeAdvance(ctx: Context, onUnlock: Boolean): Boolean {
        val sp = Prefs.sp(ctx)
        if (!sp.getBoolean(K_ON, false)) return false
        val min = sp.getInt(K_MIN, 0)
        val now = System.currentTimeMillis()
        if (min == 0) { if (!onUnlock) return false }
        else if (now - sp.getLong(K_LAST, 0L) < min * 60_000L) return false
        return advance(ctx) != null
    }

    /** Picks and applies the next wallpaper; returns it (or null when the chosen group has nothing else to show). */
    fun advance(ctx: Context, shuffleOverride: Boolean? = null, targetOverride: Int? = null): Wall? {
        val sp = Prefs.sp(ctx)
        val target = targetOverride ?: sp.getInt(K_TARGET, 2)
        val pool = pool(ctx)
        val curKey = if (target == 0) "active_lock" else "active_home"
        val cur = sp.getString(curKey, null) ?: sp.getString("active", null)
        val others = pool.filter { it.id != cur }
        if (others.isEmpty()) return null
        val next = if (shuffleOverride ?: sp.getBoolean(K_SHUF, true)) others.random() else {
            val i = pool.indexOfFirst { it.id == cur }
            pool[(i + 1).mod(pool.size)]
        }
        val prevH = sp.getString("active_home", null) ?: sp.getString("active", null)
        val prevL = sp.getString("active_lock", null) ?: sp.getString("active", null)
        val ed = sp.edit()
        if (sp.getString("active_home", null) == null && prevH != null) ed.putString("active_home", prevH)
        if (sp.getString("active_lock", null) == null && prevL != null) ed.putString("active_lock", prevL)
        if (target == 0 || target == 2) ed.putString("active_lock", next.id)
        if (target == 1 || target == 2) ed.putString("active_home", next.id)
        ed.putString("active", next.id).putLong(K_LAST, System.currentTimeMillis()).apply()
        ClockWidget.refresh(ctx)
        return next
    }
}

class AutoChangeActivity : Activity() {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private val P by lazy { Theme.get(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        Theme.setup(this)
        super.onCreate(savedInstanceState)
        Fonts.init(this)
    }

    override fun onResume() { super.onResume(); build() }

    private fun bg(color: Int, r: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(r).toFloat() }

    private fun label(t: String) = TextView(this).apply {
        text = t; textSize = 13f; setTextColor(P.sub); setPadding(dp(4), dp(14), 0, dp(4))
    }

    private fun chipGrid(labels: List<String>, selected: Int, cols: Int, onPick: (Int) -> Unit): View {
        val grid = GridLayout(this).apply { columnCount = cols }
        val btns = ArrayList<TextView>()
        var sel = selected
        fun style() = btns.forEachIndexed { i, b ->
            b.background = bg(if (i == sel) P.sel else P.chip, 14)
            b.setTextColor(if (i == sel) P.selText else P.chipText)
        }
        labels.forEachIndexed { i, s ->
            val b = TextView(this).apply {
                text = s; gravity = Gravity.CENTER; textSize = 14f
                setPadding(dp(6), dp(12), dp(6), dp(12))
                layoutParams = GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED, 1f), GridLayout.spec(GridLayout.UNDEFINED, 1f)).apply {
                    width = 0; setMargins(dp(4), dp(4), dp(4), dp(4))
                }
                setOnClickListener { sel = i; style(); onPick(i) }
            }
            btns.add(b); grid.addView(b)
        }
        style()
        return grid
    }

    private fun build() {
        val sp = Prefs.sp(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(8), dp(12), dp(24)); setBackgroundColor(P.bg)
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(TextView(this).apply {
            text = "\u2039"; textSize = 36f; setTextColor(P.text); setPadding(dp(8), 0, dp(12), dp(4))
            setOnClickListener { finish() }
        })
        top.addView(TextView(this).apply {
            text = "Auto-change wallpaper"; textSize = 20f; setTextColor(P.text); gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(View(this), LinearLayout.LayoutParams(dp(44), dp(1)))
        root.addView(top)

        // on / off
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(12), dp(12), dp(12)); background = bg(P.card, 16)
        }
        row.addView(TextView(this).apply { text = "Auto-change"; textSize = 16f; setTextColor(P.text) }, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(Switch(this).apply {
            isChecked = sp.getBoolean(AutoChange.K_ON, false)
            setOnCheckedChangeListener { _, b ->
                sp.edit().putBoolean(AutoChange.K_ON, b).putLong(AutoChange.K_LAST, System.currentTimeMillis()).apply()
            }
        })
        root.addView(row, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(12), 0, dp(4)) })

        root.addView(label("Change wallpaper"))
        root.addView(chipGrid(AutoChange.INTERVAL_NAMES, AutoChange.INTERVAL_MIN.indexOf(sp.getInt(AutoChange.K_MIN, 0)).coerceAtLeast(0), 3) {
            sp.edit().putInt(AutoChange.K_MIN, AutoChange.INTERVAL_MIN[it]).apply()
        })

        root.addView(label("Pick from"))
        val cats = Walls.all(this).map { it.cat }.distinct()
        val srcLabels = listOf("All", "Favourites") + cats
        val srcKeys = listOf("all", "favs") + cats.map { "cat:$it" }
        val curSrc = sp.getString(AutoChange.K_SRC, "all") ?: "all"
        root.addView(chipGrid(srcLabels, srcKeys.indexOf(curSrc).coerceAtLeast(0), 3) {
            sp.edit().putString(AutoChange.K_SRC, srcKeys[it]).apply()
        })

        root.addView(label("Apply to"))
        root.addView(chipGrid(AutoChange.TARGETS, sp.getInt(AutoChange.K_TARGET, 2).coerceIn(0, 2), 3) {
            sp.edit().putInt(AutoChange.K_TARGET, it).apply()
        })

        root.addView(label("Order"))
        root.addView(chipGrid(listOf("Shuffle", "In order"), if (sp.getBoolean(AutoChange.K_SHUF, true)) 0 else 1, 2) {
            sp.edit().putBoolean(AutoChange.K_SHUF, it == 0).apply()
        })

        root.addView(TextView(this).apply {
            text = "Change now"; gravity = Gravity.CENTER; textSize = 16f; setTextColor(P.selText)
            background = bg(P.sel, 16); setPadding(0, dp(14), 0, dp(14))
            setOnClickListener {
                val w = AutoChange.advance(this@AutoChangeActivity)
                Toast.makeText(this@AutoChangeActivity,
                    if (w != null) "Changed to " + w.name else "Nothing else in this group to switch to", Toast.LENGTH_SHORT).show()
            }
        }, LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(4), dp(18), dp(4), dp(8)) })

        root.addView(TextView(this).apply {
            text = "Wallpapers change when you wake or unlock the phone and the chosen time has passed. Clocked must already be set as your live wallpaper (set any wallpaper once from the gallery)."
            textSize = 12f; setTextColor(P.sub); setPadding(dp(4), dp(4), dp(4), 0)
        })
        setContentView(ScrollView(this).apply { setBackgroundColor(P.bg); addView(root) })
        Theme.bars(this)
    }
}
