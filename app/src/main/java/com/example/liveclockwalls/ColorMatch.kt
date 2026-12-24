package com.example.liveclockwalls

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color

/** "Match wallpaper": picks a readable text colour and an accent colour taken from the wallpaper itself. */
object ColorMatch {
    private fun lin(v: Int): Double {
        val s = v / 255.0
        return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
    }
    fun lum(c: Int): Double = 0.2126 * lin(Color.red(c)) + 0.7152 * lin(Color.green(c)) + 0.0722 * lin(Color.blue(c))
    fun contrast(a: Int, b: Int): Double {
        val l1 = lum(a); val l2 = lum(b)
        return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
    }

    /** Returns (main colour, accent colour) for the clock area of [wall]. */
    fun suggest(ctx: Context, wall: Wall, cfg: Cfg): Pair<Int, Int> {
        val w = 180
        val h = (w * Screen.ratio(ctx)).toInt()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        wall.bg(Canvas(bmp), w, h)
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        bmp.recycle()

        // average colour of the area behind the clock
        val cxn = 0.5f + cfg.clock.dx
        val x0 = ((cxn - 0.40f).coerceIn(0f, 0.8f) * w).toInt()
        val x1 = ((cxn + 0.40f).coerceIn(0.2f, 1f) * w).toInt().coerceAtLeast(x0 + 1)
        val ty = wall.clockTop + cfg.clock.dy
        val y0 = ((ty - 0.02f).coerceIn(0f, 0.9f) * h).toInt()
        val y1 = ((ty + 0.30f).coerceIn(0.1f, 1f) * h).toInt().coerceAtLeast(y0 + 1)
        var r = 0L; var g = 0L; var b = 0L; var n = 0L
        for (y in y0 until y1) for (x in x0 until x1) {
            val p = px[y * w + x]; r += Color.red(p); g += Color.green(p); b += Color.blue(p); n++
        }
        val avg = if (n > 0) Color.rgb((r / n).toInt(), (g / n).toInt(), (b / n).toInt()) else Color.BLACK

        val white = Color.WHITE
        val dark = Color.rgb(17, 17, 17)
        val main = if (contrast(white, avg) >= contrast(dark, avg)) white else dark

        // dominant vivid hue of the whole wallpaper
        val bins = DoubleArray(24)
        val hsv = FloatArray(3)
        for (p in px) {
            Color.colorToHSV(p, hsv)
            if (hsv[1] > 0.3f && hsv[2] > 0.2f) bins[((hsv[0] / 15f).toInt()).coerceIn(0, 23)] += (hsv[1] * hsv[2]).toDouble()
        }
        var bi = 0
        for (i in 1 until 24) if (bins[i] > bins[bi]) bi = i
        if (bins[bi] < px.size * 0.01) return Pair(main, main)   // nearly grey wallpaper: one colour
        val hue = (bi + 0.5f) * 15f
        val darkBg = lum(avg) < 0.35
        var accent = main
        if (darkBg) {
            val c = Color.HSVToColor(floatArrayOf(hue, 0.7f, 1.0f))
            accent = if (contrast(c, avg) >= 3.0) c else main
        } else {
            var v = 0.55f
            var found = false
            while (v >= 0.2f) {
                val c = Color.HSVToColor(floatArrayOf(hue, 0.85f, v))
                if (contrast(c, avg) >= 4.0) { accent = c; found = true; break }
                v -= 0.05f
            }
            if (!found) accent = main
        }
        return Pair(main, accent)
    }
}
