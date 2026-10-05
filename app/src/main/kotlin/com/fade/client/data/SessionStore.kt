package com.fade.client.data

import android.content.Context

/** Stores the tokens and username to keep the user signed in. */
class SessionStore(ctx: Context) {
    private val sp = ctx.getSharedPreferences("fade_session", Context.MODE_PRIVATE)

    var token: String?
        get() = sp.getString("token", null)
        set(v) { sp.edit().putString("token", v).apply() }

    var refreshToken: String?
        get() = sp.getString("refresh", null)
        set(v) { sp.edit().putString("refresh", v).apply() }

    var username: String?
        get() = sp.getString("username", null)
        set(v) { sp.edit().putString("username", v).apply() }

    fun clear() = sp.edit().clear().apply()
}
ly()
}
