package com.fade.client.core.boost

import android.content.Context
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.io.OutputStream

/**
 * A `com.mojang` folder, either a plain directory (the game that runs inside Fade keeps its data in
 * Fade's own external files dir) or one reached through the Storage Access Framework (the Minecraft
 * installed on the phone, once the user has granted access in the Content tab).
 * Paths are relative to the folder, e.g. `minecraftpe/options.txt`.
 */
interface McDir {
    fun exists(rel: String): Boolean
    fun readText(rel: String): String?
    fun writeText(rel: String, text: String): Boolean
    /** Opens [rel] for writing (creating parent folders). The caller closes it. */
    fun openWriter(rel: String): OutputStream?
    fun deleteTree(rel: String)
}

class LocalDir(private val root: File) : McDir {
    private fun f(rel: String) = File(root, rel)

    override fun exists(rel: String) = f(rel).exists()

    override fun readText(rel: String): String? =
        runCatching { f(rel).takeIf { it.isFile }?.readText() }.getOrNull()

    override fun writeText(rel: String, text: String): Boolean = runCatching {
        val file = f(rel)
        file.parentFile?.mkdirs()
        file.writeText(text)
        true
    }.getOrDefault(false)

    override fun openWriter(rel: String): OutputStream? = runCatching {
        val file = f(rel)
        file.parentFile?.mkdirs()
        file.outputStream().buffered()
    }.getOrNull()

    override fun deleteTree(rel: String) { runCatching { f(rel).deleteRecursively() } }
}

class SafDir(private val ctx: Context, private val root: DocumentFile) : McDir {
    /** Remembers folders already looked up: every lookup in SAF is a slow query. */
    private val cache = HashMap<String, DocumentFile>()

    private fun dir(parts: List<String>, create: Boolean): DocumentFile? {
        var cur = root
        var key = ""
        for (seg in parts) {
            key += "/$seg"
            val hit = cache[key]
            if (hit != null) { cur = hit; continue }
            val next = cur.findFile(seg)?.takeIf { it.isDirectory }
                ?: (if (create) cur.createDirectory(seg) else null)
                ?: return null
            cache[key] = next
            cur = next
        }
        return cur
    }

    private fun split(rel: String) = rel.split('/').filter { it.isNotEmpty() }

    private fun file(rel: String): DocumentFile? {
        val parts = split(rel)
        if (parts.isEmpty()) return null
        return dir(parts.dropLast(1), false)?.findFile(parts.last())
    }

    override fun exists(rel: String) = file(rel)?.exists() == true

    override fun readText(rel: String): String? = file(rel)?.let {
        runCatching { ctx.contentResolver.openInputStream(it.uri)?.bufferedReader()?.use { r -> r.readText() } }.getOrNull()
    }

    override fun writeText(rel: String, text: String): Boolean = runCatching {
        val parts = split(rel)
        val parent = dir(parts.dropLast(1), true) ?: return false
        val f = parent.findFile(parts.last()) ?: parent.createFile(mimeFor(parts.last()), parts.last()) ?: return false
        ctx.contentResolver.openOutputStream(f.uri, "wt")?.use { it.write(text.toByteArray()) }
        true
    }.getOrDefault(false)

    override fun openWriter(rel: String): OutputStream? = runCatching {
        val parts = split(rel)
        val parent = dir(parts.dropLast(1), true) ?: return null
        val f = parent.findFile(parts.last()) ?: parent.createFile(mimeFor(parts.last()), parts.last()) ?: return null
        ctx.contentResolver.openOutputStream(f.uri, "wt")?.buffered()
    }.getOrNull()

    override fun deleteTree(rel: String) {
        val parts = split(rel)
        if (parts.isEmpty()) return
        runCatching { dir(parts.dropLast(1), false)?.findFile(parts.last())?.delete() }
        val prefix = "/" + parts.joinToString("/")
        cache.keys.filter { it == prefix || it.startsWith("$prefix/") }.forEach { cache.remove(it) }
    }

    /** octet-stream keeps Android from appending an extension to names like `.mcmeta` or `.tga`. */
    private fun mimeFor(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "json" -> "application/json"
        "txt" -> "text/plain"
        else -> "application/octet-stream"
    }
}
