package com.fade.client.core.discord

import android.app.Activity
import android.content.Context
import android.util.Log

/** Data Fade publishes to Discord. */
data class Presence(
    val details: String,
    val state: String? = null,
    val startMs: Long? = null,
    val largeImage: String = DiscordConfig.LARGE_IMAGE,
    val largeText: String = "Fade Client",
    val smallImage: String? = null,
    val smallText: String? = null
)

interface PresenceBackend {
    val name: String
    fun start(ctx: Context): Boolean
    val why: String
    /** The Social SDK needs an Activity (auth flow + Android context) before it can start. */
    fun attachActivity(activity: Activity?) {}
    /** True once Discord accepted the session and presence can be published. */
    val connected: Boolean get() = false
    fun tick() {}
    fun update(p: Presence)
    fun clear()
    fun stop()
}

class LogBackend(override val why: String) : PresenceBackend {
    override val name = "log-only"
    override fun start(ctx: Context) = false
    override fun update(p: Presence) { Log.i("FadeDiscord", "would show: $p") }
    override fun clear() {}
    override fun stop() {}
}

object PresenceBackends {
    fun create(): PresenceBackend = try {
        Class.forName("com.fade.client.core.discord.SocialSdkBackend")
            .getDeclaredConstructor().newInstance() as PresenceBackend
    } catch (_: ClassNotFoundException) {
        LogBackend("Discord Social SDK is not installed. Put discord_partner_sdk.aar in app/libs.")
    } catch (t: Throwable) {
        LogBackend("Could not start the Discord backend: ${t.message}")
    }
}
