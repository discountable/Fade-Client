package com.fade.client.core.network

import com.fade.client.data.Friend
import com.fade.client.data.FriendsData
import com.fade.client.data.SessionStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Cliente de Supabase (Auth + funciones RPC) sin librerías externas. */
class FadeApi(private val store: SessionStore) {
    class ApiException(val code: Int, message: String) : Exception(message)

    private val usernameRe = Regex("^[A-Za-z0-9_]{3,16}$")

    private suspend fun http(method: String, path: String, body: JSONObject?, bearer: String?): Pair<Int, String> =
        withContext(Dispatchers.IO) {
            val conn = URL(SupabaseConfig.URL + path).openConnection() as HttpURLConnection
            try {
                conn.requestMethod = method
                conn.connectTimeout = 10_000
                conn.readTimeout = 10_000
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setRequestProperty("apikey", SupabaseConfig.ANON_KEY)
                bearer?.let { conn.setRequestProperty("Authorization", "Bearer $it") }
                if (body != null) {
                    conn.doOutput = true
                    conn.outputStream.use { it.write(body.toString().toByteArray()) }
                }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                code to (stream?.bufferedReader()?.use { it.readText() } ?: "")
            } finally {
                conn.disconnect()
            }
        }

    private fun fail(code: Int, text: String): Nothing {
        val j = try { JSONObject(text) } catch (_: Exception) { JSONObject() }
        val msg = when (j.optString("error_code", j.optString("code", ""))) {
            "invalid_credentials" -> "Usuario o contraseña incorrectos"
            "user_already_exists" -> "Ese nombre de usuario ya existe"
            "weak_password" -> "La contraseña es demasiado débil"
            "over_request_rate_limit" -> "Demasiados intentos, espera un momento"
            else -> j.optString("message", j.optString("msg", j.optString("error_description", "Error del servidor ($code)")))
        }
        throw ApiException(code, msg)
    }

    private fun emailOf(u: String) = "${u.lowercase()}@${SupabaseConfig.EMAIL_DOMAIN}"

    private fun saveTokens(j: JSONObject) {
        store.token = j.getString("access_token")
        store.refreshToken = j.optString("refresh_token", "").ifEmpty { null }
    }

    private fun usernameFrom(j: JSONObject, fallback: String) =
        j.optJSONObject("user")?.optJSONObject("user_metadata")?.optString("username")?.ifEmpty { null } ?: fallback

    // ---------- Auth ----------
    suspend fun register(u: String, p: String): String {
        if (!usernameRe.matches(u)) throw ApiException(400, "El usuario debe tener 3-16 caracteres: letras, números o _")
        if (p.length < 8) throw ApiException(400, "La contraseña debe tener al menos 8 caracteres")
        val body = JSONObject().put("email", emailOf(u)).put("password", p)
            .put("data", JSONObject().put("username", u))
        val (c, t) = http("POST", "/auth/v1/signup", body, null)
        if (c !in 200..299) fail(c, t)
        val j = JSONObject(t)
        if (!j.has("access_token"))
            throw ApiException(400, "Desactiva \"Confirm email\" en Supabase (Authentication > Sign In / Providers > Email)")
        saveTokens(j)
        return usernameFrom(j, u)
    }

    suspend fun login(u: String, p: String): String {
        if (!usernameRe.matches(u)) throw ApiException(401, "Usuario o contraseña incorrectos")
        val body = JSONObject().put("email", emailOf(u)).put("password", p)
        val (c, t) = http("POST", "/auth/v1/token?grant_type=password", body, null)
        if (c !in 200..299) fail(c, t)
        val j = JSONObject(t)
        saveTokens(j)
        return usernameFrom(j, u)
    }

    private suspend fun refresh(): Boolean {
        val rt = store.refreshToken ?: return false
        val (c, t) = http("POST", "/auth/v1/token?grant_type=refresh_token", JSONObject().put("refresh_token", rt), null)
        if (c !in 200..299) return false
        saveTokens(JSONObject(t))
        return true
    }

    // ---------- RPC ----------
    private suspend fun rpc(fn: String, body: JSONObject = JSONObject(), authed: Boolean = true): String {
        val path = "/rest/v1/rpc/$fn"
        if (!authed) {
            val (c, t) = http("POST", path, body, null)
            if (c !in 200..299) fail(c, t)
            return t
        }
        var token = store.token ?: throw ApiException(401, "Inicia sesión de nuevo")
        var (c, t) = http("POST", path, body, token)
        if (c == 401) {
            if (!refresh()) throw ApiException(401, "Inicia sesión de nuevo")
            token = store.token ?: throw ApiException(401, "Inicia sesión de nuevo")
            val retry = http("POST", path, body, token)
            c = retry.first; t = retry.second
        }
        if (c !in 200..299) fail(c, t)
        return t
    }

    suspend fun stats(): Int = rpc("online_count", authed = false).trim().toInt()
    suspend fun heartbeat(): Int = rpc("heartbeat").trim().toInt()

    suspend fun friends(): FriendsData {
        val j = JSONObject(rpc("list_friends"))
        fun names(a: JSONArray) = List(a.length()) { a.getJSONObject(it).getString("username") }
        val fr = j.getJSONArray("friends")
        return FriendsData(
            friends = List(fr.length()) { val o = fr.getJSONObject(it); Friend(o.getString("username"), o.getBoolean("online")) },
            incoming = names(j.getJSONArray("incoming")),
            outgoing = names(j.getJSONArray("outgoing"))
        )
    }

    /** action: "request" | "accept" | "remove" */
    suspend fun friendAction(action: String, username: String) {
        val fn = when (action) {
            "request" -> "send_friend_request"
            "accept" -> "accept_friend"
            else -> "remove_friend"
        }
        rpc(fn, JSONObject().put("target", username))
    }
}
