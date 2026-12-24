package com.example.liveclockwalls

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager

/** Battery saver for the live wallpaper: switches off effects and tilt parallax, and caps the animation speed. */
object Saver {
    const val K_MODE = "saver_mode"   // 0 off, 1 auto (battery <= 20% and not charging), 2 always
    const val K_FPS = "anim_fps"      // 0 = 30 fps, 1 = 20 fps, 2 = 12 fps
    private val MS = longArrayOf(33L, 50L, 83L)

    fun frameMs(c: Context): Long = MS[Prefs.sp(c).getInt(K_FPS, 0).coerceIn(0, 2)]

    fun active(c: Context): Boolean {
        val m = Prefs.sp(c).getInt(K_MODE, 1)
        if (m == 0) return false
        if (m == 2) return true
        val i = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return false
        val lvl = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
        return lvl >= 0 && lvl * 100 / scale <= 20 && !charging
    }
}
