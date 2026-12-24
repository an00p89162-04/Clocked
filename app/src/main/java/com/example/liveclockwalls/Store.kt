package com.example.liveclockwalls

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/** Wallpaper store: a catalog.json on any web host, wallpapers downloaded on demand into filesDir/dl. */
object Store {
    const val DEFAULT_URL = "https://raw.githubusercontent.com/an00p89162-04/clocked-store/main/catalog.json"
    const val K_URL = "store_url"

    class Item(val dir: String, val name: String, val cat: String, val kb: Int, val hasSub: Boolean, val base: String)

    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newFixedThreadPool(3)
    private val thumbs = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun url(c: Context): String = Prefs.sp(c).getString(K_URL, null)?.trim()?.ifEmpty { null } ?: DEFAULT_URL
    fun setUrl(c: Context, u: String) { Prefs.sp(c).edit().putString(K_URL, u.trim()).apply() }

    private fun dlDir(c: Context) = File(c.filesDir, "dl")
    fun installed(c: Context, dir: String) = File(dlDir(c), "$dir/bg.webp").exists()
    fun remove(c: Context, dir: String) { File(dlDir(c), dir).deleteRecursively(); Walls.invalidate() }

    private fun get(u: String): ByteArray {
        val cn = URL(u).openConnection() as HttpURLConnection
        cn.connectTimeout = 15000; cn.readTimeout = 30000
        try {
            if (cn.responseCode != 200) throw RuntimeException("HTTP " + cn.responseCode)
            return cn.inputStream.use { it.readBytes() }
        } finally { cn.disconnect() }
    }

    fun loadCatalog(c: Context, ok: (List<Item>) -> Unit, fail: (String) -> Unit) {
        io.execute {
            try {
                val cat = url(c)
                val j = JSONObject(String(get(cat), Charsets.UTF_8))
                var base = j.optString("base", "wallpapers/")
                if (!base.startsWith("http")) base = cat.substringBeforeLast('/') + "/" + base
                if (!base.endsWith("/")) base += "/"
                val arr = j.getJSONArray("walls")
                val list = (0 until arr.length()).map {
                    val o = arr.getJSONObject(it)
                    Item(o.getString("dir"), o.optString("name", o.getString("dir").replace('_', ' ')),
                        o.optString("cat", "Extra"), o.optInt("kb", 0), o.optBoolean("sub", false), base)
                }
                main.post { ok(list) }
            } catch (e: Throwable) {
                main.post { fail(e.message ?: e.javaClass.simpleName) }
            }
        }
    }

    fun loadThumb(it: Item, done: (Bitmap) -> Unit) {
        val key = it.base + it.dir
        thumbs.get(key)?.let { done(it); return }
        io.execute {
            try {
                val b = get(it.base + it.dir + "/thumb.webp").let { d -> BitmapFactory.decodeByteArray(d, 0, d.size) }
                if (b != null) { thumbs.put(key, b); main.post { done(b) } }
            } catch (e: Throwable) { }
        }
    }

    /** Downloads one wallpaper into a temp folder, then moves it into place so a failed download leaves nothing half-installed. */
    fun download(c: Context, it: Item, ok: () -> Unit, fail: (String) -> Unit) {
        io.execute {
            val tmp = File(c.filesDir, "dl_tmp/${it.dir}")
            try {
                tmp.deleteRecursively(); tmp.mkdirs()
                val names = if (it.hasSub) listOf("config.json", "subject.webp", "bg.webp") else listOf("config.json", "bg.webp")
                for (n in names) File(tmp, n).writeBytes(get(it.base + it.dir + "/" + n))
                val dst = File(dlDir(c), it.dir)
                dst.deleteRecursively(); dlDir(c).mkdirs()
                if (!tmp.renameTo(dst)) throw RuntimeException("Couldn't save")
                Walls.invalidate()
                main.post { ok() }
            } catch (e: Throwable) {
                tmp.deleteRecursively()
                main.post { fail(e.message ?: e.javaClass.simpleName) }
            }
        }
    }
}
