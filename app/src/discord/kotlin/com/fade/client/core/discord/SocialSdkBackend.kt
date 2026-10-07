package com.fade.client.core.discord

import android.app.Activity as AndroidActivity
import android.content.Context
import android.util.Log
import com.discord.socialsdk.*

/**
 * Rich Presence through Discord's official Social SDK.
 *
 * This file is only compiled when app/libs/discord_partner_sdk.aar exists (see app/build.gradle.kts).
 * !! It was written from memory of the SDK's API and could NOT be compiled or run when it was made. !!
 * Class and method names may differ in the SDK version you download: compare with the "Discord Social SDK"
 * docs (Android / Rich Presence) and adjust. Everything else in Fade (what to show, when) is in
 * DiscordRpcModule and does not depend on this file.
 *
 * Flow: the first time, Discord opens (browser or app) so you can approve "Fade Client"; the token is then
 * kept in SharedPreferences and reused.
 */
class SocialSdkBackend : PresenceBackend {
    override val name = "discord-social-sdk"
    override var why = ""
        private set

    private var client: Client? = null
    @Volatile private var ready = false
    private var pending: Presence? = null

    override fun start(ctx: Context): Boolean {
        if (DiscordConfig.APP_ID == 0L) { why = "Set DiscordConfig.APP_ID to your Discord application's ID."; return false }
        return try {
            val activity = ctx.let { (it as? AndroidActivity) }
            if (activity != null) DiscordSocialSdkInit.setEngineActivity(activity)
            val c = Client()
            c.setApplicationId(DiscordConfig.APP_ID)
            c.setStatusChangedCallback { status, _, _ ->
                ready = status == Client.Status.Ready
                if (ready) pending?.let { push(it) }
            }
            val prefs = ctx.getSharedPreferences("fade_discord", Context.MODE_PRIVATE)
            val saved = prefs.getString("token", null)
            if (saved != null) {
                c.updateToken(AuthorizationTokenType.Bearer, saved) { c.connect() }
            } else {
                authorize(c, prefs)
            }
            client = c
            true
        } catch (t: Throwable) {
            Log.w("FadeDiscord", "start failed", t)
            why = "Discord SDK error: ${t.message}"
            false
        }
    }

    private fun authorize(c: Client, prefs: android.content.SharedPreferences) {
        val verifier = c.createAuthorizationCodeVerifier()
        val args = AuthorizationArgs()
        args.setClientId(DiscordConfig.APP_ID)
        args.setScopes(Client.getDefaultPresenceScopes())
        args.setCodeChallenge(verifier.challenge())
        c.authorize(args) { result, code, redirectUri ->
            if (!result.successful()) { Log.w("FadeDiscord", "authorize: ${result.error()}"); return@authorize }
            c.getToken(DiscordConfig.APP_ID, code, verifier.verifier(), redirectUri) { r, access, _, _, _, _ ->
                if (!r.successful()) return@getToken
                prefs.edit().putString("token", access).apply()
                c.updateToken(AuthorizationTokenType.Bearer, access) { c.connect() }
            }
        }
    }

    override fun tick() { runCatching { Client.runCallbacks() } }

    override fun update(p: Presence) {
        pending = p
        if (ready) push(p)
    }

    private fun push(p: Presence) {
        val c = client ?: return
        val a = Activity()
        a.setType(ActivityTypes.Playing)
        a.setDetails(p.details)
        p.state?.let { a.setState(it) }
        val assets = ActivityAssets()
        assets.setLargeImage(p.largeImage)
        assets.setLargeText(p.largeText)
        p.smallImage?.let { assets.setSmallImage(it) }
        p.smallText?.let { assets.setSmallText(it) }
        a.setAssets(assets)
        p.startMs?.let { start -> val t = ActivityTimestamps(); t.setStart(start); a.setTimestamps(t) }
        c.updateRichPresence(a) { r -> if (!r.successful()) Log.w("FadeDiscord", "update: ${r.error()}") }
    }

    override fun clear() { pending = null; runCatching { client?.clearRichPresence() } }
    override fun stop() { ready = false; client = null }
}
