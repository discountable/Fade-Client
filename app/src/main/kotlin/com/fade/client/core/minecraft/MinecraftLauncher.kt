package com.fade.client.core.minecraft

import android.content.Context
import android.content.Intent
import com.fade.client.modules.manager.ModuleManager
import com.fade.client.utils.PackageUtils
import com.fade.client.utils.StoreUtils

/** Logic to detect and launch Minecraft. No UI here. */
object MinecraftLauncher {

    fun installedVersion(ctx: Context, edition: Edition): String? =
        PackageUtils.versionNameOf(ctx, edition.pkg)

    /** Opens Minecraft; if it isn't installed, opens its store page. */
    fun launch(ctx: Context, edition: Edition) {
        val intent = ctx.packageManager.getLaunchIntentForPackage(edition.pkg)
        if (intent != null) {
            ModuleManager.dispatchGameLaunch(edition)
            ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } else {
            StoreUtils.openStorePage(ctx, edition.pkg)
        }
    }
}
