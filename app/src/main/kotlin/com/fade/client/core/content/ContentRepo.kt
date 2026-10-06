package com.fade.client.core.content

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class WorldItem(val dir: DocumentFile, val name: String, val folder: String, val modified: Long)
class PackItem(val dir: DocumentFile, val name: String, val description: String, val version: String)
class ShotItem(val file: DocumentFile, val name: String, val modified: Long)

/** Reads and edits Minecraft's content folders through the granted [ContentAccess] folder. */
object ContentRepo {

    private fun readText(ctx: Context, f: DocumentFile?): String? = f?.let {
        try { ctx.contentResolver.openInputStream(it.uri)?.bufferedReader()?.use { r -> r.readText() } }
        catch (_: Exception) { null }
    }

    private fun writeText(ctx: Context, dir: DocumentFile, name: String, text: String): Boolean {
        val f = dir.findFile(name) ?: dir.createFile("text/plain", name) ?: return false
        return try {
            ctx.contentResolver.openOutputStream(f.uri, "wt")?.use { it.write(text.toByteArray()) }
            true
        } catch (_: Exception) {
            false
        }
    }

    // ---- Worlds ----------------------------------------------------------------------------

    suspend fun worlds(ctx: Context): List<WorldItem> = withContext(Dispatchers.IO) {
        val dir = ContentAccess.mojang(ctx)?.findFile("minecraftWorlds") ?: return@withContext emptyList()
        dir.listFiles().filter { it.isDirectory }.map { w ->
            val name = readText(ctx, w.findFile("levelname.txt"))?.trim().orEmpty().ifEmpty { w.name ?: "World" }
            WorldItem(w, name, w.name ?: "", w.findFile("level.dat")?.lastModified() ?: w.lastModified())
        }.sortedByDescending { it.modified }
    }

    suspend fun renameWorld(ctx: Context, w: WorldItem, newName: String): Boolean =
        withContext(Dispatchers.IO) { writeText(ctx, w.dir, "levelname.txt", newName.trim()) }

    suspend fun delete(f: DocumentFile): Boolean = withContext(Dispatchers.IO) { f.delete() }

    /** Writes the world as a .mcworld (zip with the world files at the root). */
    suspend fun exportWorld(ctx: Context, w: WorldItem, out: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            ctx.contentResolver.openOutputStream(out)?.use { os ->
                ZipOutputStream(os.buffered()).use { zos -> zipDir(ctx, w.dir, "", zos) }
            } != null
        } catch (_: Exception) {
            false
        }
    }

    private fun zipDir(ctx: Context, dir: DocumentFile, prefix: String, zos: ZipOutputStream) {
        for (f in dir.listFiles()) {
            val name = prefix + (f.name ?: continue)
            if (f.isDirectory) {
                zipDir(ctx, f, "$name/", zos)
            } else {
                zos.putNextEntry(ZipEntry(name))
                ctx.contentResolver.openInputStream(f.uri)?.use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }
    }

    // ---- Packs -----------------------------------------------------------------------------

    /** [folder] is `resource_packs` or `behavior_packs`. */
    suspend fun packs(ctx: Context, folder: String): List<PackItem> = withContext(Dispatchers.IO) {
        val dir = ContentAccess.mojang(ctx)?.findFile(folder) ?: return@withContext emptyList()
        dir.listFiles().filter { it.isDirectory }.map { p ->
            var name = p.name ?: "Pack"
            var desc = ""
            var version = ""
            val raw = readText(ctx, p.findFile("manifest.json"))
            if (raw != null) {
                try {
                    val header = JSONObject(raw).optJSONObject("header")
                    header?.optString("name")?.takeIf { it.isNotEmpty() && !it.startsWith("pack.") }?.let { name = it }
                    desc = header?.optString("description").orEmpty().takeIf { !it.startsWith("pack.") } ?: ""
                    val v = header?.optJSONArray("version")
                    if (v != null) version = (0 until v.length()).joinToString(".") { v.optInt(it).toString() }
                } catch (_: Exception) {
                }
            }
            PackItem(p, name, desc, version)
        }.sortedBy { it.name.lowercase() }
    }

    // ---- Screenshots -----------------------------------------------------------------------

    suspend fun screenshots(ctx: Context): List<ShotItem> = withContext(Dispatchers.IO) {
        val dir = ContentAccess.mojang(ctx)?.findFile("Screenshots") ?: return@withContext emptyList()
        dir.listFiles().filter { it.isFile && (it.type?.startsWith("image/") == true) }
            .map { ShotItem(it, it.name ?: "screenshot", it.lastModified()) }
            .sortedByDescending { it.modified }
    }

    /** Downscaled preview so big images don't exhaust memory. */
    suspend fun thumbnail(ctx: Context, uri: Uri, maxSide: Int = 480): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= maxSide && bounds.outHeight / (sample * 2) >= maxSide) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    // ---- options.txt -----------------------------------------------------------------------

    private fun optionsFile(ctx: Context): DocumentFile? =
        ContentAccess.mojang(ctx)?.findFile("minecraftpe")?.findFile("options.txt")

    suspend fun options(ctx: Context): List<Pair<String, String>>? = withContext(Dispatchers.IO) {
        val raw = readText(ctx, optionsFile(ctx)) ?: return@withContext null
        raw.lines().filter { it.contains(':') }.map { it.substringBefore(':') to it.substringAfter(':') }
    }

    suspend fun saveOptions(ctx: Context, entries: List<Pair<String, String>>): Boolean = withContext(Dispatchers.IO) {
        val dir = ContentAccess.mojang(ctx)?.findFile("minecraftpe") ?: return@withContext false
        writeText(ctx, dir, "options.txt", entries.joinToString("\n") { "${it.first}:${it.second}" } + "\n")
    }
}
