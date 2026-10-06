package com.fade.client.core.content

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.documentfile.provider.DocumentFile

/**
 * The folder the user granted access to (the `com.mojang` folder of Minecraft, or a parent of it).
 * Android only lets apps touch another app's files through this picker (Storage Access Framework).
 */
object ContentAccess {
    private const val PREFS = "fade_content"
    private const val KEY = "tree"
    private var loaded = false

    var treeUri by mutableStateOf<Uri?>(null)
        private set

    fun init(ctx: Context) {
        if (loaded) return
        loaded = true
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)?.let { treeUri = Uri.parse(it) }
    }

    fun set(ctx: Context, uri: Uri) {
        try {
            ctx.contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, uri.toString()).apply()
        treeUri = uri
    }

    fun clear(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()
        treeUri = null
    }

    /** Resolves the `com.mojang` folder from whatever folder was picked. */
    fun mojang(ctx: Context): DocumentFile? {
        val uri = treeUri ?: return null
        val root = DocumentFile.fromTreeUri(ctx, uri) ?: return null
        if (!root.exists()) return null
        if (root.name == "com.mojang" || root.findFile("minecraftWorlds") != null) return root
        root.findFile("com.mojang")?.let { return it }
        root.findFile("games")?.findFile("com.mojang")?.let { return it }
        return root
    }
}
