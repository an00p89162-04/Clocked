package com.example.liveclockwalls

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.service.dreams.DreamService
import android.text.format.DateFormat
import android.view.View
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Always-on style clock: a dim, minimal clock on black that moves a little every minute (screen saver / dock). */
class ClockDream : DreamService() {
    companion object { const val K_ON = "aod_on" }
    private var view: AodView? = null

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!Prefs.sp(this).getBoolean(K_ON, true)) { finish(); return }
        setInteractive(false)
        setFullscreen(true)
        setScreenBright(false)
        Fonts.init(this)
        view = AodView(this).also { setContentView(it) }
    }

    override fun onDreamingStarted() { super.onDreamingStarted(); view?.start() }
    override fun onDreamingStopped() { view?.stop(); super.onDreamingStopped() }
}

class AodView(c: Context) : View(c) {
    companion object {
        const val K_DIM = "aod_dim"       // 0 very dim, 1 dim, 2 medium
        const val K_SIZE = "aod_size"     // 0 medium, 1 large
        const val K_DATE = "aod_date"
        const val K_INFO = "aod_info"
        val DIM = floatArrayOf(0.35f, 0.55f, 0.8f)
        val SIZE = floatArrayOf(0.15f, 0.21f)
    }

    private val sp = Prefs.sp(c)
    private val handler = Handler(Looper.getMainLooper())
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val cfg = Prefs.loadCfg(c, Walls.find(c, sp.getString("active_home", null) ?: sp.getString("active", null)))
    private var step = 0
    private var sx = 0f
    private var sy = 0f

    private val tick = object : Runnable {
        override fun run() {
            step++
            val r = 16f * resources.displayMetrics.density          // slow drift protects OLED panels from burn-in
            sx = Math.sin(step * 1.7).toFloat() * r
            sy = Math.cos(step * 2.3).toFloat() * r
            invalidate()
            val now = System.currentTimeMillis()
            handler.postDelayed(this, 60_000L - now % 60_000L + 50L)
        }
    }

    fun start() { handler.removeCallbacks(tick); handler.post(tick) }
    fun stop() { handler.removeCallbacks(tick) }

    private fun dimmed(color: Int, a: Float) =
        Color.argb((255 * a).toInt(), Color.red(color), Color.green(color), Color.blue(color))

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(Color.BLACK)
        val dim = DIM[sp.getInt(K_DIM, 1).coerceIn(0, 2)]
        val size = height * SIZE[sp.getInt(K_SIZE, 0).coerceIn(0, 1)]
        val is24 = DateFormat.is24HourFormat(context)
        val cal = Calendar.getInstance()
        var h = if (is24) cal.get(Calendar.HOUR_OF_DAY) else cal.get(Calendar.HOUR)
        if (!is24 && h == 0) h = 12
        val m = cal.get(Calendar.MINUTE)
        val cx = width / 2f + sx
        var y = height * 0.40f + sy

        paint.typeface = Fonts.get(cfg.clock.font)
        paint.textSize = size
        paint.letterSpacing = 0f
        paint.color = dimmed(cfg.clock.c1, dim)
        canvas.drawText(String.format("%02d", h), cx, y, paint)
        y += size * 0.95f
        paint.color = dimmed(cfg.clock.c2, dim)
        canvas.drawText(String.format("%02d", m), cx, y, paint)

        val small = size * 0.17f
        paint.textSize = small
        paint.letterSpacing = 0.18f
        paint.color = dimmed(cfg.clock.c1, dim)
        if (sp.getBoolean(K_DATE, true)) {
            y += small * 2.4f
            val d = SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(Date()).uppercase()
            canvas.drawText(d, cx, y, paint)
        }
        if (sp.getBoolean(K_INFO, true)) {
            val t = Info.text(Info.BAT or Info.ALARM, is24, false)
            if (t.isNotEmpty()) { y += small * 1.9f; paint.textSize = small * 0.85f; canvas.drawText(t, cx, y, paint) }
        }
    }
}
