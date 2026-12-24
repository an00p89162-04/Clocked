package com.example.liveclockwalls

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews

/** Home screen clock widget. Colours follow the wallpaper that is currently applied; the system keeps the time ticking. */
class ClockWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val rv = views(context)
        ids.forEach { manager.updateAppWidget(it, rv) }
    }

    companion object {
        const val K_BG = "widget_bg"       // 0 none, 1 dark glass, 2 light glass
        const val K_DATE = "widget_date"

        fun views(c: Context): RemoteViews {
            val sp = Prefs.sp(c)
            Fonts.init(c)
            val wall = Walls.find(c, sp.getString("active_home", null) ?: sp.getString("active", null))
            val cfg = Prefs.loadCfg(c, wall)
            val rv = RemoteViews(c.packageName, R.layout.widget_clock)
            rv.setTextColor(R.id.w_h, cfg.clock.c1)
            rv.setTextColor(R.id.w_m, cfg.clock.c2)
            rv.setTextColor(R.id.w_d, cfg.date.c1)
            rv.setViewVisibility(R.id.w_d, if (sp.getBoolean(K_DATE, true)) View.VISIBLE else View.GONE)
            when (sp.getInt(K_BG, 1)) {
                1 -> { rv.setViewVisibility(R.id.w_bg, View.VISIBLE); rv.setImageViewResource(R.id.w_bg, R.drawable.widget_bg_dark) }
                2 -> { rv.setViewVisibility(R.id.w_bg, View.VISIBLE); rv.setImageViewResource(R.id.w_bg, R.drawable.widget_bg_light) }
                else -> rv.setViewVisibility(R.id.w_bg, View.GONE)
            }
            val pi = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            rv.setOnClickPendingIntent(R.id.w_root, pi)
            return rv
        }

        /** Redraws every placed widget (no-op when none is on the home screen). */
        fun refresh(c: Context) {
            try {
                val app = c.applicationContext
                val m = AppWidgetManager.getInstance(app)
                val ids = m.getAppWidgetIds(ComponentName(app, ClockWidget::class.java))
                if (ids.isEmpty()) return
                val rv = views(app)
                ids.forEach { m.updateAppWidget(it, rv) }
            } catch (e: Throwable) { }
        }
    }
}
