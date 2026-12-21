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
        private val prefs = Prefs.sp(applicationContext)
        private val scene = Scene()
        private val tilt = Tilt(applicationContext)
        private var wall: Wall? = null
        private var cfg: Cfg? = null
        private var visible = false

        private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "active" || key == "active_home" || key == "active_lock" || key == "cfg_" + (wall?.id ?: "")) {
                reload()
                drawFrame()
                schedule()
            }
        }

        private val tick = Runnable { drawFrame(); schedule() }

        private fun reload() {
            val flags = if (android.os.Build.VERSION.SDK_INT >= 34 && !isPreview)
                try { wallpaperFlags } catch (e: Throwable) { 0 } else 0
            val key = when {
                flags and android.app.WallpaperManager.FLAG_LOCK != 0 && flags and android.app.WallpaperManager.FLAG_SYSTEM == 0 -> "active_lock"
                flags and android.app.WallpaperManager.FLAG_SYSTEM != 0 && flags and android.app.WallpaperManager.FLAG_LOCK == 0 -> "active_home"
                else -> "active"
            }
            val w = Walls.find(applicationContext, prefs.getString(key, null) ?: prefs.getString("active", null))
            wall = w
            cfg = Prefs.loadCfg(applicationContext, w)
            updateSensor()
        }

        private fun updateSensor() {
            val c = cfg
            if (visible && c != null && (c.parTextOn || c.parWallOn)) tilt.start() else tilt.stop()
        }

        private fun schedule() {
            handler.removeCallbacks(tick)
            if (!visible) return
            val c = cfg ?: return
            val now = System.currentTimeMillis()
            val animated = c.fx != 0 || c.parTextOn || c.parWallOn
            val d = when {
                animated -> 33L
                c.hasSeconds() -> 1000L - now % 1000L + 5L
                else -> 60_000L - now % 60_000L + 50L
            }
            handler.postDelayed(tick, d)
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            Fonts.init(applicationContext)
            reload()
            prefs.registerOnSharedPreferenceChangeListener(listener)
        }

        override fun onVisibilityChanged(v: Boolean) {
            visible = v
            updateSensor()
            handler.removeCallbacks(tick)
            if (v) { drawFrame(); schedule() }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            drawFrame()
        }

        override fun onDestroy() {
            handler.removeCallbacks(tick)
            tilt.stop()
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
            super.onDestroy()
        }

        private fun drawFrame() {
            val w = wall ?: return
            val c = cfg ?: return
            val holder = surfaceHolder
            val canvas = try { holder.lockCanvas() } catch (e: Exception) { null } ?: return
            try {
                scene.draw(canvas, canvas.width, canvas.height, w, c,
                    DateFormat.is24HourFormat(applicationContext), tilt.x, tilt.y)
            } finally {
                holder.unlockCanvasAndPost(canvas)
            }
        }
    }
}
