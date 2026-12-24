package com.example.liveclockwalls

import android.content.SharedPreferences
import android.app.WallpaperManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.text.format.DateFormat
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.SurfaceHolder

open class ClockWallpaperService : WallpaperService() {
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
                if (key != "cfg_" + (wall?.id ?: "")) ClockWidget.refresh(applicationContext)
            }
        }

        // ---- double-tap action (Settings > Gestures) ----
        private var lastTap = 0L
        private var lastAct = 0L
        private val gestures = GestureDetector(applicationContext, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean { doubleTap(); return true }
        })

        private fun doubleTap() {
            if (isPreview) return
            val a = prefs.getInt("tap_action", 0)
            val now = System.currentTimeMillis()
            if (a == 0 || now - lastAct < 800L) return
            lastAct = now
            AutoChange.advance(applicationContext, shuffleOverride = (a == 2), targetOverride = 1)
        }

        override fun onTouchEvent(event: MotionEvent) {
            gestures.onTouchEvent(event)
            super.onTouchEvent(event)
        }

        override fun onCommand(action: String?, x: Int, y: Int, z: Int, extras: Bundle?, resultRequested: Boolean): Bundle? {
            if (action == WallpaperManager.COMMAND_TAP) {      // launchers pass home-screen taps this way
                val now = System.currentTimeMillis()
                if (now - lastTap <= 350L) { lastTap = 0L; doubleTap() } else lastTap = now
            }
            return super.onCommand(action, x, y, z, extras, resultRequested)
        }

        private var lockPending = false   // screen went off -> next screen-on is the lock screen
        private fun isLockedNow(): Boolean =
            try { (getSystemService(KEYGUARD_SERVICE) as android.app.KeyguardManager).isKeyguardLocked } catch (e: Throwable) { false }

        private val recheck = Runnable {
            lockPending = false                 // trust the real keyguard state again
            reload(); drawFrame(); schedule()
        }

        private val screenReceiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(c: android.content.Context?, i: android.content.Intent?) {
                when (i?.action) {
                    android.content.Intent.ACTION_SCREEN_OFF -> { lockPending = true; handler.removeCallbacks(recheck) }
                    android.content.Intent.ACTION_USER_PRESENT -> {
                        lockPending = false; handler.removeCallbacks(recheck)
                        if (!isPreview) AutoChange.maybeAdvance(applicationContext, true)
                        reload(); drawFrame(); schedule()
                    }
                }
            }
        }

        private val tick = Runnable { drawFrame(); schedule() }

        private fun reload() {
            // One shared engine serves both screens, so pick by whether the keyguard (lock screen) is showing.
            val locked = lockPending || isLockedNow()
            val key = if (isPreview) "active" else if (locked) "active_lock" else "active_home"
            val w = Walls.find(applicationContext, prefs.getString(key, null) ?: prefs.getString("active", null))
            wall = w
            cfg = Prefs.loadCfg(applicationContext, w)
            if (Saver.active(applicationContext)) cfg?.let { it.fx = 0; it.parTextOn = false; it.parWallOn = false }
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
                animated -> Saver.frameMs(applicationContext)
                c.hasSeconds() -> 1000L - now % 1000L + 5L
                else -> 60_000L - now % 60_000L + 50L
            }
            handler.postDelayed(tick, d)
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            Fonts.init(applicationContext)
            reload()
            prefs.registerOnSharedPreferenceChangeListener(listener)
            val f = android.content.IntentFilter().apply {
                addAction(android.content.Intent.ACTION_SCREEN_OFF); addAction(android.content.Intent.ACTION_USER_PRESENT)
            }
            try { registerReceiver(screenReceiver, f) } catch (e: Throwable) { }
        }

        override fun onVisibilityChanged(v: Boolean) {
            visible = v
            if (v) {
                if (!isPreview) AutoChange.maybeAdvance(applicationContext, false)
                reload()
                if (lockPending) { handler.removeCallbacks(recheck); handler.postDelayed(recheck, 1200L) }
            }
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
            handler.removeCallbacks(recheck)
            try { unregisterReceiver(screenReceiver) } catch (e: Throwable) { }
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
            } catch (e: Throwable) {
                Crash.log(applicationContext, e)
            } finally {
                holder.unlockCanvasAndPost(canvas)
            }
        }
    }
}

