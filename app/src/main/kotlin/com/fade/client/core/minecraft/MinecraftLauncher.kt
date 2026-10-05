package com.fade.client.core.minecraft

import android.content.Context
import android.content.Intent
import com.fade.client.utils.PackageUtils
import com.fade.client.utils.StoreUtils

/** Lógica para detectar e iniciar Minecraft. Sin nada de UI. */
object MinecraftLauncher {

    fun installedVersion(ctx: Context, edition: Edition): String? =
        PackageUtils.versionNameOf(ctx, edition.pkg)

    /** Abre Minecraft; si no está instalado abre su página en la tienda. */
    fun launch(ctx: Context, edition: Edition) {
        val intent = ctx.packageManager.getLaunchIntentForPackage(edition.pkg)
        if (intent != null) {
            ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } else {
            StoreUtils.openStorePage(ctx, edition.pkg)
        }
    }
}
