package com.example.liveclockwalls

import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.text.format.DateFormat
import android.view.SurfaceHolder

class ClockWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = ClockEngine()

    inner class ClockEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
        private val walls by lazy { Walls.all(applicationContext) }
        private var visible = false
        private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> drawFrame() }

        private val tick = object : Runnable {
            override fun run() {
                drawFrame()
                if (visible) handler.postDelayed(this, 60_000L - System.currentTimeMillis() % 60_000L + 50L)
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            prefs.registerOnSharedPreferenceChangeListener(listener)
        }

        override fun onVisibilityChanged(v: Boolean) {
            visible = v
            handler.removeCallbacks(tick)
            if (v) tick.run()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            drawFrame()
        }

        override fun onDestroy() {
            handler.removeCallbacks(tick)
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
            super.onDestroy()
        }

        private fun drawFrame() {
            val holder = surfaceHolder
            val canvas = try { holder.lockCanvas() } catch (e: Exception) { null } ?: return
            try {
                val idx = prefs.getInt("wall", 0).coerceIn(0, walls.size - 1)
                Renderer.render(canvas, canvas.width, canvas.height, walls[idx],
                    DateFormat.is24HourFormat(applicationContext))
            } finally {
                holder.unlockCanvasAndPost(canvas)
            }
        }
    }
}
