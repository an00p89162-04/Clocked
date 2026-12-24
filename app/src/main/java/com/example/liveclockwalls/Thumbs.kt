package com.example.liveclockwalls

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import java.util.concurrent.Executors

/** Gallery thumbnails: drawn one at a time off the UI thread and cached, so the gallery opens instantly. */
object Thumbs {
    private val cache = object : LruCache<String, Bitmap>(48 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private val ex = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    @Volatile var gen = 0

    fun key(wall: Wall, cfg: Cfg, is24: Boolean): String =
        wall.id + "|" + is24 + "|" + cfg.toJson().toString().hashCode()

    fun cached(key: String): Bitmap? = cache.get(key)

    fun load(key: String, wall: Wall, cfg: Cfg, is24: Boolean, w: Int, h: Int, myGen: Int, done: (Bitmap) -> Unit) {
        ex.execute {
            if (myGen != gen) return@execute          // the gallery was rebuilt meanwhile: skip stale work
            val hit = cache.get(key)
            val bmp = hit ?: try {
                val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                Scene().draw(Canvas(b), w, h, wall, cfg, is24, 0f, 0f)
                cache.put(key, b); b
            } catch (e: Throwable) { null }
            if (bmp != null) main.post { done(bmp) }
        }
    }
}
