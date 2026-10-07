package com.fade.client.core.boost

import android.app.Activity
import android.content.Context
import android.os.Build
import android.os.PerformanceHintManager
import android.os.PowerManager
import android.os.Process
import android.util.Log
import android.view.WindowManager
import java.io.File
import kotlin.math.roundToLong

/**
 * Adaptive, no-root in-game boost.
 *
 * It avoids the old "make every busy thread urgent" approach. Only the busiest threads are
 * temporarily moved to DISPLAY priority, their original priorities are restored, and Android's
 * performance hints are used when supported. Power-save and severe thermal conditions disable
 * the aggressive part automatically.
 */
class GameBoost(
    private val activity: Activity,
    private val useRefreshRate: Boolean = true,
    private val usePerformanceHints: Boolean = true,
    private val useThreadBoost: Boolean = true,
    private val keepScreenOn: Boolean = true
) {
    private val tag = "FadeGameBoost"

    private var hintSession: PerformanceHintManager.Session? = null
    private var hintTarget = 8_333_333L
    private var sustained = false
    private var refreshForced = false
    private var screenOn = false
    private var prevCpu = HashMap<Int, Long>()
    private val boostedPriorities = HashMap<Int, Int>()

    @Volatile var hotThreads: IntArray = IntArray(0)
        private set

    fun start() {
        val pm = activity.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val allowed = pm?.isPowerSaveMode != true && thermalStatus(pm) < PowerManager.THERMAL_STATUS_SEVERE

        if (allowed) {
            runCatching {
                if (pm?.isSustainedPerformanceModeSupported == true) {
                    activity.window.setSustainedPerformanceMode(true)
                    sustained = true
                }
            }
        }

        if (keepScreenOn) {
            runCatching {
                activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                screenOn = true
            }
        }

        if (useRefreshRate) {
            runCatching { maxRefreshRate() }
                .onFailure { Log.w(tag, "refresh rate: ${it.message}") }
        }

        refreshThreads()
    }

    @Suppress("DEPRECATION")
    private fun maxRefreshRate() {
        val display = activity.windowManager.defaultDisplay
        val cur = display.mode
        val best = display.supportedModes
            .filter { it.physicalWidth == cur.physicalWidth && it.physicalHeight == cur.physicalHeight }
            .maxByOrNull { it.refreshRate }
            ?: return

        val lp = activity.window.attributes
        lp.preferredDisplayModeId = best.modeId
        if (Build.VERSION.SDK_INT >= 30) lp.preferredRefreshRate = best.refreshRate
        activity.window.attributes = lp

        hintTarget = (1_000_000_000.0 / best.refreshRate.coerceAtLeast(60f)).roundToLong()
        refreshForced = true
    }

    fun refreshThreads() {
        val pm = activity.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val thermallySafe = thermalStatus(pm) < PowerManager.THERMAL_STATUS_SEVERE
        val powerSave = pm?.isPowerSaveMode == true

        if (!thermallySafe || powerSave) {
            restoreThreadPriorities()
            closeHintSession()
            hotThreads = IntArray(0)
            return
        }

        val top = if (useThreadBoost) busiestThreads(3) else IntArray(0)
        restoreThreadPriorities()

        val current = top.filter { it != Process.myPid() }.toIntArray()
        hotThreads = current

        // DISPLAY (-4) is intentionally less aggressive than URGENT_DISPLAY (-8).
        for (tid in current) {
            runCatching {
                val old = Process.getThreadPriority(tid)
                boostedPriorities[tid] = old
                if (old > Process.THREAD_PRIORITY_DISPLAY) {
                    Process.setThreadPriority(tid, Process.THREAD_PRIORITY_DISPLAY)
                }
            }
        }

        if (usePerformanceHints && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && current.isNotEmpty()) {
            runCatching {
                closeHintSession()
                val mgr = activity.getSystemService(PerformanceHintManager::class.java)
                hintSession = mgr?.createHintSession(current, hintTarget)
            }.onFailure { Log.w(tag, "hint session: ${it.message}") }
        }
    }

    fun reportFrame(frameNanos: Long) {
        if (!usePerformanceHints || Build.VERSION.SDK_INT < Build.VERSION_CODES.S || frameNanos <= 0) return
        runCatching { hintSession?.reportActualWorkDuration(frameNanos) }
    }

    fun stop() {
        restoreThreadPriorities()

        if (screenOn) {
            runCatching { activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
            screenOn = false
        }

        if (sustained) {
            runCatching { activity.window.setSustainedPerformanceMode(false) }
            sustained = false
        }

        if (refreshForced) {
            runCatching {
                val lp = activity.window.attributes
                lp.preferredDisplayModeId = 0
                if (Build.VERSION.SDK_INT >= 30) lp.preferredRefreshRate = 0f
                activity.window.attributes = lp
            }
            refreshForced = false
        }

        closeHintSession()
        hotThreads = IntArray(0)
        prevCpu.clear()
    }

    private fun closeHintSession() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { hintSession?.close() }
        }
        hintSession = null
    }

    private fun restoreThreadPriorities() {
        boostedPriorities.entries.toList().forEach { (tid, priority) ->
            runCatching { Process.setThreadPriority(tid, priority) }
        }
        boostedPriorities.clear()
    }

    private fun thermalStatus(pm: PowerManager?): Int =
        if (Build.VERSION.SDK_INT >= 29 && pm != null) pm.currentThermalStatus
        else PowerManager.THERMAL_STATUS_NONE

    private fun busiestThreads(n: Int): IntArray {
        val now = HashMap<Int, Long>()
        File("/proc/self/task").listFiles()?.forEach { t ->
            val tid = t.name.toIntOrNull() ?: return@forEach
            val stat = runCatching { File(t, "stat").readText() }.getOrNull() ?: return@forEach
            val f = stat.substringAfterLast(')').trim().split(' ')
            val ticks = (f.getOrNull(11)?.toLongOrNull() ?: 0L) +
                (f.getOrNull(12)?.toLongOrNull() ?: 0L)
            now[tid] = ticks
        }

        val delta = now.mapValues { (tid, ticks) -> ticks - (prevCpu[tid] ?: 0L) }
        prevCpu = now

        return delta.entries
            .filter { it.value > 0 }
            .sortedByDescending { it.value }
            .take(n)
            .map { it.key }
            .toIntArray()
    }
}
