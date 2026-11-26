package com.adbrand.ui.kit

import com.adbrand.core.network.Resultado
import com.adbrand.data.repository.DatosKitMarca
import com.adbrand.data.repository.KitMarcaRepository
import com.adbrand.data.repository.PerfilRepository
import com.adbrand.domain.model.KitMarca
import com.adbrand.domain.model.PerfilNegocio
import com.adbrand.ui.kit.viewmodel.KitMarcaViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

// Kit activo (V77): el móvil muestra el kit activo (no el de id mayor) y deja usar otro.
@OptIn(ExperimentalCoroutinesApi::class)
class KitActivoMovilTest {

    private val despachador = StandardTestDispatcher()

    @Before
    fun preparar() = Dispatchers.setMain(despachador)

    @After
    fun terminar() = Dispatchers.resetMain()

    private val clasico = KitMarca(id = 1L, nombreNegocio = "Panadería clásica", activo = true)
    private val moderno = KitMarca(id = 2L, nombreNegocio = "Panadería moderna", activo = false)

    private inner class KitsFalsos : KitMarcaRepository {
        var activado: Long? = null
        override suspend fun actual(): Resultado<KitMarca?> = Resultado.Exito(clasico)
        override suspend fun listar(): Resultado<List<KitMarca>> = Resultado.Exito(listOf(clasico, moderno))
        override suspend fun activar(kitId: Long): Resultado<KitMarca> {
            activado = kitId
            return Resultado.Exito(moderno.copy(activo = true))
        }
        override suspend fun generar(datos: DatosKitMarca): Resultado<KitMarca> = Resultado.Error("no")
        override suspend fun proponerLogos(kitId: Long): Resultado<List<String>> = Resultado.Error("no")
        override suspend fun guardarLogo(kitId: Long, dataUrl: String, origen: String): Resultado<KitMarca> = Resultado.Error("no")
        override suspend fun elegirEslogan(kitId: Long, eslogan: String): Resultado<KitMarca> = Resultado.Error("no")
        override suspend fun manualPdf(kitId: Long): Resultado<ByteArray> = Resultado.Error("no")
    }

    private object PerfilFalso : PerfilRepository {
        override suspend fun obtener(): Resultado<PerfilNegocio> = Resultado.Error("sin perfil")
        override suspend fun guardar(perfil: PerfilNegocio): Resultado<PerfilNegocio> = Resultado.Error("no")
    }

    @Test
    fun muestraElKitActivoYDejaUsarOtro() = runTest {
        val kits = KitsFalsos()
        val viewModel = KitMarcaViewModel(kits, PerfilFalso)
        viewModel.cargar()
        advanceUntilIdle()
        assertEquals("Panadería clásica", viewModel.estado.value.kit?.nombreNegocio)
        assertEquals(2, viewModel.estado.value.kits.size)

        viewModel.usarKit(2L)
        advanceUntilIdle()

        assertEquals(2L, kits.activado)
        assertEquals("Panadería moderna", viewModel.estado.value.kit?.nombreNegocio)
        assertEquals(listOf(false, true), viewModel.estado.value.kits.map { it.activo })
    }
}
