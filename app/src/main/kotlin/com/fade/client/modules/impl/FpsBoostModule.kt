package com.fade.client.modules.impl

import android.os.SystemClock
import com.fade.client.core.boost.BoostConfig
import com.fade.client.core.boost.BoostEngine
import com.fade.client.core.boost.FpsReadout
import com.fade.client.core.boost.GameBoost
import com.fade.client.core.boost.OptionsPlan
import com.fade.client.core.discord.GameSession
import com.fade.client.core.game.GameHost
import com.fade.client.core.game.GameNative
import com.fade.client.core.game.HudLabel
import com.fade.client.core.minecraft.Edition
import com.fade.client.modules.ModuleRegistry
import com.fade.client.modules.api.Module
import com.fade.client.modules.api.ModuleCategory
import com.fade.client.modules.api.ModuleContext
import kotlin.math.roundToInt

/**
 * FPS Boost: pre-game graphics optimization + adaptive no-root runtime boost.
 *
 * Runtime work is intentionally conservative: highest supported refresh rate, sustained mode when
 * safe, Android performance hints, and temporary priority for the busiest game threads. Priorities
 * are restored and aggressive boosting is paused when power-save or severe thermal throttling appears.
 */
class FpsBoostModule : Module(
    id = "fpsboost",
    name = "FPS Boost",
    description = "Adaptive graphics and device tuning for smoother Minecraft performance.",
    category = ModuleCategory.Utilities
) {
    val minGraphics = boolean("min_graphics", "Lower Minecraft graphics", default = true)
    val viewDistance = int("view_distance", "Maximum view distance", default = 4, range = 2..12, unit = " chunks")
    val vsyncOff = boolean("vsync_off", "Disable V-Sync", default = true)
    val lowResPack = boolean("lowres_pack", "Use light texture pack", default = true)
    val installedGame = boolean("installed_game", "Also optimize installed Minecraft", default = true)

    val deviceBoost = boolean("device_boost", "Adaptive device boost", default = true)
    val maxRefresh = boolean("max_refresh", "Use highest supported refresh rate", default = true)
    val performanceHints = boolean("performance_hints", "Use Android performance hints", default = true)
    val threadBoost = boolean("thread_boost", "Temporarily boost busy game threads", default = true)
    val keepScreenOn = boolean("keep_screen_on", "Keep screen awake while playing", default = true)

    val rootTweaks = boolean("root_tweaks", "Root: CPU/GPU tweaks", default = true)
    val killApps = boolean("kill_apps", "Root: stop idle background apps", default = false)
    val ignoreThermal = boolean("ignore_thermal", "Root: ignore thermal limits (unsafe)", default = false)

    val showFps = boolean("show_fps", "Show FPS counter", default = true)
    val smoothFps = boolean("smooth_fps", "Smooth FPS counter", default = true)
    val fakeFps = boolean("fake_fps", "Fake FPS (display only)", default = false)
    val fakePercent = int("fake_percent", "Fake FPS extra", default = 50, range = 10..300, unit = " %")

    private var boost: GameBoost? = null
    private var label: HudLabel? = null
    private var job: Runnable? = null
    private var threadJob: Runnable? = null
    private var lastFrames = 0L
    private var lastTime = 0L
    private var smoothedFps = 0f

    private fun config() = BoostConfig(
        options = OptionsPlan(minGraphics.value, viewDistance.value, vsyncOff.value),
        lowResPack = lowResPack.value,
        alsoInstalledGame = installedGame.value,
        rootTweaks = rootTweaks.value,
        killApps = killApps.value,
        ignoreThermal = ignoreThermal.value
    )

    override fun onGamePrepare(ctx: ModuleContext, edition: Edition) {
        BoostEngine.prepare(ctx.context, config())
    }

    override fun onDisable(ctx: ModuleContext) {
        if (enabled) return
        Thread { BoostEngine.restore(ctx.context) }.start()
    }

    override fun onGameStart(host: GameHost) {
        boost = if (deviceBoost.value) {
            GameBoost(
                activity = host.activity,
                useRefreshRate = maxRefresh.value,
                usePerformanceHints = performanceHints.value,
                useThreadBoost = threadBoost.value,
                keepScreenOn = keepScreenOn.value
            ).also { it.start() }
        } else null

        GameSession.setBoostActive(deviceBoost.value)
        val hooked = GameNative.installFpsHook()

        val fpsDisplayOn = ModuleRegistry.all.any { it.id == "fps" && it.enabled }
        label = if (showFps.value && !fpsDisplayOn) {
            HudLabel(host, "Top left", true, 14f).also { it.text = "FPS: --" }
        } else null

        lastFrames = GameNative.frameCount()
        lastTime = SystemClock.uptimeMillis()
        smoothedFps = 0f

        job = host.every(500) {
            val now = SystemClock.uptimeMillis()
            val frames = GameNative.frameCount()
            val dt = now - lastTime

            if (hooked && dt > 0) {
                val real = ((frames - lastFrames) * 1000f / dt).roundToInt().coerceIn(0, 1000)
                val display = if (smoothFps.value && smoothedFps > 0f) {
                    smoothedFps = smoothedFps * 0.65f + real * 0.35f
                    smoothedFps.roundToInt()
                } else {
                    smoothedFps = real.toFloat()
                    real
                }

                GameSession.updateFps(real)
                label?.text = "FPS: ${FpsReadout.shown(display)}"
                if (real > 0) boost?.reportFrame(1_000_000_000L / real)
            }

            lastFrames = frames
            lastTime = now
        }

        // Refresh the hot-thread selection often enough to follow chunk/render workloads,
        // without constantly changing scheduling priorities.
        threadJob = host.every(5000) {
            boost?.refreshThreads()
        }
    }

    override fun onGameStop(host: GameHost) {
        host.cancel(job)
        job = null
        host.cancel(threadJob)
        threadJob = null
        label?.remove()
        label = null

        boost?.stop()
        boost = null
        GameSession.setBoostActive(false)
        GameSession.updateFps(0)

        if (rootTweaks.value) {
            val app = host.activity.applicationContext
            val t = Thread { runCatching { com.fade.client.core.boost.RootTweaks.revert(app) } }
            t.start()
            runCatching { t.join(3000) }
        }
    }
}
