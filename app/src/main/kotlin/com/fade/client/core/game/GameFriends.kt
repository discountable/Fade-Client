package com.fade.client.core.game

import android.content.Context
import com.fade.client.core.network.FadeApi
import com.fade.client.data.FriendsData
import com.fade.client.data.SessionStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * Friends list for the in-game panel. Uses the same account and API as the launcher's Friends tab
 * (session saved by [SessionStore]); refreshes every 30 s while the panel is open.
 */
class GameFriends(ctx: Context, private val onChange: () -> Unit) {
    private val store = SessionStore(ctx.applicationContext)
    private val api = FadeApi(store)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null

    var data = FriendsData(); private set
    var message: String? = null; private set
    var loading = false; private set
    val signedIn: Boolean get() = store.token != null

    fun start() {
        job?.cancel()
        job = scope.launch {
            while (isActive) {
                refresh()
                delay(30_000)
            }
        }
    }

    fun stop() { job?.cancel(); job = null }

    fun destroy() { stop(); scope.coroutineContext[Job]?.cancel() }

    private suspend fun refresh() {
        if (!signedIn) { onChange(); return }
        try { data = api.friends() }
        catch (e: FadeApi.ApiException) { message = e.message }
        catch (_: Exception) { /* offline: try again next cycle */ }
        onChange()
    }

    fun reload() { scope.launch { refresh() } }

    /** action: "request" | "accept" | "remove" */
    fun act(action: String, name: String, ok: String?) {
        val n = name.trim()
        if (!signedIn || n.isEmpty() || loading) return
        scope.launch {
            loading = true; message = null; onChange()
            try {
                api.friendAction(action, n)
                data = api.friends()
                message = ok
            } catch (e: FadeApi.ApiException) { message = e.message }
            catch (_: IOException) { message = "Can't reach the server" }
            catch (_: Exception) { message = "Something went wrong" }
            finally { loading = false; onChange() }
        }
    }

    fun add(name: String) = act("request", name, "Request sent to ${name.trim()}")
    fun accept(name: String) = act("accept", name, "$name is now your friend")
    fun remove(name: String) = act("remove", name, null)
}
