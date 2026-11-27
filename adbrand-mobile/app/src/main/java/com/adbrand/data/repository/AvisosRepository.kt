package com.adbrand.data.repository

import com.adbrand.core.network.Resultado
import com.adbrand.domain.model.BandejaAvisos

// La campanita de avisos: contrato para probar la pantalla sin red.
interface AvisosRepository {

    suspend fun bandeja(): Resultado<BandejaAvisos>

    suspend fun marcarLeido(id: Long): Resultado<Unit>

    suspend fun marcarTodos(): Resultado<Unit>
}
