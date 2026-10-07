package com.fade.client.core.discord

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.discord.socialsdk.DiscordSocialSdkInit

/**
 * Rich Presence through Discord's official Social SDK.
 *
 * Only compiled when app/libs/discord_partner_sdk.aar exists (see app/build.gradle.kts). The SDK's API is
 * C++, so the real work lives in src/main/cpp/fadediscord and is reached through [DiscordNative]; this class
 * only handles the token storage and the polling loop.
 *
 * Flow: the first time, Discord opens (app or browser) so you can approve "Fade Client". The access and refresh
 * tokens are then kept in SharedPreferences; the refresh token renews the session when it expires.
 */
class SocialSdkBackend : PresenceBackend {
    override val name = "discord-social-sdk"
    override var why = ""
        private set

    private var activity: Activity? = null
    private var prefs: SharedPreferences? = null
    private var started = false
    private var authRequested = false
    private var lastError = ""
    private var pending: Presence? = null

    override val connected: Boolean
        get() = started && runCatching { DiscordNative.nativeIsReady() }.getOrDefault(false)

    override fun attachActivity(activity: Activity?) { this.activity = activity }

    override fun start(ctx: Context): Boolean {
        if (DiscordConfig.APP_ID == 0L) { why = "Set DiscordConfig.APP_ID to your Discord application's ID."; return false }
        val act = activity
        if (act == null) { why = "Open Fade Client and enable Discord RPC from its screen so Discord can sign you in."; return false }
        return try {
            // The SDK needs an Activity (for its auth flow and Android context) before any native call.
            DiscordSocialSdkInit.setEngineActivity(act)
            if (!DiscordNative.nativeInit(DiscordConfig.APP_ID)) { why = "Discord SDK failed to initialise."; return false }
            val p = ctx.getSharedPreferences("fade_discord", Context.MODE_PRIVATE)
            prefs = p
            val refresh = p.getString("refresh", null)
            val access = p.getString("token", null)
            when {
                refresh != null -> DiscordNative.nativeRefresh(refresh)
                access != null -> DiscordNative.nativeConnectWithToken(access)
                else -> requestAuth()
            }
            started = true
            true
        } catch (t: Throwable) {
            Log.w("FadeDiscord", "start failed", t)
            why = "Discord SDK error: ${t.message}"
            false
        }
    }

    private fun requestAuth() {
        authRequested = true
        DiscordNative.nativeAuthorize()
    }

    override fun tick() {
        if (!started) return
        runCatching {
            DiscordNative.nativeRunCallbacks()

            DiscordNative.nativeTakeTokens()?.let { (access, refresh) ->
                authRequested = false
                prefs?.edit()?.putString("token", access)?.putString("refresh", refresh.ifEmpty { null })?.apply()
            }

            // Saved login is no longer valid (expired/revoked): forget it and ask again, once.
            if (DiscordNative.nativeNeedsAuth() && !authRequested) {
                prefs?.edit()?.remove("token")?.remove("refresh")?.apply()
                requestAuth()
            }

            val err = DiscordNative.nativeLastError()
            if (err.isNotEmpty() && err != lastError) { lastError = err; Log.w("FadeDiscord", err); why = err }

            if (DiscordNative.nativeIsReady()) pending?.let { push(it); pending = null }
        }.onFailure { Log.w("FadeDiscord", "tick failed", it) }
    }

    override fun update(p: Presence) {
        if (!started) return
        if (DiscordNative.nativeIsReady()) push(p) else pending = p
    }

    private fun push(p: Presence) {
        DiscordNative.nativeUpdatePresence(
            p.details, p.state, p.startMs ?: 0L,
            p.largeImage, p.largeText, p.smallImage, p.smallText
        )
    }

    override fun clear() { pending = null; if (started) runCatching { DiscordNative.nativeClearPresence() } }

    override fun stop() {
        if (!started) return
        started = false
        pending = null
        runCatching { DiscordNative.nativeShutdown() }
    }
}
