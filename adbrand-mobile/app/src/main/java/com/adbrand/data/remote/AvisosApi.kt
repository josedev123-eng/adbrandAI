package com.adbrand.data.remote

import com.adbrand.core.network.ClienteApi
import com.adbrand.core.network.RespuestaHttp

// La campanita: GET /api/avisos, POST /api/avisos/{id}/leido y POST /api/avisos/leidos (los mismos que la web).
object AvisosApi {

    suspend fun bandeja(): Result<RespuestaHttp> = ClienteApi.ejecutarAsync("GET", "avisos")

    suspend fun marcarLeido(id: Long): Result<RespuestaHttp> =
        ClienteApi.ejecutarAsync("POST", "avisos/$id/leido", "{}")

    suspend fun marcarTodos(): Result<RespuestaHttp> = ClienteApi.ejecutarAsync("POST", "avisos/leidos", "{}")
}
