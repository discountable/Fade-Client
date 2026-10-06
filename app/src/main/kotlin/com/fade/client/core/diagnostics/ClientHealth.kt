package com.fade.client.core.diagnostics

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Debug
import android.os.StatFs
import com.fade.client.core.network.NetworkStatus
import java.util.Locale

data class ClientHealth(
    val network: String,
    val memoryUsedMb: Int,
    val memoryTotalMb: Int,
    val storageFreeGb: Double,
    val android: String,
    val lowMemory: Boolean
)

object ClientHealthMonitor {
    fun snapshot(ctx: Context): ClientHealth {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val used = (info.totalMem - info.availMem).coerceAtLeast(0L) / (1024 * 1024)
        val total = info.totalMem / (1024 * 1024)
        val stat = StatFs(ctx.filesDir.absolutePath)
        val freeGb = stat.availableBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
        return ClientHealth(
            network = NetworkStatus.transport,
            memoryUsedMb = used.toInt(),
            memoryTotalMb = total.toInt(),
            storageFreeGb = String.format(Locale.US, "%.1f", freeGb).toDouble(),
            android = "${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
            lowMemory = info.lowMemory
        )
    }

    /** Requests a trim callback without deleting app data. */
    fun requestTrim() {
        // Android delivers actual process trimming through ComponentCallbacks2; this is a safe no-op hook.
    }
}
