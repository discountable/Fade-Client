package com.fade.client.core.minecraft

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import com.fade.client.core.discord.GameSession
import com.fade.client.core.game.FadeMinecraftActivity
import com.fade.client.core.game.GameLoader
import com.fade.client.modules.manager.ModuleManager
import com.fade.client.utils.PackageUtils
import com.fade.client.utils.StoreUtils

/**
 * Starts Minecraft *inside Fade* (see [GameLoader] / [FadeMinecraftActivity]) so the modules can reach the game.
 * The game files still come from the Minecraft installed on the phone; nothing is bundled.
 */
object MinecraftLauncher {
    private const val TAG = "MinecraftLauncher"
    private val main = Handler(Looper.getMainLooper())

    fun installedVersion(ctx: Context, edition: Edition): String? =
        PackageUtils.versionNameOf(ctx, edition.pkg)

    /** Opens Minecraft; if it isn't installed, opens its store page. */
    fun launch(ctx: Context, edition: Edition) = start(ctx, edition, null, null, 0)

    /** Opens Minecraft and joins [host]:[port]. */
    fun launchAndJoin(ctx: Context, edition: Edition, host: String, port: Int) =
        start(ctx, edition, "minecraft://connect/?serverUrl=${Uri.encode(host)}&serverPort=$port", host, port)

    private fun start(ctx: Context, edition: Edition, deepLink: String?, host: String?, port: Int) {
        if (PackageUtils.versionNameOf(ctx, edition.pkg) == null) {
            StoreUtils.openStorePage(ctx, edition.pkg)
            return
        }
        val app = ctx.applicationContext
        GameSession.launching(edition, host, port)      // lets Discord RPC know what is being started
        Toast.makeText(app, "Loading Minecraft…", Toast.LENGTH_SHORT).show()
        // Extracting the game's libraries can take a few seconds the first time.
        Thread {
            try {
                val game = GameLoader.prepare(app, edition.pkg)
                GameLoader.loadNative(game)
                ModuleManager.prepareGameLaunch(edition)     // modules that must edit files before the game starts
                main.post {
                    ModuleManager.dispatchGameLaunch(edition)
                    val intent = Intent(app, FadeMinecraftActivity::class.java)
                        .putExtra(FadeMinecraftActivity.EXTRA_PACKAGE, edition.pkg)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (deepLink != null) intent.setAction(Intent.ACTION_VIEW).setData(Uri.parse(deepLink))
                    app.startActivity(intent)
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Launch failed", t)
                main.post { Toast.makeText(app, "Could not load Minecraft: ${t.message}", Toast.LENGTH_LONG).show() }
            }
        }.start()
    }
}
