package com.example.liveclockwalls

import android.app.Activity
import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.text.format.DateFormat
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val walls = Walls.all(this)
        val dp = resources.displayMetrics.density
        val pad = (12 * dp).toInt()
        val margin = (4 * dp).toInt()
        val colW = (resources.displayMetrics.widthPixels - 2 * pad - 4 * margin) / 2
        val is24 = DateFormat.is24HourFormat(this)

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(pad, pad, pad, pad) }
        root.addView(TextView(this).apply { text = "Live Clock Walls"; textSize = 24f; setPadding(margin, pad, margin, margin) })
        root.addView(TextView(this).apply { text = "Tap a wallpaper, then choose Home / Lock screen"; setPadding(margin, 0, margin, pad) })

        val grid = GridLayout(this).apply { columnCount = 2 }
        walls.forEachIndexed { i, wall ->
            val bmp = Bitmap.createBitmap(270, 480, Bitmap.Config.ARGB_8888)
            Renderer.render(Canvas(bmp), 270, 480, wall, is24)
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = GridLayout.LayoutParams().apply { width = colW; setMargins(margin, margin, margin, margin) }
            }
            cell.addView(ImageView(this).apply {
                setImageBitmap(bmp)
                scaleType = ImageView.ScaleType.FIT_XY
                layoutParams = LinearLayout.LayoutParams(colW, colW * 16 / 9)
                setOnClickListener { apply(i) }
            })
            cell.addView(TextView(this).apply { text = wall.name; gravity = Gravity.CENTER; setPadding(0, margin, 0, margin) })
            grid.addView(cell)
        }
        root.addView(grid)
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun apply(index: Int) {
        getSharedPreferences("prefs", MODE_PRIVATE).edit().putInt("wall", index).apply()
        val component = ComponentName(this, ClockWallpaperService::class.java)
        try {
            startActivity(Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component))
        } catch (e: ActivityNotFoundException) {
            startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
        }
    }
}
