package com.adbrand.data.repository

import com.adbrand.core.network.ClienteApi
import com.adbrand.core.network.Resultado
import org.json.JSONArray
import org.json.JSONObject

// HU 35: un festivo de su rubro que se acerca (para la tarjeta "🎁 Faltan N días para…" del Inicio).
data class FechaEspecial(val codigo: String, val nombre: String, val fecha: String)

// HU 35: anuncios automáticos desde el celular (los mismos endpoints que la web).
interface AnunciosAutomaticosRepository {
    // El festivo que se acerca (15 días o menos) si la función está apagada; null si no hay.
    suspend fun fechaQueSeAcerca(): Resultado<FechaEspecial?>
    // Enciende "Prepárame los anuncios de cada fecha especial" (todos los festivos marcados).
    suspend fun encender(): Resultado<Unit>
    // Lo que va a vender ese día.
    suspend fun guardarProducto(codigo: String, descripcion: String): Resultado<Unit>
    // "Cerrar": no vuelve a salir para ese festivo ("NAVIDAD-2026").
    suspend fun cerrar(aviso: String): Resultado<Unit>
}

class AnunciosAutomaticosRepositoryRemoto : AnunciosAutomaticosRepository {

    override suspend fun fechaQueSeAcerca(): Resultado<FechaEspecial?> {
        val respuesta = ClienteApi.ejecutarAsync("GET", "anuncios-automaticos/sugerencia")
            .getOrElse { return AnuncioJson.errorDeRed(it) }
        if (!respuesta.esExitosa) return Resultado.Exito(null)
        return runCatching {
            val fecha = JSONObject(respuesta.cuerpo).optJSONObject("proximaFecha")
            Resultado.Exito(fecha?.let { FechaEspecial(it.getString("codigo"), it.getString("nombre"), it.getString("fecha")) })
        }.getOrElse { Resultado.Exito(null) }
    }

    override suspend fun encender(): Resultado<Unit> {
        val cuerpo = JSONObject().put("activo", true).put("festivosExcluidos", JSONArray()).toString()
        return sinCuerpo(ClienteApi.ejecutarAsync("PUT", "anuncios-automaticos", cuerpo), "No se pudo encender.")
    }

    override suspend fun guardarProducto(codigo: String, descripcion: String): Resultado<Unit> {
        val cuerpo = JSONObject().put("descripcion", descripcion.trim()).toString()
        return sinCuerpo(ClienteApi.ejecutarAsync("PUT", "anuncios-automaticos/productos/$codigo", cuerpo), "No se pudo guardar tu producto.")
    }

    override suspend fun cerrar(aviso: String): Resultado<Unit> {
        val cuerpo = JSONObject().put("aviso", aviso).toString()
        return sinCuerpo(ClienteApi.ejecutarAsync("POST", "anuncios-automaticos/avisos-cerrados", cuerpo), "No se pudo cerrar.")
    }

    private fun sinCuerpo(resultado: Result<com.adbrand.core.network.RespuestaHttp>, mensaje: String): Resultado<Unit> {
        val respuesta = resultado.getOrElse { return AnuncioJson.errorDeRed(it) }
        return if (respuesta.esExitosa) Resultado.Exito(Unit) else AnuncioJson.error(respuesta, mensaje)
    }
}
