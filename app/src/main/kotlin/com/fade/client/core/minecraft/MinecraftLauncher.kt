package com.fade.client.core.minecraft

import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.fade.client.core.overlay.BubbleService
import com.fade.client.data.AppSettings
import com.fade.client.modules.manager.ModuleManager
import com.fade.client.utils.PackageUtils
import com.fade.client.utils.StoreUtils

/** Logic to detect and launch Minecraft. No UI here. */
object MinecraftLauncher {

    fun installedVersion(ctx: Context, edition: Edition): String? =
        PackageUtils.versionNameOf(ctx, edition.pkg)

    /**
     * Starts the floating module bubble. Returns false (and opens the permission screen) when Android
     * still needs to allow "Display over other apps", so the user can grant it and launch again.
     */
    private fun prepareBubble(ctx: Context): Boolean {
        if (!AppSettings.bubbleEnabled) return true
        if (BubbleService.start(ctx)) return true
        Toast.makeText(
            ctx, "Allow \"Display over other apps\" for Fade, then press Launch again (or turn the bubble off in Settings).",
            Toast.LENGTH_LONG
        ).show()
        BubbleService.requestPermission(ctx)
        return false
    }

    private fun initUnpairCore() {
        runCatching { System.loadLibrary("pairipcore") }
    }

    /** Opens Minecraft; if it isn't installed, opens its store page. */
    fun launch(ctx: Context, edition: Edition) {
        val intent = ctx.packageManager.getLaunchIntentForPackage(edition.pkg)
        if (intent != null) {
            if (!prepareBubble(ctx)) return
            initUnpairCore()
            ModuleManager.dispatchGameLaunch(edition)
            ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } else {
            StoreUtils.openStorePage(ctx, edition.pkg)
        }
    }

    /** Opens Minecraft and joins [host]:[port]; falls back to a normal launch if the deep link fails. */
    fun launchAndJoin(ctx: Context, edition: Edition, host: String, port: Int) {
        val intent = ctx.packageManager.getLaunchIntentForPackage(edition.pkg)
        if (intent == null) {
            StoreUtils.openStorePage(ctx, edition.pkg)
            return
        }
        if (!prepareBubble(ctx)) return
        initUnpairCore()
        ModuleManager.dispatchGameLaunch(edition)
        if (!MinecraftIntents.connect(ctx, edition, host, port)) {
            ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
