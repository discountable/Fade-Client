package com.fade.client.utils

import android.content.Context
import android.content.pm.PackageInfo
import android.os.Build

object PackageUtils {
    /** Version of an installed package, or null if it isn't installed. */
    fun versionNameOf(ctx: Context, pkg: String): String? = try {
        ctx.packageManager.getPackageInfo(pkg, 0).versionName
    } catch (_: Exception) {
        null
    }

    class Details(val versionName: String, val versionCode: Long, val installed: Long, val updated: Long)

    fun detailsOf(ctx: Context, pkg: String): Details? = try {
        val i: PackageInfo = ctx.packageManager.getPackageInfo(pkg, 0)
        val code = if (Build.VERSION.SDK_INT >= 28) i.longVersionCode else @Suppress("DEPRECATION") i.versionCode.toLong()
        Details(i.versionName ?: "?", code, i.firstInstallTime, i.lastUpdateTime)
    } catch (_: Exception) {
        null
    }
}
