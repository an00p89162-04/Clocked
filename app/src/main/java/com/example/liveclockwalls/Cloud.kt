package com.example.liveclockwalls

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import org.json.JSONArray
import org.json.JSONObject

/** Saves lock screen customisations, favourites and the app theme to the user's Google account (Firebase). */
object Cloud {
    private val handler = Handler(Looper.getMainLooper())
    private var pending: Runnable? = null

    /** False until google-services.json has been added to the project (see SETUP_LOGIN.md). */
    fun available(c: Context): Boolean = try { FirebaseApp.getApps(c).isNotEmpty() } catch (e: Throwable) { false }

    fun user(c: Context): FirebaseUser? = try { if (available(c)) FirebaseAuth.getInstance().currentUser else null } catch (e: Throwable) { null }

    private fun synced(key: String) =
        key.startsWith("cfg_") || key.startsWith("ver_") || key == "favs" || key == "theme" ||
            key == "active" || key == "active_home" || key == "active_lock" ||
            (key.startsWith("auto_") && key != "auto_last")

    fun snapshot(c: Context): String {
        val o = JSONObject()
        for ((k, v) in Prefs.sp(c).all) {
            if (!synced(k)) continue
            when (v) {
                is String -> o.put(k, v)
                is Int -> o.put(k, v)
                is Set<*> -> o.put(k, JSONArray(v.map { it.toString() }))
            }
        }
        return o.toString()
    }

    fun restore(c: Context, json: String) {
        val o = JSONObject(json)
        val ed = Prefs.sp(c).edit()
        for (k in o.keys()) {
            if (!synced(k)) continue
            val v = o.get(k)
            when {
                v is String -> ed.putString(k, v)
                v is Int -> ed.putInt(k, v)
                v is JSONArray -> ed.putStringSet(k, (0 until v.length()).map { v.getString(it) }.toSet())
            }
        }
        ed.apply()
    }

    /** Called after every change; uploads a moment later (only when signed in). */
    fun schedule(c: Context) {
        val app = c.applicationContext
        if (user(app) == null) return
        pending?.let { handler.removeCallbacks(it) }
        val r = Runnable { upload(app, null) }
        pending = r
        handler.postDelayed(r, 2500)
    }

    fun upload(c: Context, done: ((Boolean) -> Unit)?) {
        val u = user(c) ?: run { done?.invoke(false); return }
        try {
            FirebaseFirestore.getInstance().collection("users").document(u.uid)
                .set(hashMapOf("data" to snapshot(c), "t" to System.currentTimeMillis()))
                .addOnCompleteListener { done?.invoke(it.isSuccessful) }
        } catch (e: Throwable) { done?.invoke(false) }
    }

    /** cb(null) = nothing saved yet or failed. */
    fun download(c: Context, cb: (String?) -> Unit) {
        val u = user(c) ?: run { cb(null); return }
        try {
            FirebaseFirestore.getInstance().collection("users").document(u.uid).get()
                .addOnSuccessListener { cb(it.getString("data")) }
                .addOnFailureListener { cb(null) }
        } catch (e: Throwable) { cb(null) }
    }
}
