package com.example.liveclockwalls

import android.content.Context
import android.graphics.*
import java.io.File
import org.json.JSONObject
import java.util.Random
import android.util.LruCache

class Wall(
    val id: String,
    val name: String,
    val cat: String,
    val clockTop: Float,
    val makeCfg: () -> Cfg,
    val bg: (Canvas, Int, Int) -> Unit,
    val subject: ((Canvas, Int, Int) -> Unit)? = null,
    val own: Boolean = false,
    val dir: File? = null
)

object Walls {
    private var cache: List<Wall>? = null

    fun invalidate() { cache = null }

    fun all(ctx: Context): List<Wall> {
        cache?.let { return it }
        val app = ctx.applicationContext
        val list = ArrayList<Wall>(builtIn)
        list.addAll(fromAssets(app))
        val have = list.map { it.id }.toHashSet()
        fromDownloads(app).forEach { if (it.id !in have) list.add(it) }
        val mine = File(app.filesDir, "mine").listFiles()?.filter { it.isDirectory }?.sortedBy { it.name }
            ?: emptyList()
        mine.forEachIndexed { i, d ->
            fromFolder("m_" + d.name, "My photo ${i + 1}", "Mine", d, true)?.let { list.add(it) }
        }
        cache = list
        return list
    }

    fun find(ctx: Context, id: String?): Wall {
        val l = all(ctx)
        return l.firstOrNull { it.id == id } ?: l[0]
    }

    // ---------- default settings ----------
    private fun mk(font: Int, c1: Int, c2: Int, fmt: Int = 4, dateFont: Int = font): () -> Cfg = {
        val c = Cfg()
        c.clock.font = font; c.clock.fmt = fmt; c.clock.c1 = c1; c.clock.c2 = c2; c.clock.c3 = c1
        c.date.font = dateFont; c.date.c1 = c1; c.date.caps = true
        c.text.font = font; c.text.c1 = c1
        c
    }

    // ---------- drawing helpers ----------
    private fun gradient(c: Canvas, w: Int, h: Int, top: Int, bottom: Int) {
        val paint = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), top, bottom, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
    }

    private fun glow(c: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(cx, cy, r, color, color and 0x00FFFFFF, Shader.TileMode.CLAMP)
        }
        c.drawCircle(cx, cy, r, paint)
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

    private fun astronaut(c: Canvas, cx: Float, baseY: Float, hgt: Float) {
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFC9CBD3.toInt() }
        val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF8E909A.toInt() }
        val r = hgt * 0.14f
        val torsoTop = baseY - hgt + r * 1.7f
        c.drawRoundRect(cx - hgt * 0.17f, baseY - hgt * 0.40f, cx - hgt * 0.02f, baseY, 14f, 14f, body)
        c.drawRoundRect(cx + hgt * 0.02f, baseY - hgt * 0.40f, cx + hgt * 0.17f, baseY, 14f, 14f, body)
        c.drawRoundRect(cx - hgt * 0.2f, torsoTop, cx + hgt * 0.2f, baseY - hgt * 0.38f, 24f, 24f, body)
        c.drawRoundRect(cx - hgt * 0.31f, torsoTop + hgt * 0.02f, cx - hgt * 0.19f, baseY - hgt * 0.45f, 20f, 20f, body)
        c.drawRoundRect(cx + hgt * 0.19f, torsoTop + hgt * 0.02f, cx + hgt * 0.31f, baseY - hgt * 0.45f, 20f, 20f, body)
        c.drawRoundRect(cx - hgt * 0.15f, torsoTop + hgt * 0.04f, cx + hgt * 0.15f, baseY - hgt * 0.45f, 16f, 16f, dark)
        c.drawCircle(cx, baseY - hgt + r, r, body)
    }

    private fun pines(c: Canvas, w: Int, baseY: Float, n: Int, ph: Float, color: Int, seed: Int) {
        val r = Random(seed.toLong())
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        c.drawRect(0f, baseY, w.toFloat(), baseY + 4000f, p)
        for (i in 0 until n) {
            val x = (i + r.nextFloat() * 0.8f) * w / n
            val hh = ph * (0.6f + r.nextFloat() * 0.6f)
            val bw = hh * 0.30f
            val path = Path()
            path.moveTo(x, baseY - hh)
            path.lineTo(x - bw, baseY)
            path.lineTo(x + bw, baseY)
            path.close()
            c.drawPath(path, p)
        }
    }

    private fun city(c: Canvas, w: Int, h: Int, seed: Int, minTop: Float, count: Int, color: Int, win: Int) {
        val r = Random(seed.toLong())
        val body = Paint().apply { this.color = color }
        val wp = Paint().apply { this.color = win }
        val bw = w.toFloat() / count
        for (i in 0 until count) {
            val top = h * (minTop + r.nextFloat() * 0.25f)
            val x = i * bw
            c.drawRect(x, top, x + bw - 4f, h.toFloat(), body)
            var y = top + 20f
            while (y < h * 0.97f) {
                var x2 = x + 8f
                while (x2 < x + bw - 16f) {
                    if (r.nextFloat() > 0.45f) c.drawRect(x2, y, x2 + 8f, y + 14f, wp)
                    x2 += 18f
                }
                y += 30f
            }
        }
    }

    private fun bird(c: Canvas, cx: Float, cy: Float, s: Float) {
        val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1B2A38.toInt() }
        val belly = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF2A33A.toInt() }
        val tail = Path().apply {
            moveTo(cx - 1.2f * s, cy - 0.1f * s); lineTo(cx - 3.2f * s, cy + 1.0f * s)
            lineTo(cx - 1.0f * s, cy + 0.5f * s); close()
        }
        c.drawPath(tail, dark)
        c.drawOval(RectF(cx - 1.3f * s, cy - 0.8f * s, cx + 1.0f * s, cy + 0.8f * s), dark)
        c.drawOval(RectF(cx - 0.4f * s, cy - 0.3f * s, cx + 0.9f * s, cy + 0.75f * s), belly)
        c.drawCircle(cx + 1.0f * s, cy - 0.7f * s, 0.55f * s, dark)
        val beak = Path().apply {
            moveTo(cx + 1.45f * s, cy - 0.8f * s); lineTo(cx + 2.3f * s, cy - 0.65f * s)
            lineTo(cx + 1.45f * s, cy - 0.5f * s); close()
        }
        c.drawPath(beak, dark)
        val leg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1B2A38.toInt(); strokeWidth = s * 0.08f }
        c.drawLine(cx - 0.1f * s, cy + 0.7f * s, cx - 0.1f * s, cy + 1.4f * s, leg)
        c.drawLine(cx + 0.3f * s, cy + 0.7f * s, cx + 0.3f * s, cy + 1.4f * s, leg)
    }

    // ---------- built-in wallpapers (original art, drawn in code) ----------
    private val builtIn: List<Wall> by lazy {
        listOf(
            Wall("night", "Night City", "Cities", 0.10f, mk(Fonts.idx("font133.ttf"), 0xFFFFE0F5.toInt(), 0xFFFF80C8.toInt(), 2),
                bg = { c, w, h ->
                    gradient(c, w, h, 0xFF0B0B2B.toInt(), 0xFFB0408A.toInt())
                    glow(c, w * 0.5f, h * 0.6f, w * 0.7f, 0x66FFB0E0.toInt())
                },
                subject = { c, w, h ->
                    city(c, w, h, 3, 0.62f, 9, 0xFF0A0A1E.toInt(), 0xFFFFD27A.toInt())
                })
        )
    }

    // ---------- bitmap-based walls (assets + user photos) ----------
    private fun drawCrop(c: Canvas, bmp: Bitmap, w: Int, h: Int) {
        val s = maxOf(w.toFloat() / bmp.width, h.toFloat() / bmp.height)
        val sw = w / s
        val sh = h / s
        val src = Rect(((bmp.width - sw) / 2).toInt(), ((bmp.height - sh) / 2).toInt(),
            ((bmp.width + sw) / 2).toInt(), ((bmp.height + sh) / 2).toInt())
        c.drawBitmap(bmp, src, Rect(0, 0, w, h), Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun fromFolder(id: String, name: String, cat: String, dir: File, own: Boolean): Wall? {
        val bgF = File(dir, "bg.jpg")
        if (!bgF.exists()) return null
        val subF = File(dir, "subject.png")
        val bgL = lazy { BitmapFactory.decodeFile(bgF.path) }
        val subL = lazy { if (subF.exists()) BitmapFactory.decodeFile(subF.path) else null }
        return Wall(id, name, cat, 0.12f, mk(Fonts.idx("font79.otf"), Color.WHITE, Color.WHITE, 4),
            bg = { c, w, h -> bgL.value?.let { drawCrop(c, it, w, h) } },
            subject = { c, w, h -> subL.value?.let { drawCrop(c, it, w, h) } },
            own = own, dir = dir)
    }

    private fun decodeAsset(ctx: Context, path: String): Bitmap? =
        try { ctx.assets.open(path).use { BitmapFactory.decodeStream(it) } } catch (e: Exception) { null }

    // Bundled wallpapers are 1440x3200: decode only as large as the target needs and keep a small LRU
    // so the gallery (30+ wallpapers) never holds every full-size bitmap in memory.
    private val assetCache = object : LruCache<String, Bitmap>(128 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private val assetDims = HashMap<String, IntArray>()
    /** Bundled assets use relative paths; downloaded wallpapers use absolute file paths. */
    private fun openAny(ctx: Context, path: String): java.io.InputStream =
        if (path.startsWith("/")) java.io.FileInputStream(path) else ctx.assets.open(path)

    @Synchronized
    private fun decodeScaled(ctx: Context, path: String, w: Int, h: Int): Bitmap? {
        return try {
            val d = assetDims.getOrPut(path) {
                val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                openAny(ctx, path).use { BitmapFactory.decodeStream(it, null, o) }
                intArrayOf(o.outWidth, o.outHeight)
            }
            var s = 1
            while (d[0] / (s * 2) >= w && d[1] / (s * 2) >= h) s *= 2
            val key = "$path@$s"
            assetCache.get(key) ?: run {
                val o2 = BitmapFactory.Options().apply { inSampleSize = s }
                val b = openAny(ctx, path).use { BitmapFactory.decodeStream(it, null, o2) }
                if (b != null) assetCache.put(key, b)
                b
            }
        } catch (e: Throwable) { null }
    }

    /** Per-wallpaper defaults from assets/wallpapers/<Name>/config.json (font index, layout, colours, depth). */
    private fun cfgFromJson(j: JSONObject): () -> Cfg = {
        val c = Cfg()
        fun col(k: String, d: String) = try { Color.parseColor(j.optString(k, d)) } catch (e: Exception) { Color.WHITE }
        fun f(k: String, d: Double) = j.optDouble(k, d).toFloat()
        val clk = c.clock
        clk.font = Fonts.idx(j.optString("fontFile", "font79.otf")); clk.fmt = j.optInt("fmt", 4)
        clk.size = f("size", 1.0); clk.dx = f("dx", 0.0); clk.dy = f("dy", 0.0)
        clk.lineGap = f("lineGap", 1.0); clk.spacing = f("spacing", 0.0)
        clk.rot = f("rot", 0.0); clk.skew = f("skew", 0.0); clk.tiltX = f("tiltX", 0.0); clk.tiltY = f("tiltY", 0.0)
        clk.stretch = f("stretch", 1.0); clk.stretchY = f("stretchY", 1.0); clk.front = j.optBoolean("front", false)
        clk.c1 = col("c1", "#FFFFFF"); clk.c2 = col("c2", "#FFFFFF"); clk.c3 = clk.c1
        val dt = c.date
        dt.font = if (j.has("dateFontFile")) Fonts.idx(j.optString("dateFontFile")) else clk.font; dt.caps = true
        dt.c1 = col("dateColor", "#FFFFFF"); dt.c2 = dt.c1; dt.c3 = dt.c1
        dt.size = f("dateSize", 1.0); dt.dx = f("dateDx", 0.0); dt.dy = f("dateDy", 0.0)
        dt.spacing = f("dateSpacing", 0.05)
        dt.fmt = j.optInt("dateFmt", 0); dt.rot = f("dateRot", 0.0); dt.skew = f("dateSkew", 0.0)
        dt.tiltX = f("dateTiltX", 0.0); dt.tiltY = f("dateTiltY", 0.0); dt.stretch = f("dateStretch", 1.0); dt.stretchY = f("dateStretchY", 1.0)
        dt.anchor = j.optInt("dateAnchor", 0); dt.align = j.optInt("dateAlign", 0); dt.gap = f("dateGap", 0.012)
        dt.alpha = f("dateAlpha", 1.0); dt.front = j.optBoolean("dateFront", false)
        c.text.font = clk.font; c.text.c1 = clk.c1
        c.parWallOn = false; c.parTextOn = false   // parallax off by default (depth cut-out still works)
        c
    }

    /** Wallpapers fetched from the Store: filesDir/dl/<Name>/{bg.webp, subject.webp, config.json} */
    private fun fromDownloads(app: Context): List<Wall> {
        val dirs = File(app.filesDir, "dl").listFiles()?.filter { it.isDirectory }?.sortedBy { it.name } ?: return emptyList()
        return dirs.mapNotNull { d ->
            val bg = File(d, "bg.webp"); if (!bg.exists()) return@mapNotNull null
            val sub = File(d, "subject.webp")
            val j = try { JSONObject(File(d, "config.json").readText()) } catch (e: Exception) { null }
            Wall("a_" + d.name, j?.optString("name", "")?.ifEmpty { null } ?: d.name.replace('_', ' '),
                j?.optString("cat", "")?.ifEmpty { null } ?: "Extra",
                j?.optDouble("clockTop", 0.12)?.toFloat() ?: 0.12f,
                if (j != null) cfgFromJson(j) else mk(Fonts.idx("font79.otf"), Color.WHITE, Color.WHITE, 4),
                bg = { c, w, h -> decodeScaled(app, bg.absolutePath, w, h)?.let { drawCrop(c, it, w, h) } },
                subject = if (sub.exists()) ({ c, w, h -> decodeScaled(app, sub.absolutePath, w, h)?.let { drawCrop(c, it, w, h) } }) else null)
        }
    }

    /** assets/wallpapers/<Name>/bg.jpg (+ optional subject.png) */
    private fun fromAssets(ctx0: Context): List<Wall> {
        val app = ctx0.applicationContext; val ctx = app
        val dirs = try { ctx.assets.list("wallpapers") } catch (e: Exception) { null } ?: return emptyList()
        return dirs.sorted().mapNotNull { d ->
            val files = ctx.assets.list("wallpapers/$d") ?: return@mapNotNull null
            val bgName = when {
                "bg.webp" in files -> "bg.webp"
                "bg.jpg" in files -> "bg.jpg"
                "bg.png" in files -> "bg.png"
                else -> return@mapNotNull null
            }
            val subName = when { "subject.webp" in files -> "subject.webp"; "subject.png" in files -> "subject.png"; else -> null }
            val hasSub = subName != null
            val bgPath = "wallpapers/$d/$bgName"
            val subPath = "wallpapers/$d/${subName ?: "subject.png"}"
            val j = try {
                if ("config.json" in files)
                    JSONObject(ctx.assets.open("wallpapers/$d/config.json").bufferedReader().use { it.readText() })
                else null
            } catch (e: Exception) { null }
            Wall("a_$d", j?.optString("name", "") ?.ifEmpty { null } ?: d.replace('_', ' '),
                j?.optString("cat", "")?.ifEmpty { null } ?: "Extra",
                j?.optDouble("clockTop", 0.12)?.toFloat() ?: 0.12f,
                if (j != null) cfgFromJson(j) else mk(Fonts.idx("font79.otf"), Color.WHITE, Color.WHITE, 4),
                bg = { c, w, h -> decodeScaled(app, bgPath, w, h)?.let { drawCrop(c, it, w, h) } },
                subject = if (hasSub) ({ c, w, h -> decodeScaled(app, subPath, w, h)?.let { drawCrop(c, it, w, h) } }) else null)
        }
    }
}
