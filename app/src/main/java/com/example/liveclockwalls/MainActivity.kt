package com.example.liveclockwalls

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.format.DateFormat
import android.view.Gravity
import android.view.View
import android.widget.*
import java.io.File
import java.io.FileOutputStream

class MainActivity : Activity() {
    private var curCat = "All"
    private var catX = 0
    private var pendingDir: File? = null
    private val REQ_BG = 11
    private val REQ_FG = 12

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        Theme.setup(this)
        super.onCreate(savedInstanceState)
        Fonts.init(this)
    }

    override fun onResume() {
        super.onResume()
        build()
    }

    private fun roundBg(color: Int, r: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(r).toFloat()
    }

    private fun build() {
        val P = Theme.get(this)
        val walls = Walls.all(this)
        val is24 = DateFormat.is24HourFormat(this)
        val pad = dp(12)
        val margin = dp(4)
        val colW = (resources.displayMetrics.widthPixels - 2 * pad - 4 * margin) / 2

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            setBackgroundColor(P.bg)
        }

        // header
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        header.addView(TextView(this).apply {
            text = "Clocked"; textSize = 24f; setTextColor(P.text)
            setPadding(margin, dp(8), margin, dp(8))
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(TextView(this).apply {
            text = "Store"; textSize = 14f; setTextColor(P.chipText)
            setPadding(dp(14), dp(8), dp(14), dp(8)); background = roundBg(P.chip, 20)
            setOnClickListener { startActivity(Intent(this@MainActivity, StoreActivity::class.java)) }
        }, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(10) })
        header.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_settings)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(0, 0, 0, 0)
            setOnClickListener { startActivity(Intent(this@MainActivity, SettingsActivity::class.java)) }
        }, LinearLayout.LayoutParams(dp(30), dp(30)).apply { marginEnd = dp(10) })
        header.addView(TextView(this).apply {
            text = "+ My photo"; textSize = 14f; setTextColor(P.selText)
            setPadding(dp(14), dp(8), dp(14), dp(8)); background = roundBg(P.sel, 20)
            setOnClickListener { pickImage(REQ_BG) }
        })
        root.addView(header)

        // categories
        val cats = listOf("All", "Favs") + walls.map { it.cat }.distinct()
        val catScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val catRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(6), 0, dp(6)) }
        cats.forEach { cat ->
            val on = cat == curCat
            val chipBg = roundBg(if (on) P.sel else P.chip, 18)
            val lp = LinearLayout.LayoutParams(-2, -2).apply { setMargins(margin, 0, margin, 0) }
            if (cat == "Favs") {
                catRow.addView(FrameLayout(this).apply {
                    background = chipBg
                    addView(HeartView(this@MainActivity, P.text, 0.85f).apply { fav = true }, FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER))
                    setOnClickListener { curCat = cat; catX = catScroll.scrollX; build() }
                }, LinearLayout.LayoutParams(dp(52), dp(36)).apply { setMargins(margin, 0, margin, 0) })
            } else {
                catRow.addView(TextView(this).apply {
                    text = cat; textSize = 14f
                    setTextColor(if (on) P.selText else P.chipText)
                    background = chipBg
                    setPadding(dp(16), dp(8), dp(16), dp(8))
                    setOnClickListener { curCat = cat; catX = catScroll.scrollX; build() }
                }, lp)
            }
        }
        catScroll.addView(catRow)
        root.addView(catScroll)
        catScroll.post { catScroll.scrollTo(catX, 0) }

        // grid
        val shown = walls.filter {
            when (curCat) {
                "All" -> true
                "Favs" -> Prefs.isFav(this, it.id)
                else -> it.cat == curCat
            }
        }
        if (shown.isEmpty()) {
            root.addView(TextView(this).apply {
                setTextColor(P.sub)
                text = if (curCat == "Mine") "Tap \"+ My photo\" to add your own wallpaper." else "Nothing here yet."
                setPadding(margin, dp(24), margin, dp(24))
            })
        }
        Thumbs.gen++
        val myGen = Thumbs.gen
        val grid = GridLayout(this).apply { columnCount = 2 }
        shown.forEach { wall ->
            val th = (270 * Screen.ratio(this@MainActivity)).toInt()
            val tcfg = Prefs.loadCfg(this, wall)
            val tkey = Thumbs.key(wall, tcfg, is24)
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = GridLayout.LayoutParams().apply { width = colW; setMargins(margin, margin, margin, margin) }
            }
            cell.addView(ImageView(this).apply {
                setBackgroundColor(P.card)
                tag = tkey
                val hit = Thumbs.cached(tkey)
                if (hit != null) setImageBitmap(hit)
                else Thumbs.load(tkey, wall, tcfg, is24, 270, th, myGen) { b -> if (tag == tkey) setImageBitmap(b) }
                scaleType = ImageView.ScaleType.FIT_XY
                layoutParams = LinearLayout.LayoutParams(colW, (colW * Screen.ratio(this@MainActivity)).toInt())
                setOnClickListener {
                    startActivity(Intent(this@MainActivity, EditorActivity::class.java).putExtra("id", wall.id))
                }
                if (wall.own) setOnLongClickListener { confirmDelete(wall); true }
            })
            cell.addView(TextView(this).apply {
                val fav = Prefs.isFav(this@MainActivity, wall.id)
                val sp = android.text.SpannableString((if (fav) "\u2665 " else "") + wall.name)
                if (fav) sp.setSpan(android.text.style.ForegroundColorSpan(0xFFE53935.toInt()), 0, 1, 0)
                text = sp; setTextColor(P.text)
                gravity = Gravity.CENTER; setPadding(0, margin, 0, margin)
            })
            grid.addView(cell)
        }
        root.addView(grid)
        setContentView(ScrollView(this).apply { setBackgroundColor(P.bg); addView(root) })
        Theme.bars(this)
    }

    private fun confirmDelete(wall: Wall) {
        AlertDialog.Builder(this).setTitle("Delete " + wall.name + "?")
            .setPositiveButton("Delete") { _, _ ->
                wall.dir?.deleteRecursively()
                Walls.invalidate()
                build()
            }
            .setNegativeButton("Cancel", null).show()
    }

    /** ML Kit subject segmentation (model comes from Google Play services). Saves subject.png next to bg.jpg. */
    private fun autoCutout(dir: File, src: Bitmap) {
        Toast.makeText(this, "Cutting out the subject\u2026", Toast.LENGTH_LONG).show()
        fun done(msg: String) {
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
            Walls.invalidate(); curCat = "Mine"; build()
        }
        try {
            val longSide = maxOf(src.width, src.height)
            val sc = if (longSide > 1600) 1600f / longSide else 1f
            val input = if (sc < 1f) Bitmap.createScaledBitmap(src, (src.width * sc).toInt(), (src.height * sc).toInt(), true) else src
            val seg = com.google.mlkit.vision.segmentation.subject.SubjectSegmentation.getClient(
                com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions.Builder().enableForegroundBitmap().build())
            seg.process(com.google.mlkit.vision.common.InputImage.fromBitmap(input, 0))
                .addOnSuccessListener { res ->
                    val fg = res.foregroundBitmap
                    if (fg == null) { done("No clear subject found. Wallpaper added without depth."); seg.close(); return@addOnSuccessListener }
                    Thread {
                        val ok = try {
                            FileOutputStream(File(dir, "subject.png")).use { fg.compress(Bitmap.CompressFormat.PNG, 100, it) }
                            true
                        } catch (e: Throwable) { false }
                        runOnUiThread { done(if (ok) "Depth effect added" else "Couldn't save the cut-out"); seg.close() }
                    }.start()
                }
                .addOnFailureListener {
                    done("Auto cut-out isn't available right now (it needs Google Play services and internet the first time). You can try again later or choose a PNG.")
                    seg.close()
                }
        } catch (e: Throwable) {
            done("Auto cut-out isn't available on this phone.")
        }
    }

    private fun pickImage(req: Int) {
        val i = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        startActivityForResult(i, req)
    }

    private fun decodeUri(uri: Uri, maxSide: Int): Bitmap? {
        return try {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
            var s = 1
            while (maxOf(o.outWidth, o.outHeight) / s > maxSide) s *= 2
            val o2 = BitmapFactory.Options().apply { inSampleSize = s }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o2) }
        } catch (e: Exception) {
            null
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data
        if (resultCode != RESULT_OK || uri == null) return
        if (requestCode == REQ_BG) {
            val bmp = decodeUri(uri, 2000)
            if (bmp == null) { Toast.makeText(this, "Could not open that image", Toast.LENGTH_SHORT).show(); return }
            val dir = File(File(filesDir, "mine"), System.currentTimeMillis().toString())
            dir.mkdirs()
            FileOutputStream(File(dir, "bg.jpg")).use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            pendingDir = dir
            Walls.invalidate()
            AlertDialog.Builder(this)
                .setTitle("Depth effect (optional)")
                .setMessage("Put the clock BEHIND your subject. \"Auto cut-out\" finds the subject for you on this phone. Or choose your own transparent PNG of the same photo.")
                .setPositiveButton("Auto cut-out") { _, _ -> autoCutout(dir, bmp) }
                .setNeutralButton("Choose PNG") { _, _ -> pickImage(REQ_FG) }
                .setNegativeButton("Skip") { _, _ -> curCat = "Mine"; build() }
                .setCancelable(false)
                .show()
        } else if (requestCode == REQ_FG) {
            val dir = pendingDir
            val bmp = decodeUri(uri, 2000)
            if (dir != null && bmp != null) {
                FileOutputStream(File(dir, "subject.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                Walls.invalidate()
            }
            curCat = "Mine"
            build()
        }
    }
}
