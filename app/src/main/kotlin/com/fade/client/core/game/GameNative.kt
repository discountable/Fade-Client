package com.fade.client.core.game

import android.util.Log

/**
 * JNI entry points of the two small native libraries Fade ships for the in-process game:
 *  - libfadeloader.so: forwards GameActivity_onCreate to the game's libminecraftpe.so
 *  - libfadegame.so: counts rendered frames (eglSwapBuffers hook) for the FPS module
 */
object GameNative {
    private const val TAG = "FadeGameNative"

    @Volatile private var fpsHookInstalled = false

    private fun tryLoad(name: String): Boolean = try {
        System.loadLibrary(name); true
    } catch (t: Throwable) {
        Log.w(TAG, "lib$name.so unavailable: ${t.message}"); false
    }

    @JvmStatic private external fun nativeSetGameLibPath(path: String)
    @JvmStatic private external fun nativeInstallFpsHook(): Boolean
    @JvmStatic private external fun nativeFrameCount(): Long

    /** Tells libfadeloader.so exactly which file is the game's library. Safe to skip: it falls back to the soname. */
    fun setGameLibPath(path: String) {
        if (tryLoad("fadeloader")) runCatching { nativeSetGameLibPath(path) }
    }

    /** Hooks eglSwapBuffers. Call once the game's graphics library exists; returns false if it failed. */
    fun installFpsHook(): Boolean {
        if (fpsHookInstalled) return true
        if (!tryLoad("fadegame")) return false
        fpsHookInstalled = runCatching { nativeInstallFpsHook() }.getOrDefault(false)
        return fpsHookInstalled
    }

    /** Total frames presented by the game since the hook was installed. */
    fun frameCount(): Long = if (fpsHookInstalled) runCatching { nativeFrameCount() }.getOrDefault(0L) else 0L
}
