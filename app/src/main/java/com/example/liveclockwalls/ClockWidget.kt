package com.example.liveclockwalls

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Path
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import java.util.concurrent.Executors

/**
 * Home screen clock widget. The system keeps the time ticking (TextClock); the layout, text sizes and
 * the optional wallpaper miniature are rebuilt whenever the widget is resized or the wallpaper changes.
 */
class ClockWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = refresh(context, 0L)

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle?) =
        refresh(context, 0L)

    companion object {
        const val K_BG = "widget_bg"         // 0 clear, 1 dark glass, 2 light glass, 3 wallpaper miniature
        const val K_DATE = "widget_date"
        const val K_STYLE = "widget_style"   // 0 auto (by shape), 1 stacked, 2 side by side

        private val ex = Executors.newSingleThreadExecutor()
        private val main = Handler(Looper.getMainLooper())
        private var pending: Runnable? = null

        /** Redraws every placed widget soon (batched, off the UI thread). No-op when none is on the home screen. */
        fun refresh(c: Context, delay: Long = 400L) {
            val app = c.applicationContext
            pending?.let { main.removeCallbacks(it) }
            val r = Runnable { ex.execute { try { refreshNow(app) } catch (e: Throwable) { Crash.log(app, e) } } }
            pending = r
            main.postDelayed(r, delay)
        }

        private fun refreshNow(app: Context) {
            val m = AppWidgetManager.getInstance(app)
            val ids = m.getAppWidgetIds(ComponentName(app, ClockWidget::class.java))
            if (ids.isEmpty()) return
            for (id in ids) {
                val o = m.getAppWidgetOptions(id)
                val w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0).let { if (it <= 0) 110 else it }
                val h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0).let { if (it <= 0) 110 else it }
                m.updateAppWidget(id, views(app, w, h))
            }
        }

        private fun wallBitmap(c: Context, fn: ((Canvas, Int, Int) -> Unit)?, w: Int, h: Int, fullH: Int, y0: Int, r: Float): Bitmap? {
            if (fn == null) return null
            val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val cv = Canvas(b)
            cv.clipPath(Path().apply { addRoundRect(0f, 0f, w.toFloat(), h.toFloat(), r, r, Path.Direction.CW) })
            cv.translate(0f, -y0.toFloat())
            fn(cv, w, fullH)
            return b
        }

        /** Where the cut-out subject starts, as a fraction of the wallpaper height (null when there is none). */
        private fun subjectTop(wall: Wall, ratio: Float): Float? {
            val fn = wall.subject ?: return null
            val sw = 64; val sh = (sw * ratio).toInt().coerceIn(64, 256)
            val b = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888)
            fn(Canvas(b), sw, sh)
            val px = IntArray(sw * sh); b.getPixels(px, 0, sw, 0, 0, sw, sh)
            for (y in 0 until sh) for (x in 0 until sw) if ((px[y * sw + x] ushr 24) > 128) return y / sh.toFloat()
            return null
        }

        /** wdp / hdp = the widget's current size in dp. */
        fun views(c: Context, wdp: Int, hdp: Int): RemoteViews {
            val sp = Prefs.sp(c)
            Fonts.init(c)
            val wall = Walls.find(c, sp.getString("active_home", null) ?: sp.getString("active", null))
            val cfg = Prefs.loadCfg(c, wall)
            val style = sp.getInt(K_STYLE, 0)
            val row = when (style) { 1 -> false; 2 -> true; else -> wdp > hdp * 1.7f }
            val rv = RemoteViews(c.packageName, if (row) R.layout.widget_row else R.layout.widget_stacked)
            val bgMode = sp.getInt(K_BG, 1)

            // text scales with the widget so it always fits
            val big = if (row) minOf(hdp * 0.5f, wdp * 0.30f) else minOf(hdp * 0.34f, wdp * 0.5f)
            val size = if (bgMode == 3) big * 0.85f else big
            val dsize = (hdp * 0.1f).coerceIn(10f, 18f)
            val ids = if (row) intArrayOf(R.id.w_h, R.id.w_c, R.id.w_m) else intArrayOf(R.id.w_h, R.id.w_m)
            ids.forEach { rv.setTextViewTextSize(it, TypedValue.COMPLEX_UNIT_DIP, size) }
            rv.setTextViewTextSize(R.id.w_d, TypedValue.COMPLEX_UNIT_DIP, dsize)
            rv.setTextColor(R.id.w_h, cfg.clock.c1)
            rv.setTextColor(R.id.w_m, cfg.clock.c2)
            if (row) rv.setTextColor(R.id.w_c, cfg.clock.c1)
            rv.setTextColor(R.id.w_d, cfg.date.c1)
            val showDate = sp.getBoolean(K_DATE, true) && hdp >= (if (row) 70 else 90)
            rv.setViewVisibility(R.id.w_d, if (showDate) View.VISIBLE else View.GONE)

            rv.setViewVisibility(R.id.w_wall, View.GONE)
            rv.setViewVisibility(R.id.w_subj, View.GONE)
            rv.setViewVisibility(R.id.w_bg, View.VISIBLE)
            when (bgMode) {
                1 -> rv.setImageViewResource(R.id.w_bg, R.drawable.widget_bg_dark)
                2 -> rv.setImageViewResource(R.id.w_bg, R.drawable.widget_bg_light)
                3 -> {
                    rv.setViewVisibility(R.id.w_bg, View.GONE)
                    try {
                        val d = c.resources.displayMetrics.density
                        val cap = minOf(1f, 700f / maxOf(wdp * d, hdp * d))
                        val w = (wdp * d * cap).toInt().coerceAtLeast(40)
                        val h = (hdp * d * cap).toInt().coerceAtLeast(40)
                        val fullH = (w * Screen.ratio(c)).toInt()
                        // Show the top of the cut-out subject in the lower part of the widget, with the clock above it
                        val subTop = subjectTop(wall, Screen.ratio(c))
                        val y0 = (if (subTop != null) subTop * fullH - 0.62f * h else (wall.clockTop - 0.02f) * fullH)
                            .toInt().coerceIn(0, maxOf(0, fullH - h))
                        val r = 26f * d * cap
                        wallBitmap(c, wall.bg, w, h, fullH, y0, r)?.let { rv.setImageViewBitmap(R.id.w_wall, it); rv.setViewVisibility(R.id.w_wall, View.VISIBLE) }
                        wallBitmap(c, wall.subject, w, h, fullH, y0, r)?.let { rv.setImageViewBitmap(R.id.w_subj, it); rv.setViewVisibility(R.id.w_subj, View.VISIBLE) }
                        rv.setInt(R.id.w_box, "setGravity", Gravity.TOP or Gravity.CENTER_HORIZONTAL)
                        rv.setViewPadding(R.id.w_box, 0, (hdp * 0.04f * d).toInt(), 0, 0)
                    } catch (e: Throwable) {
                        Crash.log(c, e); rv.setViewVisibility(R.id.w_bg, View.VISIBLE); rv.setImageViewResource(R.id.w_bg, R.drawable.widget_bg_dark)
                    }
                }
                else -> rv.setViewVisibility(R.id.w_bg, View.GONE)
            }
            val pi = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            rv.setOnClickPendingIntent(R.id.w_root, pi)
            return rv
        }
    }
}
