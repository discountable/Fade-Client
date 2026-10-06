package com.fade.client.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fade.client.core.network.FadeApi
import com.fade.client.data.FriendsData
import com.fade.client.data.SessionStore
import com.fade.client.data.SkinStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException

/** Session, friends and online-user state. Refreshes every 30 s while the app is open. */
class SessionViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SessionStore(app)
    private val api = FadeApi(store)
    private val skinStore = SkinStore(app)

    var username by mutableStateOf(store.username); private set
    var skin by mutableStateOf(skinStore.skin); private set
    var onlineCount by mutableStateOf<Int?>(null); private set
    var friends by mutableStateOf(FriendsData()); private set
    var loading by mutableStateOf(false); private set
    var message by mutableStateOf<String?>(null); private set

    init {
        viewModelScope.launch {
            while (isActive) {
                silentRefresh()
                delay(30_000)
            }
        }
    }

    fun clearMessage() { message = null }

    fun chooseSkin(value: String) { skin = value; skinStore.skin = value }

    private suspend fun refreshInternal() {
        if (store.token == null) {
            onlineCount = api.stats()
            return
        }
        onlineCount = api.heartbeat()
        friends = api.friends()
    }

    private suspend fun silentRefresh() {
        try { refreshInternal() }
        catch (e: FadeApi.ApiException) { if (e.code == 401) endSession() }
        catch (_: Exception) { /* offline: retried on the next cycle */ }
    }

    private fun endSession() {
        store.clear(); username = null; friends = FriendsData()
    }

    private fun launchAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            loading = true; message = null
            try { block() }
            catch (e: FadeApi.ApiException) { message = e.message; if (e.code == 401 && store.token != null) endSession() }
            catch (_: IOException) { message = "Can't reach the server" }
            catch (_: Exception) { message = "Something went wrong" }
            finally { loading = false }
        }
    }

    private suspend fun saveSession(name: String) {
        store.username = name; username = name
        silentRefresh()
    }

    fun login(u: String, p: String) = launchAction { saveSession(api.login(u.trim(), p)) }
    fun register(u: String, p: String) = launchAction { saveSession(api.register(u.trim(), p)) }

    fun logout() {
        endSession()
        viewModelScope.launch { silentRefresh() }
    }

    fun addFriend(name: String) = friendAction("request", name.trim(), "Request sent to ${name.trim()}")
    fun acceptFriend(name: String) = friendAction("accept", name, "$name is now your friend")
    fun removeFriend(name: String) = friendAction("remove", name, null)

    private fun friendAction(action: String, name: String, ok: String?) {
        if (store.token == null || name.isEmpty()) return
        launchAction {
            api.friendAction(action, name)
            friends = api.friends()
            message = ok
        }
    }
}
