package com.fade.client.utils

import android.content.Context

object PackageUtils {
    /** Versión de un paquete instalado, o null si no existe. */
    fun versionNameOf(ctx: Context, pkg: String): String? = try {
        ctx.packageManager.getPackageInfo(pkg, 0).versionName
    } catch (_: Exception) {
        null
    }
}
