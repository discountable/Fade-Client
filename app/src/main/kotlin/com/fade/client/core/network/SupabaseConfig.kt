package com.fade.client.core.network

object SupabaseConfig {
    /** Supabase > Project Settings > API > Project URL (sin / al final). */
    const val URL = "https://TU-PROYECTO.supabase.co"

    /** Clave pública: "anon" (o "publishable"). Es segura en la app porque los datos están protegidos por permisos. */
    const val ANON_KEY = "PEGA_AQUI_TU_ANON_KEY"

    /** Supabase pide un correo; se genera uno interno a partir del nombre de usuario. No se envía nada a ese correo. */
    const val EMAIL_DOMAIN = "users.fadeclient.app"
}
