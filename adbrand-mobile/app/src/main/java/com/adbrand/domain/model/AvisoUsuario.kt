package com.adbrand.domain.model

// Un aviso de la campanita (los mismos de la web): anuncio listo, recordatorios, tokens, pagos, moderador, cuenta.
// "pantalla": a dónde lleva (misAnuncios, calendario, planes, cuenta, inicio).
data class AvisoUsuario(
    val id: Long,
    val tipo: String,
    val titulo: String,
    val cuerpo: String,
    val pantalla: String?,
    val leido: Boolean,
    val fecha: String
)

data class BandejaAvisos(
    val sinLeer: Long = 0,
    val avisos: List<AvisoUsuario> = emptyList()
)
