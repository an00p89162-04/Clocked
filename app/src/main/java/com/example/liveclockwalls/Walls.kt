package com.example.liveclockwalls

import android.content.Context
import android.graphics.*
import java.text.SimpleDateFormat
import java.util.*

enum class ClockLayout { STACKED, INLINE }

/** A wallpaper = background layer + clock + subject layer drawn ON TOP of the clock (depth effect). */
class Wall(
    val name: String,
    val color: Int,
    val layout: ClockLayout,
    val clockTop: Float,                       // fraction of screen height
    val bg: (Canvas, Int, Int) -> Unit,
    val subject: ((Canvas, Int, Int) -> Unit)? = null
)

object Renderer {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    fun render(c: Canvas, w: Int, h: Int, wall: Wall, is24: Boolean, now: Date = Date()) {
        wall.bg(c, w, h)
        drawClock(c, w, h, wall, is24, now)
        wall.subject?.invoke(c, w, h)
    }

    private fun drawClock(c: Canvas, w: Int, h: Int, wall: Wall, is24: Boolean, now: Date) {
        val loc = Locale.getDefault()
        val hh = SimpleDateFormat(if (is24) "HH" else "hh", loc).format(now)
        val mm = SimpleDateFormat("mm", loc).format(now)
        val date = SimpleDateFormat("dd/MM/yyyy", loc).format(now)

        p.reset()
        p.isAntiAlias = true
        p.color = wall.color
        p.textAlign = Paint.Align.CENTER
        p.typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
        val top = h * wall.clockTop

        // date line
        p.textSize = h * 0.022f
        p.letterSpacing = 0.15f
        c.drawText(date, w / 2f, top - h * 0.015f, p)
        p.letterSpacing = 0f

        if (wall.layout == ClockLayout.STACKED) {
            p.textSize = 100f
            val fit = 100f * w * 0.7f / p.measureText("00")
            val size = minOf(h * 0.19f, fit)
            p.textSize = size
            val y1 = top + size * 0.78f
            c.drawText(hh, w / 2f, y1, p)
            c.drawText(mm, w / 2f, y1 + size * 0.95f, p)
        } else {
            p.textSize = 100f
            val size = 100f * w * 0.9f / p.measureText("$hh:$mm")
            p.textSize = size
            c.drawText("$hh:$mm", w / 2f, top + size * 0.78f, p)
        }
    }
}

object Walls {
    private fun gradient(c: Canvas, w: Int, h: Int, top: Int, bottom: Int) {
        val paint = Paint().apply { shader = LinearGradient(0f, 0f, 0f, h.toFloat(), top, bottom, Shader.TileMode.CLAMP) }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
    }

    private fun person(c: Canvas, cx: Float, baseY: Float, height: Float, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        val r = height * 0.065f
        c.drawCircle(cx, baseY - height + r, r, p)
        val bodyW = height * 0.2f
        val neck = baseY - height + r * 2.1f
        c.drawRoundRect(cx - bodyW / 2, neck, cx + bodyW / 2, baseY - height * 0.45f, 18f, 18f, p)
        val legW = height * 0.085f
        c.drawRect(cx - legW - 4f, baseY - height * 0.48f, cx - 4f, baseY, p)
        c.drawRect(cx + 4f, baseY - height * 0.48f, cx + legW + 4f, baseY, p)
    }

    private val builtIn: List<Wall> = listOf(
        Wall("Man Silhouette", 0xFFFFE8C8.toInt(), ClockLayout.STACKED, 0.12f,
            bg = { c, w, h -> gradient(c, w, h, 0xFFF59A3C.toInt(), 0xFF0A0A0A.toInt()) },
            subject = { c, w, h -> person(c, w / 2f, h * 0.92f, h * 0.55f, 0xFF050505.toInt()) }),

        Wall("Mountain Peak", 0xFFFFFFFF.toInt(), ClockLayout.INLINE, 0.18f,
            bg = { c, w, h -> gradient(c, w, h, 0xFF1E3C72.toInt(), 0xFFF7A8B8.toInt()) },
            subject = { c, w, h ->
                val path = Path().apply {
                    moveTo(0f, h * 0.75f); lineTo(w * 0.3f, h * 0.42f); lineTo(w * 0.5f, h * 0.6f)
                    lineTo(w * 0.75f, h * 0.27f); lineTo(w.toFloat(), h * 0.7f)
                    lineTo(w.toFloat(), h.toFloat()); lineTo(0f, h.toFloat()); close()
                }
                c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0B1426.toInt() })
            }),

        Wall("Moon", 0xFFCCCCCC.toInt(), ClockLayout.STACKED, 0.10f,
            bg = { c, w, h ->
                c.drawColor(Color.BLACK)
                val rnd = Random(7)
                val sp = Paint().apply { color = Color.WHITE }
                repeat(90) { c.drawCircle(rnd.nextFloat() * w, rnd.nextFloat() * h, 1f + rnd.nextFloat() * 2f, sp) }
            },
            subject = { c, w, h ->
                val cx = w * 0.7f; val cy = h * 0.66f; val r = w * 0.6f
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(cx - r * 0.3f, cy - r * 0.3f, r * 1.3f,
                        intArrayOf(0xFFE0E0E0.toInt(), 0xFF6E6E6E.toInt(), 0xFF111111.toInt()),
                        floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
                }
                c.drawCircle(cx, cy, r, paint)
            }),

        Wall("Skyscraper", 0xFFFFFFFF.toInt(), ClockLayout.STACKED, 0.10f,
            bg = { c, w, h -> gradient(c, w, h, 0xFF0A74DA.toInt(), 0xFF0A1A33.toInt()) },
            subject = { c, w, h ->
                val body = Paint().apply { color = 0xFF0D1B2A.toInt() }
                val win = Paint().apply { color = 0xFF2E6F95.toInt() }
                fun tower(x: Float, width: Float, top: Float) {
                    c.drawRect(x, top, x + width, h.toFloat(), body)
                    var y = top + 20f
                    while (y < h - 30f) {
                        var x2 = x + 12f
                        while (x2 < x + width - 20f) { c.drawRect(x2, y, x2 + 14f, y + 22f, win); x2 += 30f }
                        y += 44f
                    }
                }
                tower(w * 0.05f, w * 0.28f, h * 0.62f)
                tower(w * 0.62f, w * 0.33f, h * 0.55f)
                tower(w * 0.30f, w * 0.34f, h * 0.38f)
            }),

        Wall("Bold Red", 0xFFFFFFFF.toInt(), ClockLayout.STACKED, 0.20f,
            bg = { c, w, h -> gradient(c, w, h, 0xFFFF0A54.toInt(), 0xFF6B0020.toInt()) })
    )

    private fun decode(ctx: Context, path: String): Bitmap? =
        try { ctx.assets.open(path).use { BitmapFactory.decodeStream(it) } } catch (e: Exception) { null }

    private fun drawCrop(c: Canvas, bmp: Bitmap, w: Int, h: Int) {
        val s = maxOf(w.toFloat() / bmp.width, h.toFloat() / bmp.height)
        val sw = w / s; val sh = h / s
        val src = Rect(((bmp.width - sw) / 2).toInt(), ((bmp.height - sh) / 2).toInt(),
            ((bmp.width + sw) / 2).toInt(), ((bmp.height + sh) / 2).toInt())
        c.drawBitmap(bmp, src, Rect(0, 0, w, h), Paint(Paint.FILTER_BITMAP_FLAG))
    }

    /** Your own images: assets/wallpapers/<name>/bg.jpg (+ optional subject.png, same size, transparent). */
    private fun fromAssets(ctx: Context): List<Wall> {
        val dirs = try { ctx.assets.list("wallpapers") } catch (e: Exception) { null } ?: return emptyList()
        return dirs.sorted().mapNotNull { d ->
            val files = ctx.assets.list("wallpapers/$d") ?: return@mapNotNull null
            val bgName = when { "bg.jpg" in files -> "bg.jpg"; "bg.png" in files -> "bg.png"; else -> return@mapNotNull null }
            val bgL = lazy { decode(ctx, "wallpapers/$d/$bgName") }
            val subL = lazy { if ("subject.png" in files) decode(ctx, "wallpapers/$d/subject.png") else null }
            Wall(d.replace('_', ' '), Color.WHITE, ClockLayout.STACKED, 0.12f,
                bg = { c, w, h -> bgL.value?.let { drawCrop(c, it, w, h) } },
                subject = { c, w, h -> subL.value?.let { drawCrop(c, it, w, h) } })
        }
    }

    fun all(ctx: Context): List<Wall> = builtIn + fromAssets(ctx)
}
