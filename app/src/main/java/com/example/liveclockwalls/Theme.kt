package com.example.liveclockwalls

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View

/** App colour themes (Settings -> App theme). */
class Pal(
    val name: String, val dark: Boolean,
    val bg: Int, val panel: Int, val chip: Int, val chipText: Int,
    val sel: Int, val selText: Int, val apply: Int, val card: Int, val text: Int, val sub: Int
)

object Theme {
    private fun c(s: String) = android.graphics.Color.parseColor(s)
    val all: List<Pal> = listOf(
        Pal("Warm Sand (default)", false, c("#F8F2E9"), c("#EFE5D5"), c("#E3D5BF"), c("#4A3C2C"), c("#7B4A2B"), c("#FFFFFF"), c("#1F8A8A"), c("#FCF8F1"), c("#2B2118"), c("#80705E")),
        Pal("Sage Mint", false, c("#EDF3EE"), c("#DFEAE1"), c("#CFDDD2"), c("#38463C"), c("#2E5E4E"), c("#FFFFFF"), c("#E58F3A"), c("#F6FAF7"), c("#1E2A22"), c("#6A7C70")),
        Pal("Lavender Mist", false, c("#EFEFFA"), c("#E2E2F4"), c("#D3D3EC"), c("#3A3A5C"), c("#44418C"), c("#FFFFFF"), c("#E4573D"), c("#F8F8FE"), c("#1F1F38"), c("#6F6F94")),
        Pal("Ocean Breeze", false, c("#EAF3F6"), c("#DAE8EE"), c("#C7DCE5"), c("#2F4753"), c("#1F5F7A"), c("#FFFFFF"), c("#F08A5D"), c("#F5FAFC"), c("#17303B"), c("#628190")),
        Pal("Rose Blush", false, c("#FBEFF0"), c("#F4E0E3"), c("#EACDD2"), c("#5A3A40"), c("#8E3B4E"), c("#FFFFFF"), c("#3E8E7E"), c("#FEF7F8"), c("#301A1F"), c("#8F6A72")),
        Pal("Slate Stone", false, c("#EEF0F2"), c("#E0E4E8"), c("#CED4DA"), c("#3A444D"), c("#3E4C59"), c("#FFFFFF"), c("#D9822B"), c("#F7F8F9"), c("#1D252B"), c("#707B85")),
        Pal("AMOLED Black", true, c("#000000"), c("#0D0D0D"), c("#1E1E1E"), c("#CFCFCF"), c("#E0B873"), c("#000000"), c("#2CB5A0"), c("#161616"), c("#EDEDED"), c("#8A8A8A"))
    )

    fun index(ctx: Context): Int = Prefs.sp(ctx).getInt("theme", 0).coerceIn(0, all.size - 1)
    fun get(ctx: Context): Pal = all[index(ctx)]
    fun set(ctx: Context, i: Int) { Prefs.sp(ctx).edit().putInt("theme", i).apply(); Cloud.schedule(ctx) }

    /** Call first thing in onCreate (before super.onCreate): picks the dark/light base theme. */
    fun setup(a: Activity) {
        a.setTheme(if (get(a).dark) android.R.style.Theme_Material_NoActionBar else android.R.style.Theme_Material_Light_NoActionBar)
    }

    /** Call after setContentView: colours the system bars to match. */
    fun bars(a: Activity) {
        val p = get(a)
        a.window.statusBarColor = p.bg
        a.window.navigationBarColor = p.bg
        var f = a.window.decorView.systemUiVisibility
        f = if (p.dark) f and View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv() else f or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        a.window.decorView.systemUiVisibility = f
    }
}

/** Rounded, full heart: outline when not a favourite, solid red when it is. */
class HeartView(ctx: Context, private val outline: Int, private val fill: Float = 0.62f) : View(ctx) {
    var fav = false
        set(v) { field = v; invalidate() }
    private val path = Path().apply {
        moveTo(12f, 21.35f)
        cubicTo(6.5f, 16.5f, 2f, 12.8f, 2f, 8.5f)
        cubicTo(2f, 5.4f, 4.4f, 3f, 7.5f, 3f)
        cubicTo(9.2f, 3f, 10.9f, 3.8f, 12f, 5.1f)
        cubicTo(13.1f, 3.8f, 14.8f, 3f, 16.5f, 3f)
        cubicTo(19.6f, 3f, 22f, 5.4f, 22f, 8.5f)
        cubicTo(22f, 12.8f, 17.5f, 16.5f, 12f, 21.35f)
        close()
    }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeJoin = Paint.Join.ROUND }
    override fun onDraw(c: Canvas) {
        val s = minOf(width, height) / 24f * fill
        c.save()
        c.translate((width - 24f * s) / 2f, (height - 24f * s) / 2f)
        c.scale(s, s)
        p.strokeWidth = if (fav) 1.2f else 1.9f
        p.style = if (fav) Paint.Style.FILL_AND_STROKE else Paint.Style.STROKE
        p.color = if (fav) 0xFFE53935.toInt() else outline
        c.drawPath(path, p)
        c.restore()
    }
}
