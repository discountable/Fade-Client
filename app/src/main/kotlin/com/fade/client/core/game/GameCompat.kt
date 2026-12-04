package com.fade.client.core.game

import android.content.Context

/**
 * Remembers, per edition, the last Minecraft version that actually started inside Fade.
 * When Minecraft updates from the Play Store the installed version stops matching, and the
 * launcher can warn that the new version has not been tried yet (the Java glue in :minecraft
 * and the native signatures may need updating, see UPDATING.md).
 */
object GameCompat {
    private const val PREFS = "fade_compat"

    enum class Status { Verified, Untested, NotInstalled }

    /** Called once the game's activity is up and running. */
    fun markWorking(ctx: Context, pkg: String, versionName: String?) {
        if (versionName == null) return
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(pkg, versionName).apply()
    }

    fun lastWorking(ctx: Context, pkg: String): String? =
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(pkg, null)

    fun status(ctx: Context, pkg: String, installed: String?): Status = when {
        installed == null -> Status.NotInstalled
        installed == lastWorking(ctx, pkg) -> Status.Verified
        else -> Status.Untested
    }
}
