package com.fade.client.core.diagnostics

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Local client heartbeat. It replaces the useful lifecycle idea found in the recovered
 * Flarial Heartbeat class without sending telemetry to a remote server.
 */
object Heartbeat {
    var aliveForMs by mutableStateOf(0L)
        private set
    private val handler = Handler(Looper.getMainLooper())
    private var startedAt = 0L
    private var running = false

    fun start(@Suppress("UNUSED_PARAMETER") ctx: Context) {
        if (running) return
        running = true
        startedAt = SystemClock.elapsedRealtime()
        handler.post(tick)
    }

    fun stop() {
        running = false
        handler.removeCallbacks(tick)
    }

    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            aliveForMs = SystemClock.elapsedRealtime() - startedAt
            handler.postDelayed(this, 1000)
        }
    }
}
