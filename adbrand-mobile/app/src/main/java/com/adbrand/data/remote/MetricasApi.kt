package com.adbrand.data.remote

import com.adbrand.core.network.ClienteApi
import com.adbrand.core.network.RespuestaHttp
import com.adbrand.domain.model.RangoFechas

// HU 57: GET /api/metricas/contenido. HU 58: GET /api/metricas/publicaciones.
// HU 60: los dos aceptan ?desde=AAAA-MM-DD&hasta=AAAA-MM-DD; las fechas vacías no se mandan.
object MetricasApi {

    suspend fun contenido(rango: RangoFechas): Result<RespuestaHttp> =
        ClienteApi.ejecutarAsync("GET", "metricas/contenido" + consulta(rango))

    suspend fun publicaciones(rango: RangoFechas): Result<RespuestaHttp> =
        ClienteApi.ejecutarAsync("GET", "metricas/publicaciones" + consulta(rango))

    // Interacciones: GET /api/metricas/interacciones y POST para avisar que el dueño copió o compartió un anuncio.
    suspend fun interacciones(rango: RangoFechas): Result<RespuestaHttp> =
        ClienteApi.ejecutarAsync("GET", "metricas/interacciones" + consulta(rango))

    suspend fun registrarInteraccion(contenidoId: Long, tipo: String, red: String?): Result<RespuestaHttp> =
        ClienteApi.ejecutarAsync(
            "POST",
            "metricas/interacciones",
            org.json.JSONObject().put("contenidoId", contenidoId).put("tipo", tipo).put("red", red ?: org.json.JSONObject.NULL)
                .toString()
        )

    internal fun consulta(rango: RangoFechas): String {
        val partes = listOfNotNull(
            rango.desde?.let { "desde=$it" },
            rango.hasta?.let { "hasta=$it" }
        )
        return if (partes.isEmpty()) "" else "?" + partes.joinToString("&")
    }
}
