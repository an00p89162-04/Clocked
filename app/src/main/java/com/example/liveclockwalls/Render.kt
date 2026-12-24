package com.example.liveclockwalls

import android.content.Context
import android.graphics.*
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.cos
import kotlin.math.sin

class Seg(val t: String, val ci: Int)

/** Rain / snow / sakura particles. */
class Fx {
    private val rnd = Random(3)
    private var n = 0
    private var cw = 0
    private var ch = 0
    private var x = FloatArray(0)
    private var y = FloatArray(0)
    private var v = FloatArray(0)
    private var ph = FloatArray(0)
    private var rot = FloatArray(0)
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tmp = RectF()

    private fun ensure(count: Int, w: Int, h: Int) {
        if (count == n && w == cw && h == ch) return
        n = count; cw = w; ch = h
        x = FloatArray(n) { rnd.nextFloat() * w }
        y = FloatArray(n) { rnd.nextFloat() * h }
        v = FloatArray(n) { 0.6f + rnd.nextFloat() * 0.8f }
        ph = FloatArray(n) { rnd.nextFloat() * 6.28f }
        rot = FloatArray(n) { rnd.nextFloat() * 360f }
    }

    fun step(dt: Float, cfg: Cfg, w: Int, h: Int) {
        ensure(cfg.fxAmount.toInt().coerceIn(1, 600), w, h)
        for (i in 0 until n) {
            when (cfg.fx) {
                1 -> {
                    y[i] += h * 0.9f * cfg.fxSpeed * v[i] * dt
                    x[i] -= w * 0.06f * cfg.fxSpeed * dt
                }
                2 -> {
                    ph[i] += dt * (0.8f + v[i])
                    y[i] += h * 0.10f * cfg.fxSpeed * v[i] * dt
                    x[i] += sin(ph[i]) * w * 0.05f * dt * cfg.fxSpeed
                }
                3 -> {
                    ph[i] += dt * (0.8f + v[i])
                    y[i] += h * 0.09f * cfg.fxSpeed * v[i] * dt
                    x[i] += (sin(ph[i]) * 0.05f + 0.02f) * w * dt * cfg.fxSpeed
                    rot[i] += 120f * dt * cfg.fxSpeed
                }
            }
            if (y[i] > h + 40f) { y[i] = -40f; x[i] = rnd.nextFloat() * w }
            if (x[i] < -40f) x[i] = w + 40f
            if (x[i] > w + 40f) x[i] = -40f
        }
    }

    fun draw(c: Canvas, cfg: Cfg, w: Int, h: Int) {
        p.reset()
        p.isAntiAlias = true
        p.color = cfg.fxColor
        p.alpha = (cfg.fxAlpha * 255).toInt().coerceIn(0, 255)
        for (i in 0 until n) {
            when (cfg.fx) {
                1 -> {
                    p.strokeWidth = maxOf(1.5f, w * 0.003f * cfg.fxSize)
                    val len = h * 0.03f * cfg.fxSize * v[i]
                    c.drawLine(x[i], y[i], x[i] + len * 0.07f, y[i] - len, p)
                }
                2 -> c.drawCircle(x[i], y[i], w * 0.006f * cfg.fxSize * v[i] + 1f, p)
                3 -> {
                    c.save()
                    c.translate(x[i], y[i])
                    c.rotate(rot[i])
                    val r = w * 0.014f * cfg.fxSize * v[i]
                    tmp.set(-r, -r * 0.55f, r, r * 0.55f)
                    c.drawOval(tmp, p)
                    c.restore()
                }
            }
        }
    }
}

/** Phone tilt -> parallax. x,y are smoothed values in -1..1 */
class Tilt(ctx: Context) : SensorEventListener {
    var x = 0f
    var y = 0f
    private var running = false
    private val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    fun start() {
        if (running) return
        val s = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        sm.registerListener(this, s, SensorManager.SENSOR_DELAY_GAME)
        running = true
    }

    fun stop() {
        if (!running) return
        sm.unregisterListener(this)
        running = false
    }

    override fun onSensorChanged(e: SensorEvent) {
        val tx = (-e.values[0] / 6f).coerceIn(-1f, 1f)
        val ty = ((e.values[2] - 3f) / 6f).coerceIn(-1f, 1f)
        x += (tx - x) * 0.12f
        y += (ty - y) * 0.12f
    }

    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
}

/** Draws one full wallpaper frame: background -> clock/date/text -> subject -> effects. */
class Scene {
    private val fx = Fx()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val layerPaint = Paint()
    private val boundsR = android.graphics.Rect()
    private var last = System.nanoTime()
    private val dfs = HashMap<String, SimpleDateFormat>()
    private var cfKey = ""
    private var cfVal: ColorFilter? = null

    private fun df(p: String): SimpleDateFormat =
        dfs.getOrPut(p) { SimpleDateFormat(p, Locale.getDefault()) }

    private fun hueMatrix(deg: Float): FloatArray {
        val r = Math.toRadians(deg.toDouble())
        val co = cos(r).toFloat()
        val si = sin(r).toFloat()
        val lr = 0.213f; val lg = 0.715f; val lb = 0.072f
        return floatArrayOf(
            lr + co * (1 - lr) + si * (-lr), lg + co * (-lg) + si * (-lg), lb + co * (-lb) + si * (1 - lb), 0f, 0f,
            lr + co * (-lr) + si * 0.143f, lg + co * (1 - lg) + si * 0.140f, lb + co * (-lb) + si * (-0.283f), 0f, 0f,
            lr + co * (-lr) + si * (-(1 - lr)), lg + co * (-lg) + si * lg, lb + co * (1 - lb) + si * lb, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    }

    private fun filterFor(cfg: Cfg): ColorFilter? {
        val key = "${cfg.hue}|${cfg.sat}|${cfg.bright}|${cfg.contrast}"
        if (key == cfKey) return cfVal
        cfKey = key
        cfVal = if (cfg.hue == 0f && cfg.sat == 1f && cfg.bright == 0f && cfg.contrast == 1f) null else {
            val m = ColorMatrix()
            m.setSaturation(cfg.sat)
            if (cfg.hue != 0f) m.postConcat(ColorMatrix(hueMatrix(cfg.hue)))
            val k = cfg.contrast
            val t = (1f - k) * 127.5f + cfg.bright * 255f
            m.postConcat(ColorMatrix(floatArrayOf(
                k, 0f, 0f, 0f, t,
                0f, k, 0f, 0f, t,
                0f, 0f, k, 0f, t,
                0f, 0f, 0f, 1f, 0f
            )))
            ColorMatrixColorFilter(m)
        }
        return cfVal
    }

    private fun startLayer(c: Canvas, w: Int, h: Int, f: ColorFilter?): Int {
        return if (f == null) c.save() else {
            layerPaint.colorFilter = f
            c.saveLayer(0f, 0f, w.toFloat(), h.toFloat(), layerPaint)
        }
    }

    fun draw(c: Canvas, w: Int, h: Int, wall: Wall, cfg: Cfg, is24: Boolean, tx: Float, ty: Float) {
        val tn = System.nanoTime()
        val dt = ((tn - last) / 1e9f).coerceIn(0f, 0.1f)
        last = tn
        val now = Date()
        val unit = w * 0.04f
        val wallAmt = if (cfg.parWallOn) cfg.parWallAmt else 0f
        val textAmt = if (cfg.parTextOn) cfg.parTextAmt else 0f
        val filter = filterFor(cfg)

        // 1) background
        var s = startLayer(c, w, h, filter)
        if (wallAmt > 0f) {
            c.translate(tx * wallAmt * unit * 0.5f, ty * wallAmt * unit * 0.5f)
            val sc = 1f + 0.05f * wallAmt
            c.scale(sc, sc, w / 2f, h / 2f)
        }
        wall.bg(c, w, h)
        c.restoreToCount(s)

        // 2) clock, date, custom text (behind the subject unless "Show over foreground")
        val ox = tx * textAmt * unit * 0.9f
        val oy = ty * textAmt * unit * 0.9f
        drawTexts(c, w, h, wall, cfg, now, is24, ox, oy, false)

        // 3) subject cut-out (in front of the clock = depth effect)
        val sub = wall.subject
        if (sub != null) {
            s = startLayer(c, w, h, filter)
            if (wallAmt > 0f) {
                c.translate(tx * wallAmt * unit * 1.2f, ty * wallAmt * unit * 1.2f)
                val sc = 1f + 0.11f * wallAmt
                c.scale(sc, sc, w / 2f, h / 2f)
            }
            sub(c, w, h)
            c.restoreToCount(s)
        }

        // 3b) layers set to "Show over foreground"
        drawTexts(c, w, h, wall, cfg, now, is24, ox, oy, true)

        // 4) effects on top
        if (cfg.fx != 0) {
            fx.step(dt, cfg, w, h)
            fx.draw(c, cfg, w, h)
        }
    }

    private fun drawTexts(c: Canvas, w: Int, h: Int, wall: Wall, cfg: Cfg, now: Date, is24: Boolean,
                          ox: Float, oy: Float, front: Boolean) {
        val clockLines = if (cfg.clock.on) clockLines(cfg.clock, now, is24) else null
        val clockCap = if (clockLines != null) 0.42f * h / (clockLines.size * 0.95f) else 0f
        val clockBox = if (clockLines != null)
            drawLayer(c, w, h, cfg.clock, clockLines, wall.clockTop, ox, oy, clockCap, null, true) else null
        if (clockLines != null && cfg.clock.front == front) {
            drawLayer(c, w, h, cfg.clock, clockLines, wall.clockTop, ox, oy, clockCap, null, false)
        }
        var dateBox: FloatArray? = null
        if (cfg.date.on && cfg.date.front == front) {
            dateBox = drawLayer(c, w, h, cfg.date, dateLines(cfg.date, now), wall.clockTop - 0.045f, ox, oy, h * 0.03f, clockBox, true)
            drawLayer(c, w, h, cfg.date, dateLines(cfg.date, now), wall.clockTop - 0.045f, ox, oy, h * 0.03f, clockBox, false)
        }
        // auto: under the date when the date sits below the clock, otherwise under the clock
        val infoMode = if (cfg.infoPos != 0) cfg.infoPos else if (cfg.date.on && cfg.date.anchor == 2) 2 else 3
        // under the clock it is always drawn in front so a cut-out subject never hides it
        if (cfg.infoMask != 0 && (if (infoMode == 3) front else cfg.date.front == front)) {
            val txt = Info.text(cfg.infoMask, is24, cfg.infoF)
            if (txt.isNotEmpty()) {
                val mode = infoMode
                val dRef: FloatArray? = if (mode == 3 || !cfg.date.on) null
                    else (dateBox ?: drawLayer(c, w, h, cfg.date, dateLines(cfg.date, now), wall.clockTop - 0.045f, ox, oy, h * 0.03f, clockBox, true))
                val ref = dRef ?: clockBox
                val il = infoLayer(cfg)
                il.anchor = if (mode == 1 && dRef != null) 1 else 2
                drawLayer(c, w, h, il, listOf(listOf(Seg(txt, 0))), wall.clockTop + 0.2f, ox, oy, h * 0.03f, ref, false)
            }
        }
        if (cfg.text.on && cfg.text.front == front) {
            drawLayer(c, w, h, cfg.text, textLines(cfg.text), 0.82f, ox, oy, h * 0.05f, clockBox, false)
        }
    }

    private val infoL = TextLayer(on = true)

    /** The info line looks like the date (font, colour, glow) but a bit smaller, and sits right under it. */
    private fun infoLayer(cfg: Cfg): TextLayer {
        val d = cfg.date
        val l = infoL
        l.font = d.font; l.spacing = d.spacing; l.c1 = d.c1; l.c2 = d.c1; l.c3 = d.c1
        l.alpha = d.alpha; l.caps = d.caps; l.front = d.front
        l.size = d.size * cfg.infoSize; l.lineGap = 1f; l.stretch = 1f; l.stretchY = 1f
        l.skew = 0f; l.tiltX = 0f; l.tiltY = 0f; l.rot = 0f; l.dx = 0f; l.dy = 0f
        l.anchor = 2; l.align = 0; l.gap = 0.006f
        for (i in 0..2) { l.glowC[i] = d.glowC[0]; l.glowS[i] = d.glowS[0]; l.strokeC[i] = d.strokeC[0]; l.strokeS[i] = d.strokeS[0] }
        return l
    }

    private fun clockLines(L: TextLayer, now: Date, is24: Boolean): List<List<Seg>> {
        val hh = df(if (is24) "HH" else "hh").format(now)
        val mm = df("mm").format(now)
        val ss = df("ss").format(now)
        val fmt = Opts.CLOCK_FORMATS[L.fmt.coerceIn(0, Opts.CLOCK_FORMATS.size - 1)]
        val lines = ArrayList<List<Seg>>()
        for (raw in fmt.split("\n")) {
            val segs = ArrayList<Seg>()
            var i = 0
            while (i < raw.length) {
                when (raw[i]) {
                    'h' -> { segs.add(Seg(hh, 0)); i += 2 }
                    'm' -> { segs.add(Seg(mm, 1)); i += 2 }
                    's' -> { segs.add(Seg(ss, 2)); i += 2 }
                    else -> { segs.add(Seg(raw[i].toString(), 0)); i += 1 }
                }
            }
            lines.add(segs)
        }
        return lines
    }

    private fun dateLines(L: TextLayer, now: Date): List<List<Seg>> {
        val pat = Opts.DATE_FORMATS[L.fmt.coerceIn(0, Opts.DATE_FORMATS.size - 1)]
        var s = df(pat).format(now)
        if (L.caps) s = s.uppercase()
        return listOf(listOf(Seg(s, 0)))
    }

    private fun textLines(L: TextLayer): List<List<Seg>> {
        val t = if (L.caps) L.text.uppercase() else L.text
        return t.split("\n").map { listOf(Seg(it, 0)) }
    }

    /** Pin-hole perspective: tilt the text plane around the vertical (tiltY) and horizontal (tiltX) axis through (px,py). */
    private fun perspective(px: Float, py: Float, tiltX: Float, tiltY: Float, w: Float): Matrix {
        val d = w * 1.6f
        val ay = Math.toRadians(tiltY.toDouble()); val ax = Math.toRadians(tiltX.toDouble())
        val src = floatArrayOf(px - w, py - w, px + w, py - w, px + w, py + w, px - w, py + w)
        val dst = FloatArray(8)
        for (i in 0 until 4) {
            val x = src[i * 2] - px; val y = src[i * 2 + 1] - py
            var X = x * Math.cos(ay); var Z = x * Math.sin(ay)
            var Y = y * Math.cos(ax); Z += y * Math.sin(ax)
            val s = d / (d - Z)
            dst[i * 2] = (px + X * s).toFloat(); dst[i * 2 + 1] = (py + Y * s).toFloat()
        }
        val m = Matrix(); m.setPolyToPoly(src, 0, dst, 0, 4); return m
    }

    /** Draws one text layer (or only measures it when [dry]); returns its ink box [l, t, r, b] on screen.
     *  If the layer is attached to the clock ([ref] = clock box) it is placed above/below/beside it. */
    private fun drawLayer(c: Canvas, w: Int, h: Int, L: TextLayer, lines: List<List<Seg>>,
                          topFrac: Float, ox: Float, oy: Float, cap: Float,
                          ref: FloatArray?, dry: Boolean): FloatArray {
        if (lines.isEmpty()) return FloatArray(9)
        val p = paint
        p.reset()
        p.isAntiAlias = true
        p.typeface = Fonts.get(L.font)
        p.letterSpacing = L.spacing
        p.textAlign = Paint.Align.LEFT
        p.textSize = 100f
        var maxW = 1f
        for (ln in lines) {
            var lw = 0f
            for (sg in ln) lw += p.measureText(sg.t)
            if (lw > maxW) maxW = lw
        }
        // Real glyph extents of this font (measured at 100px) so tall-digit fonts never touch between lines
        val sample = StringBuilder("0123456789")
        for (ln in lines) for (sg in ln) sample.append(sg.t)
        p.getTextBounds(sample.toString(), 0, sample.length, boundsR)
        val upU = -boundsR.top / 100f
        val hU = boundsR.height() / 100f
        val n = lines.size
        val advU = maxOf(0.95f * L.lineGap, hU + 0.10f * L.lineGap)
        val blockU = advU * (n - 1) + maxOf(0.8f, upU)
        val oldU = 0.95f * L.lineGap * (n - 1) + 0.8f
        val fit = if (blockU > oldU * 1.1f) oldU * 1.1f / blockU else 1f   // keep overall block height
        val size = minOf(cap, 100f * w * 0.88f / maxW) * fit * L.size
        p.textSize = size
        val adv = advU * size
        val base = maxOf(0.8f, upU) * size
        val wTxt = maxW * size / 100f * L.stretch
        val sy = L.stretchY
        val inkHeight = (adv * (lines.size - 1) + hU * size) * sy   // on-screen ink height
        val inkHeightRaw = inkHeight / sy
        val inkOff = base - upU * size              // block top -> ink top
        var cx = w / 2f + L.dx * w + ox
        var top = topFrac * h + L.dy * h + oy
        val blockH = adv * (lines.size - 1) + base
        var pivotY = top + blockH / 2f
        var rotA = L.rot
        if (L.anchor != 0 && ref != null && ref.size >= 9) {
            val gap = L.gap * h
            val rc = ref[4]; val hwC = ref[5]; val hhC = ref[6] / 2f
            val ra = Math.toRadians(rc.toDouble()); val c0 = Math.cos(ra).toFloat(); val s0 = Math.sin(ra).toFloat()
            val al = L.align.toFloat()
            var lx: Float; var ly: Float
            if (L.anchor == 1 || L.anchor == 2) {
                lx = al * (hwC - wTxt / 2f)
                ly = (hhC + gap + inkHeight / 2f) * (if (L.anchor == 1) -1f else 1f)
            } else {
                ly = al * (hhC - wTxt / 2f)
                lx = (hwC + gap + inkHeight / 2f) * (if (L.anchor == 3) -1f else 1f)
                rotA += if (L.anchor == 3) -90f else 90f
            }
            rotA += rc
            val cX = ref[7] + lx * c0 - ly * s0
            val cY = ref[8] + lx * s0 + ly * c0
            cx = cX + L.dx * w + ox
            val cy = cY + L.dy * h + oy
            top = cy - (inkOff + inkHeightRaw / 2f)
            pivotY = cy
        }
        // ink box after rotation (perspective ignored)
        val hw = wTxt / 2f
        val inkT = top + inkOff
        val inkB = inkT + inkHeightRaw
        val rad = Math.toRadians(rotA.toDouble()); val cs = Math.cos(rad).toFloat(); val sn = Math.sin(rad).toFloat()
        var bl = Float.MAX_VALUE; var bt = Float.MAX_VALUE; var br = -Float.MAX_VALUE; var bb = -Float.MAX_VALUE
        for (k in 0 until 4) {
            val px = if (k % 2 == 0) -hw else hw
            val py = ((if (k < 2) inkT else inkB) - pivotY) * sy
            val rx = cx + px * cs - py * sn
            val ry = pivotY + px * sn + py * cs
            bl = minOf(bl, rx); br = maxOf(br, rx); bt = minOf(bt, ry); bb = maxOf(bb, ry)
        }
        val dyl = (inkT + inkHeightRaw / 2f - pivotY) * sy
        val info = floatArrayOf(bl, bt, br, bb, rotA, hw, inkHeight, cx - dyl * sn, pivotY + dyl * cs)
        if (dry) return info
        c.save()
        c.rotate(rotA, cx, pivotY)
        if (L.tiltX != 0f || L.tiltY != 0f) c.concat(perspective(cx, pivotY, L.tiltX, L.tiltY, w.toFloat()))
        if (L.stretch != 1f || sy != 1f) c.scale(L.stretch, sy, cx, pivotY)
        if (L.skew != 0f) { c.translate(cx, pivotY); c.skew(L.skew, 0f); c.translate(-cx, -pivotY) }
        var y = top + base
        for (ln in lines) {
            var lw = 0f
            for (sg in ln) lw += p.measureText(sg.t)
            var x = cx - lw / 2f
            for (sg in ln) {
                p.color = when (sg.ci) { 0 -> L.c1; 1 -> L.c2; else -> L.c3 }
                p.alpha = (L.alpha * 255).toInt().coerceIn(0, 255)
                val k = sg.ci.coerceIn(0, 2)
                val fillColor = p.color
                val a255 = p.alpha
                if (L.glowS[k] > 0f) {      // glow (drawn twice for strength)
                    p.setShadowLayer(L.glowS[k] * w * 0.05f + 1f, 0f, 0f, L.glowC[k])
                    c.drawText(sg.t, x, y, p)
                    c.drawText(sg.t, x, y, p)
                    p.clearShadowLayer()
                }
                if (L.strokeS[k] > 0f) {    // outline
                    p.style = Paint.Style.STROKE
                    p.strokeJoin = Paint.Join.ROUND
                    p.strokeWidth = L.strokeS[k] * size * 0.12f + 1f
                    p.color = L.strokeC[k]; p.alpha = a255
                    c.drawText(sg.t, x, y, p)
                    p.style = Paint.Style.FILL
                    p.color = fillColor; p.alpha = a255
                }
                c.drawText(sg.t, x, y, p)
                x += p.measureText(sg.t)
            }
            y += adv
        }
        c.restore()
        return info
    }
}
