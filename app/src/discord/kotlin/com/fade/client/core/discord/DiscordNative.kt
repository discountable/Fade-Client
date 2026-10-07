package com.fade.client.core.discord

/**
 * JNI side of the Discord Social SDK (see src/main/cpp/fadediscord). The SDK's own API is C++ only,
 * so Kotlin cannot reference Discord classes such as Client or Activity directly.
 */
object DiscordNative {
    init { System.loadLibrary("fadediscord") }

    external fun nativeInit(appId: Long): Boolean
    external fun nativeRunCallbacks()
    external fun nativeConnectWithToken(token: String)
    external fun nativeRefresh(refreshToken: String)
    external fun nativeAuthorize()
    external fun nativeIsReady(): Boolean
    external fun nativeNeedsAuth(): Boolean
    /** {access, refresh} once after a login/refresh, otherwise null. */
    external fun nativeTakeTokens(): Array<String>?
    external fun nativeLastError(): String
    external fun nativeUpdatePresence(
        details: String?, state: String?, startMs: Long,
        largeImage: String?, largeText: String?, smallImage: String?, smallText: String?
    )
    external fun nativeClearPresence()
    external fun nativeShutdown()
}
