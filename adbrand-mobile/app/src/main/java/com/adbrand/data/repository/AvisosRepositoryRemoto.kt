package com.adbrand.data.repository

import com.adbrand.core.network.RespuestaHttp
import com.adbrand.core.network.Resultado
import com.adbrand.data.remote.AvisosApi
import com.adbrand.domain.model.AvisoUsuario
import com.adbrand.domain.model.BandejaAvisos
import java.io.IOException
import org.json.JSONObject

// Lee la bandeja de avisos que devuelve Spring: { sinLeer, avisos: [{ id, tipo, titulo, cuerpo, pantalla, leido, fecha }] }.
class AvisosRepositoryRemoto : AvisosRepository {

    override suspend fun bandeja(): Resultado<BandejaAvisos> {
        val respuesta = AvisosApi.bandeja().getOrElse { return errorDeRed(it) }
        if (!respuesta.esExitosa) return error(respuesta, "No se pudieron cargar tus avisos.")
        return runCatching { Resultado.Exito(bandejaDesde(JSONObject(respuesta.cuerpo))) }
            .getOrElse { Resultado.Error("El servidor devolvió una respuesta inesperada.") }
    }

    override suspend fun marcarLeido(id: Long): Resultado<Unit> {
        val respuesta = AvisosApi.marcarLeido(id).getOrElse { return errorDeRed(it) }
        return if (respuesta.esExitosa) Resultado.Exito(Unit) else error(respuesta, "No se pudo marcar el aviso.")
    }

    override suspend fun marcarTodos(): Resultado<Unit> {
        val respuesta = AvisosApi.marcarTodos().getOrElse { return errorDeRed(it) }
        return if (respuesta.esExitosa) Resultado.Exito(Unit) else error(respuesta, "No se pudieron marcar los avisos.")
    }

    internal fun bandejaDesde(json: JSONObject): BandejaAvisos {
        val lista = json.optJSONArray("avisos")
        val avisos = buildList {
            if (lista != null) {
                for (i in 0 until lista.length()) {
                    val a = lista.getJSONObject(i)
                    add(
                        AvisoUsuario(
                            id = a.optLong("id"),
                            tipo = a.optString("tipo"),
                            titulo = a.optString("titulo"),
                            cuerpo = a.optString("cuerpo"),
                            pantalla = a.optString("pantalla").takeIf { it.isNotBlank() && it != "null" },
                            leido = a.optBoolean("leido"),
                            fecha = a.optString("fecha")
                        )
                    )
                }
            }
        }
        return BandejaAvisos(sinLeer = json.optLong("sinLeer"), avisos = avisos)
    }

    private fun error(respuesta: RespuestaHttp, porDefecto: String): Resultado.Error {
        val mensaje = runCatching { JSONObject(respuesta.cuerpo).optString("mensaje") }.getOrNull()?.takeIf { it.isNotBlank() }
        return Resultado.Error(
            mensaje ?: if (respuesta.codigo == 401) "Tu sesión venció. Vuelve a iniciar sesión." else porDefecto,
            respuesta.codigo
        )
    }

    private fun errorDeRed(error: Throwable): Resultado.Error = Resultado.Error(
        if (error is IOException) "No se pudo conectar con el servidor. Revisa tu conexión."
        else "Ocurrió un error inesperado."
    )
}
