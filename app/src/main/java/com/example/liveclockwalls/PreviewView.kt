package com.example.liveclockwalls

import android.content.Context
import android.graphics.Canvas
import android.graphics.Path
import android.text.format.DateFormat
import android.view.View

/** Phone-shaped live preview used in the editor. */
class PreviewView(ctx: Context) : View(ctx) {
    var wall: Wall? = null
    var cfg: Cfg? = null
    var corner = 34f
    private val scene = Scene()
    private val tilt = Tilt(ctx)
    private val clip = Path()
    private val is24 = DateFormat.is24HourFormat(ctx)

    fun startSensors() = tilt.start()
    fun stopSensors() = tilt.stop()

    override fun onDraw(c: Canvas) {
        val wl = wall ?: return
        val cf = cfg ?: return
        val r = corner * resources.displayMetrics.density
        clip.reset()
        clip.addRoundRect(0f, 0f, width.toFloat(), height.toFloat(), r, r, Path.Direction.CW)
        c.save()
        c.clipPath(clip)
        scene.draw(c, width, height, wl, cf, is24, tilt.x, tilt.y)
        c.restore()
        if (cf.fx != 0 || cf.parTextOn || cf.parWallOn) postInvalidateOnAnimation()
        else postInvalidateDelayed(1000)
    }
}
