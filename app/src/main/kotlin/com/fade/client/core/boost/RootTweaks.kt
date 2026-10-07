package com.fade.client.core.boost

import android.content.Context
import android.util.Log
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * CPU/GPU and system tweaks taken from the "CPU-GPU Tweak" and "KyrooS" modules. They need root, so
 * on a phone without it this does nothing. The script (assets/fpsboost/root_tweaks.sh) remembers
 * what it changed and puts it back on [revert].
 */
object RootTweaks {
    private const val TAG = "FadeRootTweaks"

    @Volatile private var rootChecked: Boolean? = null

    /** Asks `su` for a shell once and remembers the answer. Blocking: call it off the main thread. */
    fun hasRoot(): Boolean {
        rootChecked?.let { return it }
        val ok = runCatching {
            val p = ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start()
            if (!p.waitFor(6, TimeUnit.SECONDS)) { p.destroyForcibly(); false }
            else p.inputStream.bufferedReader().readText().contains("uid=0")
        }.getOrDefault(false)
        rootChecked = ok
        return ok
    }

    fun apply(ctx: Context, killApps: Boolean, ignoreThermal: Boolean): Boolean =
        run(ctx, "apply", killApps, ignoreThermal, timeoutSec = 25)

    fun revert(ctx: Context): Boolean = run(ctx, "revert", false, false, timeoutSec = 6)

    private fun run(ctx: Context, mode: String, kill: Boolean, thermal: Boolean, timeoutSec: Long): Boolean = runCatching {
        if (rootChecked == false) return false
        val script = File(ctx.filesDir, "fadeboost.sh")
        ctx.assets.open("fpsboost/root_tweaks.sh").use { i -> script.outputStream().use { o -> i.copyTo(o) } }
        val cmd = "sh '${script.absolutePath}' $mode ${ctx.packageName} ${if (kill) 1 else 0} ${if (thermal) 1 else 0}"
        val p = ProcessBuilder("su", "-c", cmd)
            .redirectErrorStream(true)
            .redirectOutput(File("/dev/null"))  // Redirect.DISCARD needs API 33; minSdk is 26
            .start()
        val done = p.waitFor(timeoutSec, TimeUnit.SECONDS)
        if (!done) p.destroyForcibly()
        Log.i(TAG, "$mode finished=$done")
        done
    }.getOrElse { Log.w(TAG, "$mode failed: ${it.message}"); false }
}