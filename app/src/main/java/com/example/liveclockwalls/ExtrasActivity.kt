package com.example.liveclockwalls

import android.app.Activity
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** One screen, several pages: power, aod (always-on clock), gesture, widget, backup. */
class ExtrasActivity : Activity() {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private val P by lazy { Theme.get(this) }
    private val sp by lazy { Prefs.sp(this) }
    private var page = "power"
    private lateinit var root: LinearLayout

    private companion object { const val REQ_SAVE = 101; const val REQ_OPEN = 102 }

    override fun onCreate(savedInstanceState: Bundle?) {
        Theme.setup(this)
        super.onCreate(savedInstanceState)
        page = intent.getStringExtra("page") ?: "power"
        Fonts.init(this)
        build()
    }

    private fun rb(color: Int, r: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(r).toFloat() }

    private fun build() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(8), dp(12), dp(24)); setBackgroundColor(P.bg)
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(TextView(this).apply {
            text = "\u2039"; textSize = 36f; setTextColor(P.text); setPadding(dp(8), 0, dp(12), dp(4))
            setOnClickListener { finish() }
        })
        top.addView(TextView(this).apply {
            text = when (page) {
                "power" -> "Battery & performance"; "aod" -> "Always-on clock"; "gesture" -> "Gestures"
                "widget" -> "Home screen widget"; else -> "Backup & restore"
            }
            textSize = 20f; setTextColor(P.text); gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(View(this), LinearLayout.LayoutParams(dp(44), dp(1)))
        root.addView(top)
        when (page) {
            "power" -> power(); "aod" -> aod(); "gesture" -> gesture(); "widget" -> widget(); else -> backup()
        }
        setContentView(ScrollView(this).apply { setBackgroundColor(P.bg); addView(root) })
        Theme.bars(this)
    }

    // ---------- small helpers ----------
    private fun label(t: String) = root.addView(TextView(this).apply {
        text = t; textSize = 14f; setTextColor(P.text); setPadding(dp(4), dp(18), 0, dp(6))
    })

    private fun note(t: String) = root.addView(TextView(this).apply {
        text = t; textSize = 13f; setTextColor(P.sub); setPadding(dp(4), dp(10), dp(4), 0)
    })

    private fun chips(names: List<String>, sel: Int, pick: (Int) -> Unit) {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        names.forEachIndexed { i, n ->
            row.addView(TextView(this).apply {
                text = n; textSize = 13f; gravity = Gravity.CENTER
                setTextColor(if (i == sel) P.selText else P.chipText)
                background = rb(if (i == sel) P.sel else P.chip, 18)
                setPadding(dp(6), dp(10), dp(6), dp(10))
                setOnClickListener { pick(i); build() }
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        }
        root.addView(row)
    }

    private fun toggle(title: String, key: String, def: Boolean, after: (() -> Unit)? = null) {
        root.addView(Switch(this).apply {
            text = title; textSize = 15f; setTextColor(P.text); isChecked = sp.getBoolean(key, def)
            setPadding(dp(4), dp(12), dp(4), dp(12))
            setOnCheckedChangeListener { _, v -> sp.edit().putBoolean(key, v).apply(); after?.invoke() }
        })
    }

    private fun button(t: String, onClick: () -> Unit) {
        root.addView(TextView(this).apply {
            text = t; textSize = 15f; gravity = Gravity.CENTER; setTextColor(P.selText)
            background = rb(P.sel, 22); setPadding(dp(16), dp(14), dp(16), dp(14))
            setOnClickListener { onClick() }
        }, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(12), 0, 0) })
    }

    // ---------- pages ----------
    private fun power() {
        label("Battery saver")
        chips(listOf("Off", "Auto (below 20%)", "Always"), sp.getInt(Saver.K_MODE, 1)) { sp.edit().putInt(Saver.K_MODE, it).apply() }
        note("While the saver is on, wallpaper effects and tilt parallax are switched off, so the wallpaper only redraws once a minute.")
        label("Animation speed")
        chips(listOf("Smooth 30 fps", "Balanced 20 fps", "Light 12 fps"), sp.getInt(Saver.K_FPS, 0)) { sp.edit().putInt(Saver.K_FPS, it).apply() }
        note("Applies to wallpapers that use effects or parallax. Lower speeds use less battery. Changes apply the next time the screen turns on.")
    }

    private fun setDreamEnabled(on: Boolean) {
        try {
            packageManager.setComponentEnabledSetting(android.content.ComponentName(this, ClockDream::class.java),
                if (on) android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED else android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                android.content.pm.PackageManager.DONT_KILL_APP)
        } catch (e: Throwable) { }
    }

    private fun aod() {
        toggle("Always-on clock", ClockDream.K_ON, true) { setDreamEnabled(sp.getBoolean(ClockDream.K_ON, true)); build() }
        if (!sp.getBoolean(ClockDream.K_ON, true)) {
            note("Off. Clocked is hidden from the screen saver list. Turn it on to choose it again.")
            return
        }
        label("Brightness")
        chips(listOf("Very dim", "Dim", "Medium"), sp.getInt(AodView.K_DIM, 1)) { sp.edit().putInt(AodView.K_DIM, it).apply() }
        label("Clock size")
        chips(listOf("Medium", "Large"), sp.getInt(AodView.K_SIZE, 0)) { sp.edit().putInt(AodView.K_SIZE, it).apply() }
        toggle("Show date", AodView.K_DATE, true)
        toggle("Show battery and next alarm", AodView.K_INFO, true)
        button("Choose Clocked as screen saver") {
            try { startActivity(Intent(Settings.ACTION_DREAM_SETTINGS)) }
            catch (e: Exception) { try { startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS)) } catch (e2: Exception) { } }
        }
        note("Pick \"Clocked clock\" in the list and set it to start while charging or on a dock. It uses the font and colours of your current wallpaper, stays dim, and drifts slightly every minute to protect the screen.")
    }

    private fun gesture() {
        label("Double-tap the wallpaper")
        chips(listOf("Off", "Next wallpaper", "Random wallpaper"), sp.getInt("tap_action", 0)) { sp.edit().putInt("tap_action", it).apply() }
        note("Changes the home screen wallpaper, using the \"Pick from\" choice in Auto-change wallpaper. It works where your launcher passes taps to the wallpaper (most do on the home screen). The lock screen usually doesn't pass taps on.")
    }

    private fun widget() {
        label("Layout")
        chips(listOf("Auto", "Stacked", "Side by side"), sp.getInt(ClockWidget.K_STYLE, 0)) {
            sp.edit().putInt(ClockWidget.K_STYLE, it).apply(); ClockWidget.refresh(this)
        }
        label("Background")
        chips(listOf("Clear", "Dark", "Light", "Wallpaper"), sp.getInt(ClockWidget.K_BG, 1)) {
            sp.edit().putInt(ClockWidget.K_BG, it).apply(); ClockWidget.refresh(this)
        }
        toggle("Show date", ClockWidget.K_DATE, true) { ClockWidget.refresh(this) }
        note("Auto picks stacked for square widgets and side by side for wide ones. \"Wallpaper\" shows a miniature of your wallpaper behind the clock, with the cut-out in front for the depth look. Drag the widget's edges on the home screen to resize it: the clock and wallpaper rescale to fit.")
        note("To add it: long-press an empty spot on your home screen, tap Widgets, find Clocked and drag it out. Colours follow the wallpaper you have applied. Android doesn't let widgets use custom fonts, so it uses a clean condensed font.")
    }

    private fun backup() {
        note("Saves your favourites, every wallpaper's settings, auto-change and other options, and your \"+ My photo\" wallpapers into one file.")
        button("Back up to a file") {
            val name = "Clocked-backup-" + SimpleDateFormat("yyyyMMdd", Locale.US).format(Date()) + ".zip"
            startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("application/zip").putExtra(Intent.EXTRA_TITLE, name), REQ_SAVE)
        }
        button("Restore from a file") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), REQ_OPEN)
        }
        note("Restoring adds the saved settings and photos on top of what is on this phone.")
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data ?: return
        if (resultCode != RESULT_OK) return
        if (requestCode == REQ_SAVE) doBackup(uri) else if (requestCode == REQ_OPEN) doRestore(uri)
    }

    private fun say(msg: String) = runOnUiThread { Toast.makeText(this, msg, Toast.LENGTH_LONG).show() }

    private fun doBackup(uri: Uri) {
        Thread {
            val msg = try {
                contentResolver.openOutputStream(uri)!!.use { os ->
                    ZipOutputStream(os).use { z ->
                        val j = JSONObject()
                        for ((k, v) in sp.all) {
                            if (k.startsWith("wx_") || k == "auto_last") continue
                            val o = JSONObject()
                            when (v) {
                                is String -> { o.put("t", "s"); o.put("v", v) }
                                is Int -> { o.put("t", "i"); o.put("v", v) }
                                is Long -> { o.put("t", "l"); o.put("v", v) }
                                is Boolean -> { o.put("t", "b"); o.put("v", v) }
                                is Float -> { o.put("t", "f"); o.put("v", v.toDouble()) }
                                is Set<*> -> { o.put("t", "set"); o.put("v", JSONArray(v.map { it.toString() })) }
                                else -> continue
                            }
                            j.put(k, o)
                        }
                        z.putNextEntry(ZipEntry("prefs.json")); z.write(j.toString().toByteArray()); z.closeEntry()
                        val mine = File(filesDir, "mine"); var n = 0
                        mine.walkTopDown().filter { it.isFile }.forEach { f ->
                            z.putNextEntry(ZipEntry("mine/" + f.relativeTo(mine).path.replace('\\', '/')))
                            f.inputStream().use { it.copyTo(z) }; z.closeEntry(); n++
                        }
                        "Backed up ${j.length()} settings and $n photo files"
                    }
                }
            } catch (e: Throwable) { "Backup failed: " + (e.message ?: e.javaClass.simpleName) }
            say(msg)
        }.start()
    }

    private fun doRestore(uri: Uri) {
        Thread {
            val msg = try {
                var ns = 0; var nf = 0
                val ed = sp.edit(); val mine = File(filesDir, "mine"); mine.mkdirs()
                val base = mine.canonicalPath + File.separator
                contentResolver.openInputStream(uri)!!.use { ins ->
                    ZipInputStream(ins).use { z ->
                        var e = z.nextEntry
                        while (e != null) {
                            val name = e.name
                            if (name == "prefs.json") {
                                val j = JSONObject(String(z.readBytes()))
                                j.keys().forEach { k ->
                                    val o = j.getJSONObject(k)
                                    when (o.getString("t")) {
                                        "s" -> ed.putString(k, o.getString("v"))
                                        "i" -> ed.putInt(k, o.getInt("v"))
                                        "l" -> ed.putLong(k, o.getLong("v"))
                                        "b" -> ed.putBoolean(k, o.getBoolean("v"))
                                        "f" -> ed.putFloat(k, o.getDouble("v").toFloat())
                                        "set" -> { val a = o.getJSONArray("v"); ed.putStringSet(k, (0 until a.length()).map { a.getString(it) }.toSet()) }
                                    }
                                    ns++
                                }
                            } else if (name.startsWith("mine/") && !e.isDirectory) {
                                val f = File(filesDir, name).canonicalFile
                                if (f.path.startsWith(base)) { f.parentFile?.mkdirs(); f.outputStream().use { z.copyTo(it) }; nf++ }
                            }
                            e = z.nextEntry
                        }
                    }
                }
                if (ns == 0 && nf == 0) throw RuntimeException("That file isn't a Clocked backup")
                ed.apply(); Walls.invalidate(); Cloud.schedule(this); ClockWidget.refresh(this)
                "Restored $ns settings and $nf photo files"
            } catch (e: Throwable) { "Restore failed: " + (e.message ?: e.javaClass.simpleName) }
            say(msg)
        }.start()
    }
}
