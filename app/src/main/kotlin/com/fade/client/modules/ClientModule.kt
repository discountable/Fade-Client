package com.fade.client.modules

/** Contrato que deberá cumplir cada módulo del cliente. */
interface ClientModule {
    val id: String
    val name: String
    val description: String
    var enabled: Boolean
}
