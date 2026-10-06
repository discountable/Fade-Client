package com.fade.client.utils

import android.content.Context
import android.os.Build
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/** Crash capture with a small rolling history. Never uploads logs automatically. */
object CrashReporter {
    private fun dir(ctx: Context) = File(ctx.filesDir, "crashes").apply { mkdirs() }
    private fun file(ctx: Context) = File(ctx.filesDir, "last_crash.txt")

    fun install(ctx: Context) {
        val app = ctx.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try {
                val sw = StringWriter()
                e.printStackTrace(PrintWriter(sw))
                val body = buildString {
                    appendLine("Fade Client crash")
                    appendLine("Time: ${formatDate(System.currentTimeMillis())}")
                    appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, SDK ${Build.VERSION.SDK_INT})")
                    appendLine("Thread: ${t.name}")
                    appendLine()
                    append(sw)
                }
                file(app).writeText(body)
                val history = File(dir(app), "crash_${System.currentTimeMillis()}.txt")
                history.writeText(body)
                dir(app).listFiles()?.sortedByDescending { it.lastModified() }?.drop(10)?.forEach { it.delete() }
            } catch (_: Exception) {}
            previous?.uncaughtException(t, e)
        }
    }

    fun pending(ctx: Context): String? = try { file(ctx).takeIf { it.exists() }?.readText() } catch (_: Exception) { null }

    fun history(ctx: Context): List<File> =
        try { dir(ctx).listFiles()?.sortedByDescending { it.lastModified() }?.toList().orEmpty() } catch (_: Exception) { emptyList() }

    fun clear(ctx: Context) {
        try { file(ctx).delete() } catch (_: Exception) {}
    }
}
