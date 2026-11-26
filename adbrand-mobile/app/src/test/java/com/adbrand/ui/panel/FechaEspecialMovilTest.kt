package com.adbrand.ui.panel

import com.adbrand.core.network.Resultado
import com.adbrand.data.repository.AnunciosAutomaticosRepository
import com.adbrand.data.repository.FechaEspecial
import com.adbrand.ui.panel.viewmodel.FechaEspecialViewModel
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

// HU 35: "🎁 Faltan N días para Navidad": "Sí, prepáralo" enciende la función y pide el producto; "Cerrar" no vuelve.
@OptIn(ExperimentalCoroutinesApi::class)
class FechaEspecialMovilTest {

    private val despachador = StandardTestDispatcher()

    @Before
    fun preparar() = Dispatchers.setMain(despachador)

    @After
    fun terminar() = Dispatchers.resetMain()

    private class Falso : AnunciosAutomaticosRepository {
        var encendido = false
        var producto: Pair<String, String>? = null
        var cerrado: String? = null
        override suspend fun fechaQueSeAcerca(): Resultado<FechaEspecial?> =
            Resultado.Exito(FechaEspecial("NAVIDAD", "Navidad", "2026-12-25"))
        override suspend fun encender(): Resultado<Unit> { encendido = true; return Resultado.Exito(Unit) }
        override suspend fun guardarProducto(codigo: String, descripcion: String): Resultado<Unit> {
            producto = codigo to descripcion
            return Resultado.Exito(Unit)
        }
        override suspend fun cerrar(aviso: String): Resultado<Unit> { cerrado = aviso; return Resultado.Exito(Unit) }
    }

    @Test
    fun siPrepararloEnciendeYGuardaLoQueVaAVender() = runTest {
        val falso = Falso()
        val viewModel = FechaEspecialViewModel(falso) { LocalDate.of(2026, 12, 13) }
        viewModel.cargar()
        advanceUntilIdle()
        assertEquals(12L, viewModel.estado.value.dias)

        viewModel.prepararlo()
        advanceUntilIdle()
        assertTrue(falso.encendido)
        assertTrue(viewModel.estado.value.pidiendoProducto)

        viewModel.guardarProducto("Set de perfumes a S/ 89")
        advanceUntilIdle()
        assertEquals("NAVIDAD" to "Set de perfumes a S/ 89", falso.producto)
        assertTrue(viewModel.estado.value.listo)
    }

    @Test
    fun cerrarNoVuelveASalirParaEseFestivo() = runTest {
        val falso = Falso()
        val viewModel = FechaEspecialViewModel(falso) { LocalDate.of(2026, 12, 13) }
        viewModel.cargar()
        advanceUntilIdle()

        viewModel.cerrar()
        advanceUntilIdle()

        assertEquals("NAVIDAD-2026", falso.cerrado)
        assertNull(viewModel.estado.value.fecha)
    }
}
