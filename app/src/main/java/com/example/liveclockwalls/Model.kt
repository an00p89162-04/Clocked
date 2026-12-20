package com.example.liveclockwalls

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import org.json.JSONObject

object Opts {
    val CLOCK_FORMATS = listOf(
        "hhmm", "hh mm", "hh:mm", "hh.mm",
        "hh\nmm", "hh\nmm\nss", "hh mm ss", "hhmmss",
        "hh:mm:ss", "hh.mm.ss", "hh\nmm ss", "hh:mm\nss"
    )
    val DATE_FORMATS = listOf(
        "dd MMM yyyy", "MMM dd, yyyy", "yyyy-MM-dd", "dd/MM/yyyy",
        "dd.MM.yyyy", "EEEE, MMM dd", "EEE dd MMM", "MMMM dd", "dd MMMM", "EEEE"
    )
    val FX = listOf("None", "Rain", "Snow", "Sakura")
    val PALETTE = intArrayOf(
        0xFFFFFFFF.toInt(), 0xFF000000.toInt(), 0xFFE53935.toInt(), 0xFFFF7043.toInt(),
        0xFFFFB300.toInt(), 0xFFFFEE58.toInt(), 0xFF9CCC65.toInt(), 0xFF2E7D32.toInt(),
        0xFF26C6DA.toInt(), 0xFF1E88E5.toInt(), 0xFF3949AB.toInt(), 0xFF8E24AA.toInt(),
        0xFFEC407A.toInt(), 0xFFF8BBD0.toInt(), 0xFFBDBDBD.toInt(), 0xFF6D4C41.toInt()
    )
}

object Fonts {
    val files = listOf(
        "BebasNeue-Regular.ttf", "Anton-Regular.ttf", "Staatliches-Regular.ttf", "Bungee-Regular.ttf",
        "Creepster-Regular.ttf", "Nosifer-Regular.ttf", "BlackOpsOne-Regular.ttf", "Monoton-Regular.ttf",
        "PressStart2P-Regular.ttf", "PermanentMarker-Regular.ttf", "SpecialElite-Regular.ttf", "Pacifico-Regular.ttf",
        "Bangers-Regular.ttf", "Righteous-Regular.ttf", "RubikDirt-Regular.ttf", "RubikGlitch-Regular.ttf",
        "RussoOne-Regular.ttf", "AbrilFatface-Regular.ttf", "FasterOne-Regular.ttf", "Audiowide-Regular.ttf",
        "MetalMania-Regular.ttf", "RubikWetPaint-Regular.ttf", "BowlbyOneSC-Regular.ttf"
    )
    val names = listOf(
        "Bebas Neue", "Anton", "Staatliches", "Bungee",
        "Creepster", "Nosifer", "Black Ops", "Monoton",
        "Pixel", "Marker", "Typewriter", "Pacifico",
        "Bangers", "Righteous", "Rubik Dirt", "Glitch",
        "Russo One", "Abril Fatface", "Faster One", "Audiowide",
        "Metal Mania", "Wet Paint", "Bowlby"
    )
    private val cache = HashMap<Int, Typeface>()
    private var appCtx: Context? = null

    fun init(c: Context) { appCtx = c.applicationContext }

    fun get(index: Int): Typeface {
        val i = index.coerceIn(0, files.size - 1)
        return cache.getOrPut(i) {
            try {
                Typeface.createFromAsset(appCtx!!.assets, "fonts/" + files[i])
            } catch (e: Exception) {
                Typeface.DEFAULT_BOLD
            }
        }
    }
}

private fun JSONObject.f(k: String, d: Float): Float = optDouble(k, d.toDouble()).toFloat()

class TextLayer(
    var on: Boolean = true,
    var font: Int = 0,
    var size: Float = 1f,
    var spacing: Float = 0f,
    var lineGap: Float = 1f,
    var c1: Int = Color.WHITE,
    var c2: Int = Color.WHITE,
    var c3: Int = Color.WHITE,
    var alpha: Float = 1f,
    var dx: Float = 0f,
    var dy: Float = 0f,
    var rot: Float = 0f,
    var fmt: Int = 0,
    var text: String = "",
    var caps: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("on", on); put("font", font); put("size", size.toDouble()); put("spacing", spacing.toDouble())
        put("lineGap", lineGap.toDouble()); put("c1", c1); put("c2", c2); put("c3", c3)
        put("alpha", alpha.toDouble()); put("dx", dx.toDouble()); put("dy", dy.toDouble())
        put("rot", rot.toDouble()); put("fmt", fmt); put("text", text); put("caps", caps)
    }

    fun load(j: JSONObject) {
        on = j.optBoolean("on", on); font = j.optInt("font", font); size = j.f("size", size)
        spacing = j.f("spacing", spacing); lineGap = j.f("lineGap", lineGap)
        c1 = j.optInt("c1", c1); c2 = j.optInt("c2", c2); c3 = j.optInt("c3", c3)
        alpha = j.f("alpha", alpha); dx = j.f("dx", dx); dy = j.f("dy", dy); rot = j.f("rot", rot)
        fmt = j.optInt("fmt", fmt); text = j.optString("text", text); caps = j.optBoolean("caps", caps)
    }
}

class Cfg {
    var clock = TextLayer(fmt = 4)
    var date = TextLayer(fmt = 0, caps = true)
    var text = TextLayer(on = false, text = "Your text", fmt = 0)

    var fx = 0
    var fxAmount = 80f
    var fxSpeed = 1f
    var fxSize = 1f
    var fxColor = Color.WHITE
    var fxAlpha = 0.8f

    var parTextOn = false
    var parTextAmt = 1f
    var parWallOn = false
    var parWallAmt = 1f

    var hue = 0f
    var sat = 1f
    var bright = 0f
    var contrast = 1f

    fun toJson(): JSONObject = JSONObject().apply {
        put("clock", clock.toJson()); put("date", date.toJson()); put("text", text.toJson())
        put("fx", fx); put("fxAmount", fxAmount.toDouble()); put("fxSpeed", fxSpeed.toDouble())
        put("fxSize", fxSize.toDouble()); put("fxColor", fxColor); put("fxAlpha", fxAlpha.toDouble())
        put("parTextOn", parTextOn); put("parTextAmt", parTextAmt.toDouble())
        put("parWallOn", parWallOn); put("parWallAmt", parWallAmt.toDouble())
        put("hue", hue.toDouble()); put("sat", sat.toDouble())
        put("bright", bright.toDouble()); put("contrast", contrast.toDouble())
    }

    fun load(j: JSONObject) {
        j.optJSONObject("clock")?.let { clock.load(it) }
        j.optJSONObject("date")?.let { date.load(it) }
        j.optJSONObject("text")?.let { text.load(it) }
        fx = j.optInt("fx", fx); fxAmount = j.f("fxAmount", fxAmount); fxSpeed = j.f("fxSpeed", fxSpeed)
        fxSize = j.f("fxSize", fxSize); fxColor = j.optInt("fxColor", fxColor); fxAlpha = j.f("fxAlpha", fxAlpha)
        parTextOn = j.optBoolean("parTextOn", parTextOn); parTextAmt = j.f("parTextAmt", parTextAmt)
        parWallOn = j.optBoolean("parWallOn", parWallOn); parWallAmt = j.f("parWallAmt", parWallAmt)
        hue = j.f("hue", hue); sat = j.f("sat", sat); bright = j.f("bright", bright); contrast = j.f("contrast", contrast)
    }

    fun hasSeconds(): Boolean =
        clock.on && Opts.CLOCK_FORMATS[clock.fmt.coerceIn(0, Opts.CLOCK_FORMATS.size - 1)].contains('s')
}

object Prefs {
    fun sp(c: Context): SharedPreferences = c.getSharedPreferences("prefs", Context.MODE_PRIVATE)

    fun loadCfg(c: Context, w: Wall): Cfg {
        val cfg = w.makeCfg()
        val s = sp(c).getString("cfg_" + w.id, null)
        if (s != null) {
            try { cfg.load(JSONObject(s)) } catch (e: Exception) { }
        }
        return cfg
    }

    fun saveCfg(c: Context, w: Wall, cfg: Cfg) {
        sp(c).edit().putString("cfg_" + w.id, cfg.toJson().toString()).apply()
    }

    fun resetCfg(c: Context, w: Wall) {
        sp(c).edit().remove("cfg_" + w.id).apply()
    }

    fun isFav(c: Context, id: String): Boolean =
        (sp(c).getStringSet("favs", emptySet()) ?: emptySet()).contains(id)

    fun toggleFav(c: Context, id: String): Boolean {
        val set = HashSet<String>(sp(c).getStringSet("favs", emptySet()) ?: emptySet())
        val now = if (set.contains(id)) { set.remove(id); false } else { set.add(id); true }
        sp(c).edit().putStringSet("favs", set).apply()
        return now
    }
}
