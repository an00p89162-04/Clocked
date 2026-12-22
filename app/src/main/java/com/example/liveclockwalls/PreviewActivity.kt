package com.example.liveclockwalls

import android.app.Activity
import android.app.AlertDialog
import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast

/** Full-screen preview of the wallpaper with a single "Set wallpaper" button that asks Lock / Home / Both. */
class PreviewActivity : Activity() {
    private lateinit var wall: Wall
    private lateinit var preview: PreviewView
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Fonts.init(this)
        wall = Walls.find(this, intent.getStringExtra("id"))
        val cfg = Prefs.loadCfg(this, wall)

        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.BLACK
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN

        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        preview = PreviewView(this).apply { this.wall = this@PreviewActivity.wall; this.cfg = cfg; corner = 0f }
        root.addView(preview, FrameLayout.LayoutParams(-1, -1))

        root.addView(TextView(this).apply {
            text = "\u2190"; textSize = 28f; setTextColor(Color.WHITE)
            setPadding(dp(18), dp(40), dp(18), dp(10))
            setOnClickListener { finish() }
        }, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START))

        root.addView(TextView(this).apply {
            text = "Set wallpaper"; textSize = 19f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            setPadding(dp(34), dp(14), dp(34), dp(14))
            background = GradientDrawable().apply {
                setColor(0x66000000); cornerRadius = dp(28).toFloat(); setStroke(dp(1), 0xFFFFFFFF.toInt())
            }
            setOnClickListener { askTarget() }
        }, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(56) })

        setContentView(root)
    }

    override fun onResume() { super.onResume(); preview.startSensors() }
    override fun onPause() { super.onPause(); preview.stopSensors() }

    private fun askTarget() {
        val items = arrayOf("Set as Lock Screen only", "Set as Home Screen only", "Set as Home Screen & Lock Screen")
        AlertDialog.Builder(this)
            .setTitle("Set wallpaper")
            .setItems(items) { _, which -> doApply(which) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun doApply(which: Int) {   // 0 lock, 1 home, 2 both
        val sp = Prefs.sp(this)
        val prevH = sp.getString("active_home", null) ?: sp.getString("active", null)
        val prevL = sp.getString("active_lock", null) ?: sp.getString("active", null)
        val ed = sp.edit()
        // the screen that is not being changed keeps what it showed before
        if (sp.getString("active_home", null) == null && prevH != null) ed.putString("active_home", prevH)
        if (sp.getString("active_lock", null) == null && prevL != null) ed.putString("active_lock", prevL)
        if (which == 0 || which == 2) ed.putString("active_lock", wall.id)
        if (which == 1 || which == 2) ed.putString("active_home", wall.id)
        ed.putString("active", wall.id).apply()
        Cloud.schedule(this)
        val info = try { WallpaperManager.getInstance(this).wallpaperInfo } catch (e: Throwable) { null }
        if (info?.packageName == packageName) {
            Toast.makeText(this, "Wallpaper set", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        // Clocked is not the live wallpaper yet: Android has to switch to it once.
        Toast.makeText(this, "Android will ask once. Choose Home screen and lock screen", Toast.LENGTH_LONG).show()
        val component = ComponentName(this, ClockWallpaperService::class.java)
        try {
            startActivity(Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component))
        } catch (ex: ActivityNotFoundException) {
            startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
        }
        finish()
    }
}
