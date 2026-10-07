package com.fade.client.core.game

import android.content.Context
import android.content.res.AssetManager
import android.os.Build
import android.os.Process
import android.util.Log
import androidx.core.content.pm.PackageInfoCompat
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile

/** What FadeMinecraftActivity needs from the installed Minecraft. */
class GameInstall(
    val packageName: String,
    val versionName: String?,
    /** Folder with the native libraries extracted from the installed Minecraft APKs. */
    val libDir: File,
    /** Assets (base APK + splits) of the installed Minecraft. */
    val assets: AssetManager
)

/**
 * Makes the Minecraft installed on the phone run *inside* Fade's process (the way Xelo does):
 *  1. [prepare] extracts the game's native libraries from the installed APKs (slow the first time).
 *  2. [loadNative] loads them, then libminecraftpe.so, into this process.
 * FadeMinecraftActivity (which extends Mojang's MainActivity) then starts the game, and because the
 * game and the launcher share one process, the modules can draw on and send input to the game.
 *
 * Nothing is bundled: every library comes from the user's own Minecraft install.
 */
object GameLoader {
    private const val TAG = "FadeGameLoader"
    private const val GAME_LIB = "libminecraftpe.so"

    /** Loaded (when present) before libminecraftpe.so so its DT_NEEDED entries resolve by soname. Order matters. */
    private val preload = listOf(
        "libc++_shared.so", "libfmod.so", "libMediaDecoders_Android.so",
        "libmaesdk.so", "libPlayFabMultiplayer.so", "libHttpClient.Android.so"
    )

    /** Never extracted: Google's PairIP runtime. Fade ships its own libpairipcore.so (the "pairipcore" module). */
    private val skip = setOf("libpairipcore.so")

    private val lock = Any()
    @Volatile var current: GameInstall? = null
        private set
    @Volatile private var nativeLoaded = false

    /** Extracts libraries and builds the asset manager. Blocking; call it off the main thread. */
    fun prepare(context: Context, pkg: String): GameInstall = synchronized(lock) {
        val cached = current
        if (cached != null && cached.packageName == pkg) return@synchronized cached

        val app = context.applicationContext
        val gameCtx = app.createPackageContext(pkg, Context.CONTEXT_IGNORE_SECURITY or Context.CONTEXT_INCLUDE_CODE)
        val info = gameCtx.applicationInfo
        val pkgInfo = app.packageManager.getPackageInfo(pkg, 0)
        val versionCode = PackageInfoCompat.getLongVersionCode(pkgInfo)
        val abi = deviceAbi()

        val gamesRoot = File(app.filesDir, "game")
        val tag = "$pkg-$versionCode"
        gamesRoot.listFiles()?.filter { it.isDirectory && it.name.startsWith("$pkg-") && it.name != tag }
            ?.forEach { it.deleteRecursively() }          // old Minecraft versions
        val libDir = File(gamesRoot, "$tag/$abi").also { it.mkdirs() }

        val apks = buildList {
            info.sourceDir?.let { add(it) }
            info.splitSourceDirs?.let { addAll(it) }
        }
        apks.forEach { extractLibs(it, abi, libDir) }

        if (!File(libDir, GAME_LIB).let { it.exists() && it.length() > 0 }) {
            throw IllegalStateException(
                "Minecraft ${pkgInfo.versionName} has no $GAME_LIB for $abi. " +
                    "Update Minecraft from the Play Store and try again."
            )
        }
        Log.i(TAG, "Prepared ${pkgInfo.versionName} ($abi) in $libDir")

        GameInstall(pkg, pkgInfo.versionName, libDir, gameCtx.assets).also { current = it }
    }

    /** Loads the game's native libraries into this process. Main thread or background, but only once. */
    fun loadNative(install: GameInstall) {
        synchronized(lock) { loadNativeLocked(install) }
    }

    private fun loadNativeLocked(install: GameInstall) {
        if (nativeLoaded) return
        val dir = install.libDir

        for (name in preload) {
            val f = File(dir, name)
            if (f.exists() && f.length() > 0) loadPath(f)
        }

        // Fade's stand-in for libpairipcore.so; libminecraftpe.so needs it to exist before it loads.
        System.loadLibrary("pairipcore")

        val game = File(dir, GAME_LIB)
        GameNative.setGameLibPath(game.absolutePath)

        // If the game depends on a library we did not know about, extract-time copy is already in libDir:
        // load it on demand ("library "libX.so" not found") instead of failing.
        var extra = 0
        while (true) {
            try {
                System.load(game.absolutePath)
                break
            } catch (e: UnsatisfiedLinkError) {
                val missing = Regex("\"([^\"]+\\.so)\" not found").find(e.message.orEmpty())?.groupValues?.get(1)
                val file = missing?.let { File(dir, it) }
                if (file == null || !file.exists() || ++extra > 8) throw e
                Log.i(TAG, "Loading extra dependency $missing")
                loadPath(file)
            }
        }
        nativeLoaded = true
        Log.i(TAG, "Native libraries loaded")
    }

    private fun loadPath(f: File) {
        try {
            System.load(f.absolutePath)
        } catch (t: Throwable) {
            Log.w(TAG, "Could not load ${f.name}: ${t.message}")
        }
    }

    /** ABI of *this* process: the game's libraries must match it. */
    private fun deviceAbi(): String {
        val want64 = Process.is64Bit()
        return Build.SUPPORTED_ABIS.firstOrNull { it.contains("64") == want64 }
            ?: Build.SUPPORTED_ABIS.firstOrNull()
            ?: "arm64-v8a"
    }

    private fun extractLibs(apkPath: String, abi: String, outDir: File) {
        val apk = File(apkPath)
        if (!apk.exists()) return
        try {
            ZipFile(apk).use { zip ->
                val prefix = "lib/$abi/"
                for (entry in zip.entries()) {
                    val n = entry.name
                    if (entry.isDirectory || !n.startsWith(prefix) || !n.endsWith(".so")) continue
                    val fileName = n.substring(prefix.length)
                    if ('/' in fileName || fileName in skip) continue
                    val out = File(outDir, fileName)
                    if (out.exists() && out.length() == entry.size) continue
                    val tmp = File(outDir, "$fileName.tmp")
                    zip.getInputStream(entry).use { input ->
                        FileOutputStream(tmp).use { input.copyTo(it) }
                    }
                    tmp.setReadable(true, false)
                    tmp.setExecutable(true, false)
                    if (out.exists()) out.delete()
                    if (!tmp.renameTo(out)) throw IllegalStateException("Could not write $out")
                }
            }
        } catch (e: java.io.IOException) {
            Log.w(TAG, "Could not read $apkPath: ${e.message}")
        }
    }
}
