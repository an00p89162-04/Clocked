package com.example.liveclockwalls

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.os.Handler
import android.os.Looper
import com.google.firebase.auth.FirebaseUser
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** The signed-in Google account's profile picture, cropped to a circle and cached on the phone. */
object Avatar {
    private fun file(c: Context) = File(c.filesDir, "avatar.png")

    fun cached(c: Context): Bitmap? = try { file(c).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) } } catch (e: Throwable) { null }

    fun clear(c: Context) { try { file(c).delete() } catch (e: Throwable) { } }

    /** Fetches the latest picture in the background and calls [done] on the UI thread when it changed. */
    fun refresh(c: Context, user: FirebaseUser?, done: (Bitmap) -> Unit) {
        val url = user?.photoUrl?.toString() ?: return
        val app = c.applicationContext
        Thread {
            try {
                val big = if (url.contains("=s")) url.replace(Regex("=s\\d+(-c)?"), "=s256-c") else url
                val cn = URL(big).openConnection() as HttpURLConnection
                cn.connectTimeout = 10000; cn.readTimeout = 15000
                val src = try { cn.inputStream.use { BitmapFactory.decodeStream(it) } } finally { cn.disconnect() }
                if (src != null) {
                    val round = circle(src, 256)
                    file(app).outputStream().use { round.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    Handler(Looper.getMainLooper()).post { done(round) }
                }
            } catch (e: Throwable) { }
        }.start()
    }

    fun circle(src: Bitmap, size: Int): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawCircle(size / 2f, size / 2f, size / 2f, p)
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        val s = minOf(src.width, src.height)
        val sx = (src.width - s) / 2; val sy = (src.height - s) / 2
        c.drawBitmap(src, android.graphics.Rect(sx, sy, sx + s, sy + s), android.graphics.Rect(0, 0, size, size), p)
        return out
    }
}
