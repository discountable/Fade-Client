package com.fade.client.utils

import android.content.Context

object PackageUtils {
    /** Version of an installed package, or null if it isn't installed. */
    fun versionNameOf(ctx: Context, pkg: String): String? = try {
        ctx.packageManager.getPackageInfo(pkg, 0).versionName
    } catch (_: Exception) {
        null
    }
}
