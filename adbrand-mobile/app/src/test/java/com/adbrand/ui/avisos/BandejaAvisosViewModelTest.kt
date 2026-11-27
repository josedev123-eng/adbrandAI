package com.adbrand.ui.avisos

import com.adbrand.core.network.Resultado
import com.adbrand.data.repository.AvisosRepository
import com.adbrand.domain.model.AvisoUsuario
import com.adbrand.domain.model.BandejaAvisos
import com.adbrand.ui.avisos.screens.fechaCortaAviso
import com.adbrand.ui.avisos.viewmodel.BandejaAvisosViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

// La campanita del móvil: carga los avisos, al abrir uno lo marca leído y "Marcar todos" deja el contador en cero.
@OptIn(ExperimentalCoroutinesApi::class)
class BandejaAvisosViewModelTest {

    private val despachador = StandardTestDispatcher()

    @Before
    fun preparar() = Dispatchers.setMain(despachador)

    @After
    fun limpiar() = Dispatchers.resetMain()

    private class AvisosFalso : AvisosRepository {
        val leidos = mutableListOf<Long>()
        var todos = false

        override suspend fun bandeja() = Resultado.Exito(
            BandejaAvisos(
                sinLeer = 2,
                avisos = listOf(
                    AvisoUsuario(1, "ANUNCIO_SUGERIDO", "Tu anuncio para Navidad está listo", "Revísalo.", "misAnuncios", false, "2026-12-20T10:00:00"),
                    AvisoUsuario(2, "TOKENS", "Ya usaste el 80 %", "Te queda poco.", "planes", false, "2026-12-19T09:30:00")
                )
            )
        )

        override suspend fun marcarLeido(id: Long): Resultado<Unit> {
            leidos += id
            return Resultado.Exito(Unit)
        }

        override suspend fun marcarTodos(): Resultado<Unit> {
            todos = true
            return Resultado.Exito(Unit)
        }
    }

    @Test
    fun cargaYAlAbrirUnAvisoLoMarcaLeido() = runTest(despachador) {
        val repositorio = AvisosFalso()
        val viewModel = BandejaAvisosViewModel(repositorio)
        viewModel.cargar()
        advanceUntilIdle()
        assertEquals(2L, viewModel.estado.value.bandeja.sinLeer)

        viewModel.abrir(viewModel.estado.value.bandeja.avisos.first())
        advanceUntilIdle()

        assertEquals(1L, viewModel.estado.value.bandeja.sinLeer)
        assertEquals(listOf(1L), repositorio.leidos)
        assertTrue(viewModel.estado.value.bandeja.avisos.first().leido)
    }

    @Test
    fun marcarTodosDejaElContadorEnCero() = runTest(despachador) {
        val repositorio = AvisosFalso()
        val viewModel = BandejaAvisosViewModel(repositorio)
        viewModel.cargar()
        advanceUntilIdle()

        viewModel.leerTodos()
        advanceUntilIdle()

        assertEquals(0L, viewModel.estado.value.bandeja.sinLeer)
        assertTrue(viewModel.estado.value.bandeja.avisos.all { it.leido })
        assertTrue(repositorio.todos)
    }

    @Test
    fun laFechaSeMuestraCorta() {
        assertEquals("20/12 10:00", fechaCortaAviso("2026-12-20T10:00:00"))
    }
}
