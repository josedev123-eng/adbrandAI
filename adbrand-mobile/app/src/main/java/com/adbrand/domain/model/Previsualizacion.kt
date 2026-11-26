package com.adbrand.domain.model

// HU 45 y 46: el kit más reciente, los anuncios y el formato en que se dibujan en la previsualización.
data class LogoMarca(
    val texto: String = "",
    val forma: String = "REDONDEADO",
    val colorFondo: String = "#4F46E5",
    val colorTexto: String = "#FFFFFF",
    val tipografia: String = ""
)

// HU 62 y 64: el anuncio listo para publicar (texto con hashtags y WhatsApp) y lo que conviene corregir
// según las reglas de publicidad de INDECOPI (titulo + detalle; vacío si está todo bien).
// videoDisponible: el video para Reels y Estados es de los planes de pago (false con el plan gratis).
// HU 10: "red" es la red de este texto y "redes" las que tienen su versión lista (cambiar no gasta tokens).
data class ListoParaPublicar(
    val texto: String,
    val observaciones: List<Pair<String, String>> = emptyList(),
    val videoDisponible: Boolean = true,
    val red: String? = null,
    val redes: List<String> = emptyList()
)

// HU 66: video con IA (plan Premium, 3 al mes). motivo: "PLAN" (no tiene el plan) o "LIMITE" (ya usó los del mes).
data class DisponibilidadVideoIa(
    val disponible: Boolean,
    val motivo: String?,
    val usados: Int,
    val limite: Int
) {
    val quedan: Int get() = (limite - usados).coerceAtLeast(0)
}

// Un video con IA en curso: estado CREANDO, LISTO o FALLIDO.
data class VideoIa(
    val id: Long,
    val estado: String,
    val progreso: Int? = null,
    val error: String? = null,
    val usados: Int = 0,
    val limite: Int = 3
)

data class KitMarca(
    val id: Long? = null,
    val nombreNegocio: String = "",
    val sector: String = "",
    val logoConcepto: String = "",
    val tipografiaPrimaria: String = "",
    val tipografiaSecundaria: String = "",
    val paletaColores: String = "",
    val vozMarca: String = "",
    val logoDiseno: LogoMarca? = null,
    // Identidad de marca (V70): eslogan elegido y propuestas, y el logo como imagen (data URL) y su origen.
    val eslogan: String = "",
    val esloganOpciones: List<String> = emptyList(),
    val logoImagen: String? = null,
    val logoOrigen: String? = null,
    // V77: el kit que usan los anuncios (uno solo por cuenta).
    val activo: Boolean = false
)

// HU 46: textoAjustado es el texto que entra en el formato elegido; recortado = se acortó con "…".
data class Anuncio(
    val id: Long? = null,
    val texto: String = "",
    val textoAjustado: String = texto,
    val recortado: Boolean = false,
    val redSocial: String = "INSTAGRAM",
    val tono: String = "CERCANO",
    val estado: String = "APROBADO",
    val fechaCreacion: String = ""
)

// HU 46: formato de la previsualización (cuadrado = publicación, vertical = historia, horizontal).
data class FormatoVista(
    val codigo: String = "CUADRADO",
    val nombre: String = "Cuadrado",
    val uso: String = "Publicación",
    val ancho: Int = 1080,
    val alto: Int = 1080,
    val maxCaracteres: Int = 125
)

data class Previsualizacion(
    val kit: KitMarca? = null,
    val anuncios: List<Anuncio> = emptyList(),
    val formato: FormatoVista = FormatoVista()
)
