package com.example.liveclockwalls

import android.content.Context
import java.io.File

/** Writes crashes to <app files>/crash.txt (Android/data/com.app.clocked/files/crash.txt) so they can be shared. */
object Crash {
    private var done = false
    private fun file(c: Context): File = (c.getExternalFilesDir(null) ?: c.filesDir).let { File(it, "crash.txt") }

    fun log(c: Context, t: Throwable) {
        try {
            val f = file(c)
            if (f.length() > 200_000) f.delete()
            f.appendText("---- ${java.util.Date()} ----\n${android.util.Log.getStackTraceString(t)}\n")
        } catch (e: Throwable) { }
    }

    fun install(c: Context) {
        if (done) return
        done = true
        val app = c.applicationContext
        val old = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { th, e -> log(app, e); old?.uncaughtException(th, e) }
    }
}
