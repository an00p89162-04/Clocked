package com.example.liveclockwalls

import android.app.Activity
import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EditorActivity : Activity() {
    private lateinit var wall: Wall
    private lateinit var cfg: Cfg
    private lateinit var preview: PreviewView
    private lateinit var mainBar: LinearLayout
    private lateinit var subBar: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var heart: HeartView
    private val P by lazy { Theme.get(this) }
    private var mainTab = 0
    private var subTab = 0

    private val BLUE get() = P.sel
    private val LIGHT get() = P.chip
    private val mainNames = listOf("Clock", "Date", "Text", "Effects", "Parallax", "Colorize")

    private fun subNames(m: Int): List<String> = when (m) {
        0 -> listOf("Format", "Typography", "Colors", "Position", "Transform", "Effects")
        1 -> listOf("Format", "Typography", "Colors", "Position", "Transform", "Effects", "Info")
        2 -> listOf("Content", "Typography", "Colors", "Position", "Transform", "Effects")
        3 -> listOf("Type", "Properties", "Appearance")
        4 -> listOf("Clock, Date & Text", "Wallpaper")
        else -> listOf("Adjustment")
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun roundBg(color: Int, r: Float) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(r.toInt()).toFloat()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        Theme.setup(this)
        super.onCreate(savedInstanceState)
        Fonts.init(this)
        wall = Walls.find(this, intent.getStringExtra("id"))
        cfg = Prefs.loadCfg(this, wall)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(P.bg)
        }

        // top bar
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(6), dp(12), dp(6))
        }
        top.addView(TextView(this).apply {
            text = "\u2039"; textSize = 36f; setTextColor(P.text); setPadding(dp(8), 0, dp(12), dp(4))
            setOnClickListener { finish() }
        })
        top.addView(TextView(this).apply {
            text = wall.name; textSize = 20f; setTextColor(P.text); gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(0, -2, 1f))
        heart = HeartView(this, P.text).apply {
            setOnClickListener { Prefs.toggleFav(this@EditorActivity, wall.id); updateHeart() }
        }
        top.addView(heart, LinearLayout.LayoutParams(dp(40), dp(40)).apply { setMargins(dp(4), 0, dp(8), 0) })
        top.addView(TextView(this).apply {
            text = "Apply"; textSize = 16f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            setPadding(dp(22), dp(10), dp(22), dp(10)); background = roundBg(P.apply, 24f)
            setOnClickListener { applyWallpaper() }
        })
        root.addView(top)
        updateHeart()

        // preview
        val ph = (resources.displayMetrics.heightPixels * 0.38f).toInt()
        val pw = (ph / Screen.ratio(this@EditorActivity)).toInt()
        preview = PreviewView(this).apply { this.wall = this@EditorActivity.wall; this.cfg = this@EditorActivity.cfg }
        val holder = FrameLayout(this)
        holder.addView(preview, FrameLayout.LayoutParams(pw, ph, Gravity.CENTER))
        root.addView(holder, LinearLayout.LayoutParams(-1, ph + dp(8)))

        // bottom panel
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(P.panel)
                cornerRadii = floatArrayOf(dp(28).toFloat(), dp(28).toFloat(), dp(28).toFloat(), dp(28).toFloat(), 0f, 0f, 0f, 0f)
            }
            setPadding(dp(10), dp(12), dp(10), 0)
        }
        mainBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val mainScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(mainBar) }
        val mainRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        mainRow.addView(mainScroll, LinearLayout.LayoutParams(0, -2, 1f))
        mainRow.addView(TextView(this).apply {
            text = "\u27F2"; textSize = 26f; setTextColor(P.text); setPadding(dp(14), 0, dp(10), 0)
            setOnClickListener { resetAll() }
        })
        panel.addView(mainRow)
        subBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        panel.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(subBar) },
            LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(8), 0, dp(4)) })
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(4), dp(4), dp(4), dp(40)) }
        panel.addView(ScrollView(this).apply { addView(content) }, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(panel, LinearLayout.LayoutParams(-1, 0, 1f))

        setContentView(root)
        Theme.bars(this)
        showTabs()
    }

    override fun onResume() {
        super.onResume(); preview.startSensors()
        if ((cfg.infoMask and Info.WX) != 0 && Info.updateLocation(this)) Info.refreshNow(this)
    }
    override fun onPause() { super.onPause(); preview.stopSensors() }

    // ---------- actions ----------
    private fun updateHeart() {
        val fav = Prefs.isFav(this, wall.id)
        heart.fav = fav
    }

    private fun changed() {
        Prefs.saveCfg(this, wall, cfg)
        preview.invalidate()
    }

    private fun resetAll() {
        Prefs.resetCfg(this, wall)
        cfg = wall.makeCfg()
        preview.cfg = cfg
        changed()
        showTabs()
    }

    /** Opens the full-screen preview; the Lock / Home / Both choice is made there with "Set wallpaper". */
    private fun applyWallpaper() {
        Prefs.saveCfg(this, wall, cfg)
        startActivity(Intent(this, PreviewActivity::class.java).putExtra("id", wall.id))
    }

    // ---------- tabs ----------
    private fun showTabs() {
        mainBar.removeAllViews()
        mainNames.forEachIndexed { i, n ->
            val on = i == mainTab
            mainBar.addView(TextView(this).apply {
                text = n; textSize = 15f
                setTextColor(if (on) P.selText else P.chipText)
                background = roundBg(if (on) BLUE else LIGHT, 20f)
                setPadding(dp(16), dp(10), dp(16), dp(10))
                setOnClickListener { mainTab = i; subTab = 0; showTabs() }
            }, LinearLayout.LayoutParams(-2, -2).apply { setMargins(dp(3), 0, dp(3), 0) })
        }
        subBar.removeAllViews()
        subNames(mainTab).forEachIndexed { i, n ->
            val on = i == subTab
            subBar.addView(TextView(this).apply {
                text = n; textSize = 15f
                setTextColor(if (on) P.sel else P.sub)
                if (on) setTypeface(typeface, Typeface.BOLD)
                setPadding(dp(14), dp(8), dp(14), dp(8))
                setOnClickListener { subTab = i; showTabs() }
            })
        }
        content.removeAllViews()
        when (mainTab) {
            0, 1, 2 -> layerContent()
            3 -> fxContent()
            4 -> parContent()
            else -> colContent()
        }
    }

    private fun add(v: View) {
        content.addView(v, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(4), 0, dp(4)) })
    }

    // ---------- tab contents ----------
    private fun layerContent() {
        val isClock = mainTab == 0
        val isDate = mainTab == 1
        val isText = mainTab == 2
        val L = if (isClock) cfg.clock else if (isDate) cfg.date else cfg.text
        when (subTab) {
            0 -> {
                if (isText) {
                    add(toggle("Layer Enabled", L.on) { L.on = it; changed() })
                    add(label("Text"))
                    add(EditText(this).apply {
                        setText(L.text); hint = "Type something"
                        background = roundBg(P.card, 12f)
                        setPadding(dp(14), dp(10), dp(14), dp(10))
                        addTextChangedListener(object : TextWatcher {
                            override fun afterTextChanged(s: Editable?) { L.text = s?.toString() ?: ""; changed() }
                            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                        })
                    })
                } else {
                    add(toggle(if (isClock) "Show Clock" else "Show Date", L.on) { L.on = it; changed() })
                    add(label(if (isClock) "Time Format" else "Date Format"))
                    val labels = if (isClock) Opts.CLOCK_FORMATS
                    else Opts.DATE_FORMATS.map { SimpleDateFormat(it, Locale.getDefault()).format(Date()) }
                    add(chips(labels, L.fmt, if (isClock) 4 else 2, null) { L.fmt = it; changed() })
                }
            }
            1 -> {
                add(label("Font"))
                add(fontChips(L.font) { L.font = it; changed() })
                add(slider("Letter spacing", -0.1f, 0.6f, L.spacing) { L.spacing = it; changed() })
                if (!isDate) add(slider("Line spacing", 0.5f, 1.5f, L.lineGap) { L.lineGap = it; changed() })
                if (!isClock) add(toggle("ALL CAPS", L.caps) { L.caps = it; changed() })
            }
            2 -> {
                add(TextView(this).apply {
                    text = "\u2728  Match wallpaper colors"; gravity = Gravity.CENTER; textSize = 15f; setTextColor(P.selText)
                    background = roundBg(BLUE, 16f); setPadding(0, dp(12), 0, dp(12))
                    setOnClickListener {
                        val (main, accent) = ColorMatch.suggest(this@EditorActivity, wall, cfg)
                        if (isClock) { cfg.clock.c1 = main; cfg.clock.c2 = accent; cfg.clock.c3 = main }
                        if (isClock || isDate) {
                            if (isClock) { cfg.date.c1 = main; cfg.date.c2 = main; cfg.date.c3 = main } else { L.c1 = main; L.c2 = main; L.c3 = main }
                        } else { L.c1 = main; L.c2 = main; L.c3 = main }
                        changed(); showTabs()
                        Toast.makeText(this@EditorActivity, "Colors matched to the wallpaper", Toast.LENGTH_SHORT).show()
                    }
                })
                add(colorPicker(if (isClock) "Hours" else "Color", L.c1) {
                    L.c1 = it
                    if (!isClock) { L.c2 = it; L.c3 = it }
                    changed()
                })
                if (isClock) {
                    add(colorPicker("Minutes", L.c2) { L.c2 = it; changed() })
                    add(colorPicker("Seconds", L.c3) { L.c3 = it; changed() })
                }
                add(slider("Opacity", 0f, 1f, L.alpha) { L.alpha = it; changed() })
            }
            3 -> {
                if (isDate) {
                    add(label("Attach to clock"))
                    add(chips(listOf("Free", "Above", "Below", "Left", "Right"), L.anchor, 5, null) { L.anchor = it; changed() })
                    run {
                        add(label("Alignment with clock"))
                        add(chips(listOf("Start", "Center", "End"), L.align + 1, 3, null) { L.align = it - 1; changed() })
                        add(slider("Gap to clock", 0f, 0.1f, L.gap, "%.3f") { L.gap = it; changed() })
                    }
                }
                add(toggle("Show over foreground", L.front) { L.front = it; changed() })
                add(slider("Position X", -1f, 1f, L.dx) { L.dx = it; changed() })
                add(slider("Position Y", -1f, 1f, L.dy) { L.dy = it; changed() })
                add(slider("Scale", 0.3f, 2.5f, L.size) { L.size = it; changed() })
            }
            6 -> infoContent()
            5 -> {
                val parts = if (isClock) listOf("Hours", "Minutes", "Seconds") else listOf(if (isDate) "Date" else "Text")
                parts.forEachIndexed { k, nm ->
                    add(label("$nm - Glow"))
                    add(colorPicker("$nm glow color", L.glowC[k]) { L.glowC[k] = it; changed() })
                    add(slider("$nm glow thickness", 0f, 1f, L.glowS[k]) { L.glowS[k] = it; changed() })
                    add(label("$nm - Stroke"))
                    add(colorPicker("$nm stroke color", L.strokeC[k]) { L.strokeC[k] = it; changed() })
                    add(slider("$nm stroke thickness", 0f, 1f, L.strokeS[k]) { L.strokeS[k] = it; changed() })
                }
            }
            else -> {
                add(slider("Rotation angle", -180f, 180f, L.rot, "%.0f") { L.rot = it; changed() })
                add(slider("Horizontal stretch", 0.3f, 3f, L.stretch) { L.stretch = it; changed() })
                add(slider("Vertical stretch", 0.3f, 3f, L.stretchY) { L.stretchY = it; changed() })
                add(slider("Skew", -0.8f, 0.8f, L.skew) { L.skew = it; changed() })
                add(slider("Perspective (left-right)", -60f, 60f, L.tiltY, "%.0f") { L.tiltY = it; changed() })
                add(slider("Perspective (up-down)", -60f, 60f, L.tiltX, "%.0f") { L.tiltX = it; changed() })
            }
        }
    }

    private fun setInfoBit(bit: Int, on: Boolean) {
        cfg.infoMask = if (on) cfg.infoMask or bit else cfg.infoMask and bit.inv()
        changed()
    }

    private fun infoContent() {
        add(label("Small line under the date"))
        add(toggle("Battery level", (cfg.infoMask and Info.BAT) != 0) { setInfoBit(Info.BAT, it) })
        add(toggle("Next alarm", (cfg.infoMask and Info.ALARM) != 0) { setInfoBit(Info.ALARM, it) })
        add(toggle("Weather", (cfg.infoMask and Info.WX) != 0) { on -> setInfoBit(Info.WX, on); if (on) ensureWeather() })
        add(label("Position"))
        add(chips(listOf("Auto", "Above date", "Below date", "Below clock"), cfg.infoPos, 2, null) { cfg.infoPos = it; changed() })
        add(slider("Info size", 0.4f, 1.5f, cfg.infoSize) { cfg.infoSize = it; changed() })
        add(label("Temperature unit"))
        add(chips(listOf("\u00B0C", "\u00B0F"), if (cfg.infoF) 1 else 0, 2, null) { cfg.infoF = it == 1; changed() })
        add(label("It uses the date font and color. Auto puts it under the clock (or under the date when the date is below the clock). Weather uses your approximate location (asked once) and the free Open-Meteo service, so it needs internet."))
    }

    private fun ensureWeather() {
        if (Info.hasLocationPermission(this)) { fetchWeatherNow() }
        else requestPermissions(arrayOf(android.Manifest.permission.ACCESS_COARSE_LOCATION), 77)
    }

    private fun fetchWeatherNow() {
        if (Info.updateLocation(this)) {
            Info.refreshNow(this) { preview.invalidate() }
        } else {
            Toast.makeText(this, "Couldn't find your location yet. Open a maps app once, then toggle Weather again.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 77) {
            if (grantResults.isNotEmpty() && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) fetchWeatherNow()
            else Toast.makeText(this, "Weather needs location permission", Toast.LENGTH_SHORT).show()
        }
    }

    private fun fxContent() {
        when (subTab) {
            0 -> {
                add(label("Effect Style"))
                add(chips(Opts.FX, cfg.fx, 4, null) { cfg.fx = it; changed() })
            }
            1 -> {
                add(slider("Amount", 10f, 400f, cfg.fxAmount, "%.0f") { cfg.fxAmount = it; changed() })
                add(slider("Speed", 0.2f, 3f, cfg.fxSpeed) { cfg.fxSpeed = it; changed() })
                add(slider("Size", 0.4f, 3f, cfg.fxSize) { cfg.fxSize = it; changed() })
            }
            else -> {
                add(colorPicker("Color", cfg.fxColor) { cfg.fxColor = it; changed() })
                add(slider("Opacity", 0.1f, 1f, cfg.fxAlpha) { cfg.fxAlpha = it; changed() })
            }
        }
    }

    private fun parContent() {
        if (subTab == 0) {
            add(label("Clock & Date 3D Motion"))
            add(toggle("Enable 3D Parallax", cfg.parTextOn) { cfg.parTextOn = it; changed() })
            add(slider("Strength", 0.2f, 2f, cfg.parTextAmt) { cfg.parTextAmt = it; changed() })
        } else {
            add(label("Wallpaper 3D Motion"))
            add(toggle("Enable 3D Parallax", cfg.parWallOn) { cfg.parWallOn = it; changed() })
            add(slider("Strength", 0.2f, 2f, cfg.parWallAmt) { cfg.parWallAmt = it; changed() })
        }
        add(label("Tilt your phone to see the layers move."))
    }

    private fun colContent() {
        add(label("Hue Rotation"))
        add(slider("Hue", 0f, 360f, cfg.hue, "%.0f") { cfg.hue = it; changed() })
        add(slider("Saturation (0 = grayscale)", 0f, 2f, cfg.sat) { cfg.sat = it; changed() })
        add(slider("Brightness", -0.5f, 0.5f, cfg.bright) { cfg.bright = it; changed() })
        add(slider("Contrast", 0.5f, 1.5f, cfg.contrast) { cfg.contrast = it; changed() })
        add(TextView(this).apply {
            text = "Reset colors"; gravity = Gravity.CENTER; textSize = 15f; setTextColor(P.selText)
            background = roundBg(BLUE, 16f); setPadding(0, dp(12), 0, dp(12))
            setOnClickListener { cfg.hue = 0f; cfg.sat = 1f; cfg.bright = 0f; cfg.contrast = 1f; changed(); showTabs() }
        })
    }

    // ---------- UI builders ----------
    private fun label(t: String) = TextView(this).apply {
        text = t; textSize = 13f; setTextColor(P.sub); setPadding(dp(4), dp(10), 0, dp(2))
    }

    private fun toggle(title: String, value: Boolean, onChange: (Boolean) -> Unit): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(10), dp(12), dp(10)); background = roundBg(P.card, 16f)
        }
        row.addView(TextView(this).apply { text = title; textSize = 16f; setTextColor(P.text) },
            LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(Switch(this).apply {
            isChecked = value
            setOnCheckedChangeListener { _, b -> onChange(b) }
        })
        return row
    }

    private fun slider(title: String, lo: Float, hi: Float, value: Float, fmt: String = "%.2f",
                       onChange: (Float) -> Unit): View {
        // One "unit" = the last displayed digit (0.01 for %.2f, 1 for %.0f)
        val dec = fmt.substringAfter('.', "0").takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        var step = 1f
        repeat(dec) { step /= 10f }
        val n = Math.round((hi - lo) / step)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(6), dp(6), dp(6), dp(2))
        }
        val head = TextView(this).apply {
            textSize = 14f; setTextColor(P.text)
        }
        val sb = SeekBar(this)
        sb.max = n
        sb.progress = Math.round((value - lo) / step).coerceIn(0, n)
        // thick track + big round thumb
        // Slim fixed-height track (8dp) centred vertically; the thumb does not control its thickness
        val track = GradientDrawable().apply { setColor(P.chip); cornerRadius = dp(4).toFloat() }
        val prog = GradientDrawable().apply { setColor(P.sel); cornerRadius = dp(4).toFloat() }
        val layers = android.graphics.drawable.LayerDrawable(arrayOf(
            track, android.graphics.drawable.ClipDrawable(prog, Gravity.START, android.graphics.drawable.ClipDrawable.HORIZONTAL)))
        layers.setId(0, android.R.id.background); layers.setId(1, android.R.id.progress)
        for (i in 0..1) { layers.setLayerGravity(i, Gravity.CENTER_VERTICAL); layers.setLayerHeight(i, dp(8)) }
        sb.progressDrawable = layers
        sb.splitTrack = false
        sb.thumb = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(P.sel); setSize(dp(24), dp(24)) }
        sb.thumbOffset = 0
        sb.setPadding(dp(14), dp(10), dp(14), dp(10))
        fun valueAt(p: Int) = lo + p * step
        fun showHead(p: Int) { head.text = title + ": " + String.format(Locale.US, fmt, valueAt(p)) }
        showHead(sb.progress)
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                showHead(p)
                if (fromUser) onChange(valueAt(p))
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        fun nudge(d: Int) {
            val p = (sb.progress + d).coerceIn(0, n)
            if (p == sb.progress) return
            sb.progress = p
            showHead(p)
            onChange(valueAt(p))
        }
        fun stepBtn(t: String, d: Int) = TextView(this).apply {
            text = t; textSize = 17f; gravity = Gravity.CENTER
            setTextColor(P.selText); background = roundBg(BLUE, 16f)
            setOnClickListener { nudge(d) }
        }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        row.addView(stepBtn("\u2212", -1), LinearLayout.LayoutParams(dp(30), dp(30)))
        row.addView(sb, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(stepBtn("+", 1), LinearLayout.LayoutParams(dp(30), dp(30)))
        box.addView(head)
        box.addView(row)
        return box
    }

    private fun chips(labels: List<String>, selected: Int, cols: Int, tf: ((Int) -> Typeface)?,
                      onPick: (Int) -> Unit): View {
        val grid = GridLayout(this).apply { columnCount = cols }
        val btns = ArrayList<TextView>()
        var sel = selected
        fun style() {
            btns.forEachIndexed { i, b ->
                val on = i == sel
                b.background = roundBg(if (on) BLUE else LIGHT, 14f)
                b.setTextColor(if (on) P.selText else P.chipText)
            }
        }
        labels.forEachIndexed { i, s ->
            val b = TextView(this).apply {
                text = s; gravity = Gravity.CENTER; textSize = 15f
                setPadding(dp(6), dp(14), dp(6), dp(14))
                if (tf != null) typeface = tf(i)
                layoutParams = GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED, 1f),
                    GridLayout.spec(GridLayout.UNDEFINED, 1f)).apply {
                    width = 0
                    setMargins(dp(4), dp(4), dp(4), dp(4))
                }
                setOnClickListener { sel = i; style(); onPick(i) }
            }
            btns.add(b)
            grid.addView(b)
        }
        style()
        return grid
    }

    /** Font grid: each chip shows a live "05:29" sample in that font (many are digit-only) and its name below. */
    private fun fontChips(selected: Int, onPick: (Int) -> Unit): View {
        val grid = GridLayout(this).apply { columnCount = 2 }
        val cells = ArrayList<LinearLayout>()
        var sel = selected
        fun style() {
            cells.forEachIndexed { i, c ->
                val on = i == sel
                c.background = roundBg(if (on) BLUE else LIGHT, 14f)
                (c.getChildAt(0) as TextView).setTextColor(if (on) P.selText else P.chipText)
                (c.getChildAt(1) as TextView).setTextColor(if (on) P.selText else P.sub)
            }
        }
        Fonts.names.forEachIndexed { i, nm ->
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                setPadding(dp(6), dp(10), dp(6), dp(8))
                layoutParams = GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED, 1f),
                    GridLayout.spec(GridLayout.UNDEFINED, 1f)).apply {
                    width = 0
                    setMargins(dp(4), dp(4), dp(4), dp(4))
                }
                setOnClickListener { sel = i; style(); onPick(i) }
            }
            cell.addView(TextView(this).apply {
                text = "05:29"; typeface = Fonts.get(i); textSize = 26f; gravity = Gravity.CENTER
                setSingleLine(true); includeFontPadding = false
            })
            cell.addView(TextView(this).apply {
                text = nm; textSize = 11f; gravity = Gravity.CENTER
                setSingleLine(true); ellipsize = TextUtils.TruncateAt.END
            })
            cells.add(cell)
            grid.addView(cell)
        }
        style()
        return grid
    }

    private fun colorPicker(title: String, value: Int, onPick: (Int) -> Unit): View {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(4), dp(8), dp(4), dp(4)) }
        box.addView(label(title))
        var cur = value
        val hex = EditText(this)
        hex.setText(String.format(Locale.US, "#%06X", cur and 0xFFFFFF))
        hex.textSize = 14f
        hex.setSingleLine()
        val dots = ArrayList<View>()
        fun ring() {
            dots.forEachIndexed { i, d ->
                val sel = Opts.PALETTE[i] == cur
                (d.background as GradientDrawable).setStroke(dp(if (sel) 3 else 1), if (sel) BLUE else 0x33000000)
            }
        }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        Opts.PALETTE.forEachIndexed { i, col ->
            val d = View(this)
            d.background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(col) }
            d.setOnClickListener {
                cur = col
                hex.setText(String.format(Locale.US, "#%06X", col and 0xFFFFFF))
                ring()
                onPick(col)
            }
            dots.add(d)
            row.addView(d, LinearLayout.LayoutParams(dp(38), dp(38)).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
        }
        ring()
        box.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(row) })
        hex.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val t = s?.toString() ?: return
                if (t.length == 7 && t[0] == '#') {
                    try {
                        val col = Color.parseColor(t)
                        cur = col
                        ring()
                        onPick(col)
                    } catch (e: Exception) { }
                }
            }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        box.addView(hex)
        return box
    }
}
