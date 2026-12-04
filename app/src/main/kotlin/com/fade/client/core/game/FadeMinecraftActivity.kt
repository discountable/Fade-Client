package com.fade.client.core.game

import android.content.Intent
import android.content.res.AssetManager
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.util.Log
import android.view.MotionEvent
import android.widget.Toast
import com.fade.client.core.minecraft.Edition
import com.fade.client.data.AppSettings
import com.fade.client.modules.manager.ModuleManager
import com.mojang.minecraftpe.MainActivity as MojangMainActivity

/**
 * Minecraft itself, running inside Fade. This is Mojang's MainActivity (from the `:minecraft` module)
 * with the game's native libraries loaded by [GameLoader]. Because the game and the launcher live in
 * one process, [ModuleManager] can hand the modules a [GameHost] that draws on this window and sends
 * key presses to the game.
 */
class FadeMinecraftActivity : MojangMainActivity() {

    private var install: GameInstall? = null
    private var host: GameHost? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        val pkg = intent.getStringExtra(EXTRA_PACKAGE) ?: Edition.Release.pkg
        try {
            // Normally the launcher already did this in the background; this covers a restored process.
            val game = GameLoader.current?.takeIf { it.packageName == pkg } ?: GameLoader.prepare(applicationContext, pkg)
            GameLoader.loadNative(game)
            install = game
        } catch (t: Throwable) {
            Log.e(TAG, "Could not start Minecraft", t)
            Toast.makeText(this, "Could not start Minecraft: ${t.message}", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) intent.putExtra("DISABLE_SPLASH_SCREEN", true)
        runCatching { GameNative.installFpsHook() }
        super.onCreate(savedInstanceState)
    }

    override fun onResume() {
        super.onResume()
        if (host == null) {
            AppSettings.init(applicationContext)   // no-op when the launcher already did it
            host = GameHost(this).also { ModuleManager.gameStarted(it) }
            // The game is up: remember that this Minecraft version works with Fade.
            install?.let { GameCompat.markWorking(applicationContext, it.packageName, it.versionName) }
        }
    }

    /** Game thread, ~20 times per second. Modules must not touch views from here. */
    override fun tick() {
        super.tick()
        ModuleManager.gameTick()
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        ModuleManager.gameTouch(event)
        return super.dispatchTouchEvent(event)
    }

    override fun getAssets(): AssetManager = install?.assets ?: super.getAssets()

    override fun onDestroy() {
        ModuleManager.gameStopped()
        host?.destroy()
        host = null
        super.onDestroy()
        // The game's native state cannot be started twice in one process: reopen the launcher in a fresh one.
        startActivity(
            Intent(applicationContext, com.fade.client.MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        finishAndRemoveTask()
        Process.killProcess(Process.myPid())
    }

    companion object {
        private const val TAG = "FadeMinecraft"
        const val EXTRA_PACKAGE = "fade_game_package"
    }
}
