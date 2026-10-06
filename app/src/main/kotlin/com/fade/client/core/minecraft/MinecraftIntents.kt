package com.fade.client.core.minecraft

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.fade.client.utils.PackageUtils

/** Talks to the installed Minecraft through the intents and deep links it supports. */
object MinecraftIntents {
    val IMPORT_EXTENSIONS = setOf("mcworld", "mcpack", "mcaddon", "mctemplate")

    /** First installed edition (Release preferred). */
    fun installedEdition(ctx: Context): Edition? =
        Edition.values().firstOrNull { PackageUtils.versionNameOf(ctx, it.pkg) != null }

    /** Hands a .mcworld/.mcpack/.mcaddon/.mctemplate to Minecraft, which imports it. */
    fun importUri(ctx: Context, uri: Uri): Boolean {
        val edition = installedEdition(ctx) ?: return false
        val mime = ctx.contentResolver.getType(uri) ?: "application/octet-stream"
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, mime)
            .setPackage(edition.pkg)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return try { ctx.startActivity(intent); true } catch (_: Exception) { false }
    }

    private fun view(ctx: Context, edition: Edition, link: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link))
            .setPackage(edition.pkg)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try { ctx.startActivity(intent); true } catch (_: Exception) { false }
    }

    /** Opens Minecraft and joins the server directly. */
    fun connect(ctx: Context, edition: Edition, host: String, port: Int): Boolean =
        view(ctx, edition, "minecraft://connect/?serverUrl=${Uri.encode(host)}&serverPort=$port")

    /** Opens Minecraft with the server added to its server list. */
    fun addServer(ctx: Context, edition: Edition, name: String, host: String, port: Int): Boolean =
        view(ctx, edition, "minecraft://?addExternalServer=${Uri.encode(name)}|$host:$port")
}
