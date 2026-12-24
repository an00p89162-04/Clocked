package com.example.liveclockwalls

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The small info line under the date: battery level, next alarm, weather. */
object Info {
    const val BAT = 1
    const val ALARM = 2
    const val WX = 4

    @Volatile var appCtx: Context? = null
    private var cacheKey = ""
    private var cacheAt = 0L
    private var cacheVal = ""
    private var lastTry = 0L
    private val fetching = java.util.concurrent.atomic.AtomicBoolean(false)

    /** Text for the info line (empty when nothing is selected or nothing is available yet). Cached for 5 s. */
    fun text(mask: Int, is24: Boolean, fahrenheit: Boolean): String {
        val ctx = appCtx ?: return ""
        if (mask == 0) return ""
        val key = "$mask|$is24|$fahrenheit"
        val now = System.currentTimeMillis()
        if (key == cacheKey && now - cacheAt < 5000L) return cacheVal
        val parts = ArrayList<String>()
        if ((mask and BAT) != 0) battery(ctx)?.let { parts.add(it) }
        if ((mask and ALARM) != 0) alarm(ctx, is24)?.let { parts.add(it) }
        if ((mask and WX) != 0) weather(ctx, fahrenheit)?.let { parts.add(it) }
        cacheKey = key; cacheAt = now
        cacheVal = parts.joinToString("  \u00B7  ")
        return cacheVal
    }

    private fun battery(ctx: Context): String? {
        val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        if (level < 0 || scale <= 0) return null
        val pct = level * 100 / scale
        val st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val chg = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
        return if (chg) "$pct% charging" else "$pct%"
    }

    private fun alarm(ctx: Context, is24: Boolean): String? {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val t = am.nextAlarmClock?.triggerTime ?: return null
        val d = Date(t)
        val tf = SimpleDateFormat(if (is24) "HH:mm" else "h:mm a", Locale.getDefault()).format(d)
        val dayFmt = SimpleDateFormat("yyyyMMdd", Locale.US)
        val sameDay = dayFmt.format(d) == dayFmt.format(Date())
        val day = if (sameDay) "" else SimpleDateFormat("EEE ", Locale.getDefault()).format(d)
        return "Alarm $day$tf"
    }

    // ---------- weather (Open-Meteo, no API key) ----------
    fun hasLocationPermission(ctx: Context): Boolean =
        ctx.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** Stores the last known (approximate) location. The wallpaper service reads only this stored value. */
    fun updateLocation(ctx: Context): Boolean {
        if (!hasLocationPermission(ctx)) return false
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        var best: android.location.Location? = null
        for (p in listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER, LocationManager.GPS_PROVIDER)) {
            val l = try { lm.getLastKnownLocation(p) } catch (e: Throwable) { null } ?: continue
            if (best == null || l.time > best.time) best = l
        }
        val b = best ?: return false
        Prefs.sp(ctx).edit().putString("wx_lat", b.latitude.toString()).putString("wx_lon", b.longitude.toString()).apply()
        return true
    }

    fun refreshNow(ctx: Context, done: (() -> Unit)? = null) {
        val app = ctx.applicationContext
        val sp = Prefs.sp(app)
        val lat = sp.getString("wx_lat", null)?.toDoubleOrNull() ?: return
        val lon = sp.getString("wx_lon", null)?.toDoubleOrNull() ?: return
        if (!fetching.compareAndSet(false, true)) return
        lastTry = System.currentTimeMillis()
        Thread {
            try {
                val u = URL("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code")
                val cn = u.openConnection() as HttpURLConnection
                cn.connectTimeout = 8000; cn.readTimeout = 8000
                val body = cn.inputStream.bufferedReader().use { it.readText() }
                val cur = JSONObject(body).getJSONObject("current")
                sp.edit()
                    .putFloat("wx_t", cur.getDouble("temperature_2m").toFloat())
                    .putInt("wx_code", cur.getInt("weather_code"))
                    .putLong("wx_time", System.currentTimeMillis()).apply()
                cacheAt = 0L
            } catch (e: Throwable) {
            } finally {
                fetching.set(false)
            }
            if (done != null) Handler(Looper.getMainLooper()).post { done() }
        }.start()
    }

    private fun weather(ctx: Context, f: Boolean): String? {
        val sp = Prefs.sp(ctx)
        if (sp.getString("wx_lat", null) == null) return null
        val t = sp.getLong("wx_time", 0L)
        val now = System.currentTimeMillis()
        if (now - t > 30 * 60_000L && now - lastTry > 60_000L) refreshNow(ctx)
        if (t == 0L) return null
        val c = sp.getFloat("wx_t", 0f)
        val deg = if (f) Math.round(c * 9f / 5f + 32f) else Math.round(c)
        return "$deg\u00B0" + (if (f) "F " else "C ") + describe(sp.getInt("wx_code", 0))
    }

    private fun describe(code: Int): String = when (code) {
        0 -> "Clear"
        1, 2 -> "Partly cloudy"
        3 -> "Cloudy"
        45, 48 -> "Fog"
        in 51..57 -> "Drizzle"
        in 61..67 -> "Rain"
        in 71..77 -> "Snow"
        in 80..82 -> "Showers"
        85, 86 -> "Snow showers"
        in 95..99 -> "Thunderstorm"
        else -> ""
    }.trim()
}
