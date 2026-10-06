package com.fade.client.modules.impl

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.fade.client.core.network.SupabaseConfig
import com.fade.client.modules.api.Module
import com.fade.client.modules.api.ModuleCategory
import com.fade.client.modules.api.ModuleContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.net.Socket

/** Measures connection latency (TCP connect time) and shows it live in the top bar. */
class PingModule : Module(
    id = "ping",
    name = "Ping",
    description = "Live connection latency, shown in the top bar.",
    category = ModuleCategory.Network
) {
    /** Last measured latency in ms, or null if unreachable / not measured yet. */
    var pingMs by mutableStateOf<Int?>(null); private set

    val server = choice("server", "Server", listOf("Fade", "Cloudflare", "Google"), default = "Fade")
    val interval = int("interval", "Refresh every", default = 3, range = 1..10, unit = " s")
    val display = choice("display", "Display", listOf("Compact", "Detailed"), default = "Compact")
    val colorize = boolean("colorize", "Color by quality", default = true)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null

    override fun onEnable(ctx: ModuleContext) {
        job?.cancel()
        job = scope.launch {
            while (isActive) {
                val (host, port) = target()
                pingMs = withContext(Dispatchers.IO) { measure(host, port) }
                delay(interval.value * 1000L)
            }
        }
    }

    override fun onDisable(ctx: ModuleContext) {
        job?.cancel(); job = null
        pingMs = null
    }

    private fun target(): Pair<String, Int> = when (server.value) {
        "Cloudflare" -> "one.one.one.one" to 443
        "Google" -> "dns.google" to 443
        else -> runCatching {
            val uri = URI(SupabaseConfig.URL)
            (uri.host ?: "localhost") to (if (uri.port > 0) uri.port else 443)
        }.getOrDefault("localhost" to 443)
    }

    private fun measure(host: String, port: Int): Int? = try {
        val addr = InetSocketAddress(InetAddress.getByName(host), port) // DNS lookup stays outside the timer
        val t0 = System.nanoTime()
        Socket().use { it.connect(addr, 2000) }
        ((System.nanoTime() - t0) / 1_000_000L).toInt().coerceAtLeast(1)
    } catch (_: Exception) {
        null
    }
}
