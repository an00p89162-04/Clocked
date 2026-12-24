package com.example.liveclockwalls

import android.app.Activity
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

class SettingsActivity : Activity() {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        Theme.setup(this)
        super.onCreate(savedInstanceState)
    }

    override fun onResume() { super.onResume(); build() }

    private fun build() {
        val P = Theme.get(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(8), dp(12), dp(24)); setBackgroundColor(P.bg)
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(TextView(this).apply {
            text = "\u2039"; textSize = 36f; setTextColor(P.text); setPadding(dp(8), 0, dp(12), dp(4))
            setOnClickListener { finish() }
        })
        top.addView(TextView(this).apply {
            text = "Settings"; textSize = 20f; setTextColor(P.text); gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(View(this), LinearLayout.LayoutParams(dp(44), dp(1)))
        root.addView(top)
        root.addView(View(this), LinearLayout.LayoutParams(-1, dp(12)))

        fun row(title: String, sub: String, target: Class<*>, icon: android.graphics.Bitmap? = null) {
            val r = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), dp(16), dp(16), dp(16))
                background = GradientDrawable().apply { setColor(P.chip); cornerRadius = dp(16).toFloat() }
                setOnClickListener { startActivity(Intent(this@SettingsActivity, target)) }
            }
            if (icon != null) r.addView(ImageView(this).apply { setImageBitmap(icon) }, LinearLayout.LayoutParams(dp(40), dp(40)).apply { marginEnd = dp(14) })
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.addView(TextView(this).apply { text = title; textSize = 17f; setTextColor(P.chipText) })
            col.addView(TextView(this).apply { text = sub; textSize = 13f; setTextColor(P.sub) })
            r.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
            r.addView(TextView(this).apply { text = "\u203A"; textSize = 26f; setTextColor(P.sub) })
            root.addView(r, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(5), 0, dp(5)) })
        }
        fun page(title: String, sub: String, pg: String) {
            val r = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), dp(16), dp(16), dp(16))
                background = GradientDrawable().apply { setColor(P.chip); cornerRadius = dp(16).toFloat() }
                setOnClickListener { startActivity(Intent(this@SettingsActivity, ExtrasActivity::class.java).putExtra("page", pg)) }
            }
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.addView(TextView(this).apply { text = title; textSize = 17f; setTextColor(P.chipText) })
            col.addView(TextView(this).apply { text = sub; textSize = 13f; setTextColor(P.sub) })
            r.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
            r.addView(TextView(this).apply { text = "\u203A"; textSize = 26f; setTextColor(P.sub) })
            root.addView(r, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(5), 0, dp(5)) })
        }
        row("App theme", Theme.get(this).name, ThemeActivity::class.java)
        val sp0 = Prefs.sp(this)
        row("Auto-change wallpaper", if (sp0.getBoolean(AutoChange.K_ON, false)) "On \u00B7 " + AutoChange.INTERVAL_NAMES[AutoChange.INTERVAL_MIN.indexOf(sp0.getInt(AutoChange.K_MIN, 0)).coerceAtLeast(0)] else "Off", AutoChangeActivity::class.java)
        val sp1 = Prefs.sp(this)
        page("Battery & performance", listOf("Saver off", "Saver auto", "Saver always")[sp1.getInt(Saver.K_MODE, 1).coerceIn(0, 2)], "power")
        page("Always-on clock", "Dim clock screen saver", "aod")
        page("Gestures", if (sp1.getInt("tap_action", 0) == 0) "Double-tap off" else "Double-tap changes wallpaper", "gesture")
        page("Home screen widget", "Clock widget settings", "widget")
        page("Backup & restore", "Save or restore settings and photos", "backup")
        val u = Cloud.user(this)
        row("Login", if (u != null) (u.email ?: "Signed in") else "Not signed in", LoginActivity::class.java,
            if (u != null) Avatar.cached(this) else null)

        setContentView(ScrollView(this).apply { setBackgroundColor(P.bg); addView(root) })
        Theme.bars(this)
    }
}
