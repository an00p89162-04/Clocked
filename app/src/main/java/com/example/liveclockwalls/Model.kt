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
        "dd.MM.yyyy", "EEEE, MMM dd", "EEE dd MMM", "MMMM dd", "dd MMMM", "EEEE", "dd EEE"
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
    // 240 fonts (file name = id). Wallpapers refer to fonts by file name via idx(), not by position.
    val files = listOf(
        "font1.ttf", "font2.ttf", "font3.ttf", "font4.ttf", "font5.ttf",
        "font6.ttf", "font7.ttf", "font8.ttf", "font9.ttf", "font10.ttf",
        "font11.ttf", "font12.ttf", "font13.ttf", "font14.ttf", "font15.ttf",
        "font16.ttf", "font17.ttf", "font18.ttf", "font19.ttf", "font20.ttf",
        "font21.ttf", "font22.ttf", "font23.ttf", "font24.ttf", "font25.ttf",
        "font26.ttf", "font27.ttf", "font28.ttf", "font29.ttf", "font30.ttf",
        "font31.ttf", "font32.ttf", "font33.ttf", "font34.ttf", "font35.ttf",
        "font36.ttf", "font37.ttf", "font38.ttf", "font39.ttf", "font40.ttf",
        "font41.otf", "font42.ttf", "font43.ttf", "font44.otf", "font45.otf",
        "font46.otf", "font47.otf", "font48.otf", "font49.otf", "font50.otf",
        "font51.otf", "font52.otf", "font53.otf", "font54.otf", "font55.otf",
        "font56.otf", "font57.ttf", "font58.otf", "font59.otf", "font60.otf",
        "font61.ttf", "font62.otf", "font63.otf", "font64.ttf", "font65.ttf",
        "font66.ttf", "font67.ttf", "font68.ttf", "font69.ttf", "font70.otf",
        "font71.ttf", "font72.otf", "font73.otf", "font74.otf", "font75.otf",
        "font76.otf", "font77.ttf", "font78.ttf", "font79.otf", "font80.otf",
        "font81.otf", "font82.otf", "font83.ttf", "font84.ttf", "font85.ttf",
        "font86.otf", "font87.otf", "font88.ttf", "font89.ttf", "font90.ttf",
        "font91.ttf", "font92.ttf", "font93.ttf", "font94.otf", "font95.ttf",
        "font96.ttf", "font97.ttf", "font98.ttf", "font99.otf", "font100.ttf",
        "font101.ttf", "font102.ttf", "font103.otf", "font104.otf", "font105.otf",
        "font106.otf", "font107.ttf", "font108.otf", "font109.otf", "font110.ttf",
        "font111.ttf", "font112.otf", "font113.otf", "font114.otf", "font116.ttf",
        "font117.otf", "font118.ttf", "font119.otf", "font120.otf", "font121.ttf",
        "font122.otf", "font123.otf", "font124.otf", "font125.ttf", "font126.ttf",
        "font127.otf", "font128.ttf", "font129.ttf", "font130.ttf", "font131.ttf",
        "font132.otf", "font133.ttf", "font134.otf", "font135.ttf", "font136.ttf",
        "font137.ttf", "font138.ttf", "font139.otf", "font140.ttf", "font141.ttf",
        "font142.ttf", "font143.otf", "font144.otf", "font145.otf", "font146.otf",
        "font147.otf", "font148.otf", "font149.otf", "font150.otf", "font151.ttf",
        "font152.otf", "font153.otf", "font154.otf", "font155.ttf", "font156.otf",
        "font157.ttf", "font158.ttf", "font159.ttf", "font160.otf", "font161.otf",
        "font162.otf", "font163.otf", "font164.otf", "font165.otf", "font166.otf",
        "font167.ttf", "font168.otf", "font169.otf", "font170.otf", "font171.otf",
        "font172.ttf", "font173.ttf", "font174.otf", "font175.ttf", "font176.ttf",
        "font177.otf", "font178.otf", "font179.ttf", "font180.ttf", "font181.ttf",
        "font182.ttf", "font183.ttf", "font184.ttf", "font185.ttf", "font186.ttf",
        "font187.ttf", "font188.ttf", "font189.ttf", "font190.ttf", "font191.ttf",
        "font192.ttf", "font193.otf", "font194.otf", "font195.otf", "font196.ttf",
        "font197.ttf", "font198.otf", "font199.ttf", "font200.ttf", "font201.otf",
        "font202.ttf", "font203.otf", "font204.otf", "font205.otf", "font206.otf",
        "font207.ttf", "font208.ttf", "font209.ttf", "font210.otf", "font211.ttf",
        "font212.ttf", "font213.ttf", "font214.ttf", "font215.ttf", "font216.ttf",
        "font217.ttf", "font218.ttf", "font219.otf", "font220.otf", "font221.ttf",
        "font222.ttf", "font223.ttf", "font224.ttf", "font225.ttf", "font226.otf",
        "font227.otf", "font228.ttf", "font229.ttf", "font230.otf", "font231.ttf",
        "font232.ttf", "font234.ttf", "font235.ttf", "font236.ttf", "font237.ttf",
        "font238.otf", "font239.otf", "font240.ttf", "font241.ttf", "font242.otf"
    )
    val names = listOf(
        "1 · Appslab1", "2 · AppsLab2", "3 · Appslab3",
        "4 · AppsLab4", "5 · AppsLab5", "6 · AppsLab6",
        "7 · Appslab7", "8 · AppsLab8", "9 · AppsLab9",
        "10 · AppsLab10", "11 · appslab11", "12 · appslab12",
        "13 · appslab13", "14 · appslab14", "15 · AppsLab15",
        "16 · AppsLab16", "17 · AppsLab17", "18 · AppsLab18",
        "19 · L1", "20 · AppsLab20", "21 · AppsLab21",
        "22 · AppsLab22", "23 · AppsLab23", "24 · AppsLab24",
        "25 · AppsLab25", "26 · AppsLab26", "27 · Appslab27",
        "28 · Appslab28", "29 · Appslab29", "30 · Appslab30",
        "31 · Appslab31", "32 · P2", "33 · H1",
        "34 · SamsungSharpSans-Bold", "35 · Homura Regular", "36 · Homura Rounded",
        "37 · Agency FB Bold", "38 · Agency FB", "39 · Humane Bold",
        "40 · Humane Extra Light", "41 · Humane-Regular", "42 · Humane Semi Bold",
        "43 · Humane Thin", "44 · Harlem Brush Regular", "45 · Hexra",
        "46 · Head Capital Bold Grun", "47 · Gobold High Bold", "48 · Gobold High Thin",
        "49 · Gobold", "50 · Gobold Thin", "51 · Goodland Compressed Ex",
        "52 · Goodland Compressed Se", "53 · Goodland Compressed Ul", "54 · Goodland Condensed Med",
        "55 · Goodland Condensed Sem", "56 · Goodland Condensed Ult", "57 · G1",
        "58 · Gaftend Regular", "59 · GiantFont", "60 · Godplan Regular",
        "61 · Grandover", "62 · Griver", "63 · GROTHEN-Regular",
        "64 · Product Sans Bold", "65 · Product Sans Light", "66 · Product Sans",
        "67 · Pure Heart Regular", "68 · 3D Isometric Bold", "69 · against Regular",
        "70 · Aku & Kamu", "71 · Aldrich Regular", "72 · ANDREWELEGANT-Regular",
        "73 · Aria", "74 · ARKEN", "75 · ArtyableRassnam-Regula",
        "76 · BadSuabiaSwing-Regular", "77 · Basyirah Script Regula", "78 · Bauran Slab",
        "79 · Bebas Regular", "80 · Bemtic", "81 · BeTrueToYourSchool-Reg",
        "82 · Beyond Paradise Regula", "83 · Black Ravens Normal", "84 · BlowBrush",
        "85 · Blues Malone", "86 · Bokarms Slab", "87 · Brigold",
        "88 · BROOKLINE-Condensed", "89 · Browellay Synthya Regu", "90 · Brozeri Bold",
        "91 · BStyle-Bold", "92 · BStyle-Regular", "93 · Bubble & Thunder",
        "94 · Buhun Retro Three Regu", "95 · buick rounded", "96 · Bumercoz Font",
        "97 · CHUTEROLK Free Rounded", "98 · CHUTEROLK Free Regular", "99 · CLASHLAB-Regular",
        "100 · Clock BoldSerif Regula", "101 · Clock Stamp Regular", "102 · Clock RetroStripe Regu",
        "103 · Coluna-CondensedBold", "104 · Corshed Regular", "105 · Cream Cake",
        "106 · Crone", "107 · DELIRIUM NCV", "108 · Dunker Regular",
        "109 · Durango Western Eroded", "110 · Edition Regular", "111 · Ericsson GA628",
        "112 · Estrada Regular", "113 · Faniling", "114 · Fika VP Rough",
        "116 · Dark Dominion Condense", "117 · DxSlightFreePersonalUs", "118 · Font22",
        "119 · Forzon Regular", "120 · Inure Regular", "121 · Jengipor",
        "122 · Ketinste", "123 · Kovend Regular", "124 · Leg Hug",
        "125 · London Font", "126 · MAESIEZ", "127 · MAXCOND-Regular",
        "128 · Mega Snake Regular", "129 · Mellida", "130 · Meltdown Phantom Drip ",
        "131 · My Girl Is Retro", "132 · NagitaRegular", "133 · Neon Pixel-7",
        "134 · Norwester", "135 · Nothing Font (5x7) Reg", "136 · OffBit 101 Bold",
        "137 · OffBit Bold", "138 · Orbicular (BRK)", "139 · Orbit",
        "140 · Outfit Bold", "141 · Outfit Regular", "142 · Outfit Thin",
        "143 · Queen of Clubs", "144 · Ravex Regular", "145 · Risalah-Regular",
        "146 · RoadRage", "147 · Rovex-Regular", "148 · Sagista",
        "149 · SamsungSharpSans-Mediu", "150 · Simple Nathalie", "151 · Singo Shadow Regular",
        "152 · Sobates", "153 · Sotice-Regular", "154 · Sportix Regular",
        "155 · SquareFont", "156 · Stay Fair Regular", "157 · SteelfishEb-Regular",
        "158 · SteelfishRg-Regular", "159 · Stencil WW II", "160 · TBJ margin condensed B",
        "161 · TBJ margin condensed E", "162 · TBJ margin condensed S", "163 · TD Stargorod",
        "164 · Thunder-BoldHC", "165 · Thunder-MediumHC", "166 · Thunder-SemiBoldHC",
        "167 · Triester Sans", "168 · UniSans-Bold", "169 · UniSans-Light",
        "170 · UniSans", "171 · Voxel", "172 · Warnok",
        "173 · Watch", "174 · Wishdorm-Regular", "175 · Wolves",
        "176 · Wondera", "177 · ZENTROVAX-Regular", "178 · Zomblo",
        "179 · AppsLab32", "180 · AppsLab33", "181 · AppsLab34",
        "182 · AppsLab35", "183 · AppsLab36", "184 · AppsLab37",
        "185 · AppsLab38", "186 · AppsLab39", "187 · AppsLab40",
        "188 · AppsLab41", "189 · AppsLab42", "190 · AppsLab43",
        "191 · AppsLab44", "192 · AppsLab42-BG", "193 · Goodland Condensed Ext",
        "194 · Gobold Bold", "195 · Gobold Lowplus", "196 · PWScratchedfont",
        "197 · DS-Digital Bold", "198 · Steelfish Bold", "199 · Advanced Dot Digital-7",
        "200 · Berosong Regular", "201 · Black Circuit Demo", "202 · BubbleBath",
        "203 · Cubest Bold", "204 · Cubest Light", "205 · Cubest Medium",
        "206 · DatCub Bold", "207 · DatCub", "208 · DatDot Bold",
        "209 · Death Spirit", "210 · DE FACTOR", "211 · Determination Mono Web",
        "212 · Fontdinerdotcom Sparkl", "213 · Hokjesgeest", "214 · Kenney Rocket Square R",
        "215 · Kenney Rocket Regular", "216 · Kwark", "217 · Megafont Regular",
        "218 · Minecart LCD", "219 · Mostane", "220 · Omaewamo Regular",
        "221 · Origami Mommy", "222 · Origami Mommy Pixellat", "223 · Public Pixel",
        "224 · PWCurvesAndDots", "225 · pxll", "226 · QuinqueFive",
        "227 · Retro Heart You", "228 · Selma Medium", "229 · Serif Dot Digital-7",
        "230 · Shlop-Regular", "231 · Simply Mono", "232 · Steudel Mono Display R",
        "234 · Stuntman", "235 · Stuntman Expanded", "236 · Stuntman Laser",
        "237 · Triple Dot Digital-7", "238 · UltraSquared Solid", "239 · Valdance Demo Regular",
        "240 · Wormbox Rounded", "241 · Wormbox Sharp", "242 · Zakosten"
    )
    fun idx(file: String): Int = files.indexOf(file).let { if (it < 0) 0 else it }
    private val cache = HashMap<Int, Typeface>()
    private var appCtx: Context? = null

    fun init(c: Context) { appCtx = c.applicationContext; Info.appCtx = c.applicationContext; Crash.install(c) }

    @Synchronized fun get(index: Int): Typeface {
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
    var caps: Boolean = false,
    var front: Boolean = false,
    var stretch: Float = 1f,
    var stretchY: Float = 1f,
    var skew: Float = 0f,
    var tiltX: Float = 0f,
    var tiltY: Float = 0f,
    var anchor: Int = 0,      // 0 free, 1 above clock, 2 below, 3 left of clock, 4 right of clock
    var align: Int = 0,       // -1 start, 0 centre, 1 end
    var gap: Float = 0.012f
) {
    // Per part (0 = hours / whole text, 1 = minutes, 2 = seconds): glow and stroke. Thickness 0 = off.
    var glowC = intArrayOf(Color.WHITE, Color.WHITE, Color.WHITE)
    var glowS = floatArrayOf(0f, 0f, 0f)
    var strokeC = intArrayOf(Color.BLACK, Color.BLACK, Color.BLACK)
    var strokeS = floatArrayOf(0f, 0f, 0f)

    fun toJson(): JSONObject = JSONObject().apply {
        put("on", on); put("font", font); put("size", size.toDouble()); put("spacing", spacing.toDouble())
        put("lineGap", lineGap.toDouble()); put("c1", c1); put("c2", c2); put("c3", c3)
        put("alpha", alpha.toDouble()); put("dx", dx.toDouble()); put("dy", dy.toDouble())
        put("rot", rot.toDouble()); put("fmt", fmt); put("text", text); put("caps", caps); put("front", front); put("stretch", stretch.toDouble()); put("stretchY", stretchY.toDouble())
        put("glowC", org.json.JSONArray(glowC.toList())); put("glowS", org.json.JSONArray(glowS.map { it.toDouble() }))
        put("strokeC", org.json.JSONArray(strokeC.toList())); put("strokeS", org.json.JSONArray(strokeS.map { it.toDouble() }))
        put("anchor", anchor); put("align", align); put("gap", gap.toDouble())
        put("skew", skew.toDouble()); put("tiltX", tiltX.toDouble()); put("tiltY", tiltY.toDouble())
    }

    fun load(j: JSONObject) {
        on = j.optBoolean("on", on); font = j.optInt("font", font); size = j.f("size", size)
        spacing = j.f("spacing", spacing); lineGap = j.f("lineGap", lineGap)
        c1 = j.optInt("c1", c1); c2 = j.optInt("c2", c2); c3 = j.optInt("c3", c3)
        alpha = j.f("alpha", alpha); dx = j.f("dx", dx); dy = j.f("dy", dy); rot = j.f("rot", rot)
        fmt = j.optInt("fmt", fmt); text = j.optString("text", text); caps = j.optBoolean("caps", caps); front = j.optBoolean("front", front); stretch = j.f("stretch", stretch); stretchY = j.f("stretchY", stretchY)
        j.optJSONArray("glowC")?.let { for (i in 0..2) glowC[i] = it.optInt(i, glowC[i]) }
        j.optJSONArray("glowS")?.let { for (i in 0..2) glowS[i] = it.optDouble(i, glowS[i].toDouble()).toFloat() }
        j.optJSONArray("strokeC")?.let { for (i in 0..2) strokeC[i] = it.optInt(i, strokeC[i]) }
        j.optJSONArray("strokeS")?.let { for (i in 0..2) strokeS[i] = it.optDouble(i, strokeS[i].toDouble()).toFloat() }
        anchor = j.optInt("anchor", anchor); align = j.optInt("align", align); gap = j.f("gap", gap)
        skew = j.f("skew", skew); tiltX = j.f("tiltX", tiltX); tiltY = j.f("tiltY", tiltY)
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

    // info line under the date: bit 1 battery, 2 next alarm, 4 weather
    var infoMask = 0
    var infoSize = 0.75f
    var infoF = false
    var infoPos = 0          // 0 auto, 1 above date, 2 below date, 3 below clock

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
        put("infoMask", infoMask); put("infoSize", infoSize.toDouble()); put("infoF", infoF); put("infoPos", infoPos)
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
        infoMask = j.optInt("infoMask", infoMask); infoSize = j.f("infoSize", infoSize); infoF = j.optBoolean("infoF", infoF); infoPos = j.optInt("infoPos", infoPos)
        hue = j.f("hue", hue); sat = j.f("sat", sat); bright = j.f("bright", bright); contrast = j.f("contrast", contrast)
    }

    fun hasSeconds(): Boolean =
        clock.on && Opts.CLOCK_FORMATS[clock.fmt.coerceIn(0, Opts.CLOCK_FORMATS.size - 1)].contains('s')
}

object Screen {
    /** Real height/width of the device screen, so previews are cropped exactly like the wallpaper. */
    fun ratio(c: Context): Float {
        val dm = android.util.DisplayMetrics()
        try { (c.getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager).defaultDisplay.getRealMetrics(dm) } catch (e: Exception) { }
        val a = maxOf(dm.widthPixels, dm.heightPixels).toFloat(); val b = minOf(dm.widthPixels, dm.heightPixels).toFloat()
        return if (b > 0f) (a / b).coerceIn(1.5f, 2.6f) else 2.0f
    }
}

object Prefs {
    /** Bump this whenever the built-in styles/fonts change: older saved settings are then dropped
     *  once so the new defaults show up (saved settings store font indices, which would be stale). */
    const val CFG_VER = 9

    fun sp(c: Context): SharedPreferences = c.getSharedPreferences("prefs", Context.MODE_PRIVATE)

    fun loadCfg(c: Context, w: Wall): Cfg {
        val cfg = w.makeCfg()
        val s = sp(c).getString("cfg_" + w.id, null)
        if (s != null && sp(c).getInt("ver_" + w.id, 0) != CFG_VER) {
            sp(c).edit().remove("cfg_" + w.id).apply()   // saved with an older version: use new defaults
        } else if (s != null) {
            try { cfg.load(JSONObject(s)) } catch (e: Exception) { }
        }
        return cfg
    }

    fun saveCfg(c: Context, w: Wall, cfg: Cfg) {
        sp(c).edit().putString("cfg_" + w.id, cfg.toJson().toString()).putInt("ver_" + w.id, CFG_VER).apply()
        Cloud.schedule(c)
        ClockWidget.refresh(c)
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
        Cloud.schedule(c)
        return now
    }
}
