package com.fade.client.modules.impl

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.fade.client.core.discord.GameSession
import com.fade.client.core.discord.Presence
import com.fade.client.core.discord.PresenceBackend
import com.fade.client.core.discord.PresenceBackends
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

/** Discord Rich Presence: Fade Client + current Minecraft activity. */
class DiscordRpcModule : Module(
    id = "discordrpc",
    name = "Discord RPC",
    description = "Shows Fade Client and what you are playing on Discord.",
    category = ModuleCategory.Social
) {
    val showServer = boolean("show_server", "Show the server I join", default = true)
    val showAddress = boolean("show_address", "Show the server address", default = false)
    val showWorld = boolean("show_world", "Show the world I play", default = true)
    val showVersion = boolean("show_version", "Show the Minecraft version", default = true)
    val showFps = boolean("show_fps", "Show current FPS", default = true)
    val showBoost = boolean("show_boost", "Show FPS Boost status", default = true)
    val showLauncher = boolean("show_launcher", "Show while I am only in the launcher", default = true)
    val debugInfo = boolean("debug_info", "Show detection debug info (when no world/server is found)", default = true)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private var backend: PresenceBackend? = null

    override fun onEnable(ctx: ModuleContext) {
        job?.cancel()
        val app = ctx.context.applicationContext
        val activity = ctx.activity
        job = scope.launch {
            val b = PresenceBackends.create()
            backend = b
            b.attachActivity(activity)
            if (!b.start(app)) toast(app, "Discord RPC: ${b.why}")

            var last: Presence? = null
            var lastSentAt = 0L
            var tick = 0
            var lastWhy = ""
            var lastDebugAt = 0L
            var wasConnected = false

            while (isActive) {
                b.tick()

                // Make the otherwise silent states visible: errors from Discord, and the moment it connects.
                val why = b.why
                if (why.isNotEmpty() && why != lastWhy) { lastWhy = why; toast(app, "Discord RPC: $why") }
                val nowConnected = b.connected
                if (nowConnected && !wasConnected) toast(app, "Discord RPC: connected")
                wasConnected = nowConnected

                // Discovery runs locally every few seconds; Discord updates are throttled to avoid spam.
                if (GameSession.inGame && tick % 5 == 0) {
                    GameSession.refreshDetectedServer(app)
                }

                if (tick++ % 15 == 0) {
                    val p = build(app)
                    val now = System.currentTimeMillis()

                    // Nothing recognised after the player had time to join: say what the detection sees.
                    if (debugInfo.value && GameSession.inGame && now - GameSession.startedAt > 40_000L &&
                        now - lastDebugAt > 120_000L && !GameSession.hasServer() && GameSession.currentWorld(app) == null
                    ) {
                        lastDebugAt = now
                        toast(app, "RPC debug: ${GameSession.debugReport(app)} (details: Android/data/com.fade.client/files/rpc_debug.txt)")
                    }
                    if (p == null) {
                        if (last != null) {
                            b.clear()
                            last = null
                        }
                    } else if (p != last || now - lastSentAt > 60_000L) {
                        b.update(p)
                        last = p
                        lastSentAt = now
                    }
                }
                delay(1000L)
            }
        }
    }

    override fun onDisable(ctx: ModuleContext) {
        job?.cancel()
        job = null
        backend?.let { b -> runCatching { b.clear(); b.stop() } }
        backend = null
    }

    private fun build(app: Context): Presence? {
        if (!GameSession.inGame) {
            if (!showLauncher.value) return null
            return Presence(
                details = "Fade Client",
                state = "Browsing the launcher",
                startMs = null
            )
        }

        val version = GameSession.version?.takeIf { showVersion.value }?.let { "Minecraft $it" }
        val server = GameSession.serverName()
        val address = GameSession.serverAddress()
        val world = if (showWorld.value) GameSession.currentWorld(app) else null

        val fps = GameSession.currentFps.takeIf { showFps.value && it > 0 }
        val boost = "FPS Boost".takeIf { showBoost.value && GameSession.boostActive }

        val telemetry = listOfNotNull(
            fps?.let { "$it FPS" },
            boost,
            version
        ).joinToString(" • ").takeIf { it.isNotEmpty() }

        val (details, state) = when {
            server != null && showServer.value ->
                "Playing on $server" to listOfNotNull(
                    if (showAddress.value) address else null,
                    telemetry
                ).joinToString(" • ").ifEmpty { "Minecraft" }

            world != null ->
                "Playing in $world" to (telemetry ?: "Minecraft")

            else ->
                "Playing Minecraft" to (telemetry ?: "In game")
        }

        return Presence(
            details = details.take(128),
            state = state.take(128),
            startMs = GameSession.startedAt.takeIf { it > 0 },
            smallImage = null,
            smallText = "Fade Client"
        )
    }

    private fun toast(ctx: Context, msg: String) =
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
        }
}
