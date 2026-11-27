package com.adbrand.domain.model

// Interacciones del periodo: clics en "Pide por WhatsApp" (lo que hacen los clientes) y copias, compartidos y
// descargas (lo que hace el dueño), con los anuncios que más movimiento tuvieron.
data class MetricasInteracciones(
    val total: Long = 0,
    val clicsWhatsapp: Long = 0,
    val copiados: Long = 0,
    val compartidos: Long = 0,
    val descargas: Long = 0,
    val destacados: List<AnuncioConInteracciones> = emptyList()
)

data class AnuncioConInteracciones(
    val contenidoId: Long,
    val titulo: String,
    val clicsWhatsapp: Long,
    val total: Long
)
