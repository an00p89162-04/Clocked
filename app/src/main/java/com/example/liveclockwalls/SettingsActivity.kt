package com.example.liveclockwalls

import android.app.Activity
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
        build()
    }

    private fun round(color: Int, r: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(r).toFloat() }

    private fun build() {
        val P = Theme.get(this)
        val cur = Theme.index(this)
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
        root.addView(TextView(this).apply {
            text = "App theme"; textSize = 13f; setTextColor(P.sub); setPadding(dp(8), dp(14), 0, dp(6))
        })
        Theme.all.forEachIndexed { i, t ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = GradientDrawable().apply {
                    setColor(P.chip); cornerRadius = dp(14).toFloat()
                    if (i == cur) setStroke(dp(2), P.sel)
                }
                setOnClickListener { Theme.set(this@SettingsActivity, i); recreate() }
            }
            val dots = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            listOf(t.bg, t.chip, t.sel, t.apply).forEach { col ->
                dots.addView(View(this).apply {
                    background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(col); setStroke(dp(1), 0x55888888) }
                }, LinearLayout.LayoutParams(dp(20), dp(20)).apply { marginEnd = -dp(6) })
            }
            row.addView(dots)
            row.addView(TextView(this).apply {
                text = t.name; textSize = 16f; setTextColor(P.chipText); setPadding(dp(16), 0, 0, 0)
            }, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    if (i == cur) setColor(P.sel) else { setColor(0); setStroke(dp(2), P.sel) }
                }
            }, LinearLayout.LayoutParams(dp(18), dp(18)))
            root.addView(row, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(4), 0, dp(4)) })
        }
        root.addView(TextView(this).apply {
            text = "Applies instantly. Choose AMOLED Black for pure-black backgrounds on OLED screens."
            textSize = 12f; setTextColor(P.sub); setPadding(dp(8), dp(12), dp(8), 0)
        })
        setContentView(ScrollView(this).apply { setBackgroundColor(P.bg); addView(root) })
        Theme.bars(this)
    }
}
