package com.adbrand.ui.panel.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adbrand.core.network.Resultado
import com.adbrand.data.repository.AnunciosAutomaticosRepository
import com.adbrand.data.repository.AnunciosAutomaticosRepositoryRemoto
import com.adbrand.data.repository.FechaEspecial
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// HU 35: "🎁 Faltan N días para [festivo]. ¿Quieres que preparemos tu anuncio?". "Sí, prepáralo" enciende la función
// y pide lo que va a vender ese día. Se puede cerrar y no vuelve a salir para ese festivo.
data class FechaEspecialEstado(
    val fecha: FechaEspecial? = null,
    val dias: Long = 0,
    val pidiendoProducto: Boolean = false,
    val guardando: Boolean = false,
    val listo: Boolean = false,
    val error: String? = null
)

class FechaEspecialViewModel(
    private val repositorio: AnunciosAutomaticosRepository = AnunciosAutomaticosRepositoryRemoto(),
    private val hoy: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {

    private val _estado = MutableStateFlow(FechaEspecialEstado())
    val estado: StateFlow<FechaEspecialEstado> = _estado.asStateFlow()

    fun cargar() {
        viewModelScope.launch {
            val fecha = (repositorio.fechaQueSeAcerca() as? Resultado.Exito)?.dato
            val dias = fecha?.let { ChronoUnit.DAYS.between(hoy(), LocalDate.parse(it.fecha)) } ?: 0
            _estado.update { it.copy(fecha = fecha, dias = dias) }
        }
    }

    fun prepararlo() {
        viewModelScope.launch {
            _estado.update { it.copy(guardando = true, error = null) }
            when (val resultado = repositorio.encender()) {
                is Resultado.Exito -> _estado.update { it.copy(guardando = false, pidiendoProducto = true) }
                is Resultado.Error -> _estado.update { it.copy(guardando = false, error = resultado.mensaje) }
            }
        }
    }

    fun guardarProducto(descripcion: String) {
        val fecha = _estado.value.fecha ?: return
        if (descripcion.isBlank()) return
        viewModelScope.launch {
            _estado.update { it.copy(guardando = true, error = null) }
            when (val resultado = repositorio.guardarProducto(fecha.codigo, descripcion.take(150))) {
                is Resultado.Exito -> _estado.update { it.copy(guardando = false, pidiendoProducto = false, listo = true) }
                is Resultado.Error -> _estado.update { it.copy(guardando = false, error = resultado.mensaje) }
            }
        }
    }

    // Sin producto: igual queda encendida y el anuncio sale con la idea del festivo para su rubro.
    fun omitirProducto() = _estado.update { it.copy(pidiendoProducto = false, listo = true) }

    fun cerrar() {
        val fecha = _estado.value.fecha ?: return
        _estado.update { it.copy(fecha = null) }
        viewModelScope.launch { repositorio.cerrar("${fecha.codigo}-${fecha.fecha.take(4)}") }
    }
}
