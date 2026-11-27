package com.adbrand.ui.avisos.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adbrand.core.network.Resultado
import com.adbrand.data.repository.AvisosRepository
import com.adbrand.data.repository.AvisosRepositoryRemoto
import com.adbrand.domain.model.AvisoUsuario
import com.adbrand.domain.model.BandejaAvisos
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Estado de la campanita: los avisos, cuántos no se han leído y si se está cargando.
data class BandejaAvisosEstado(
    val cargando: Boolean = false,
    val bandeja: BandejaAvisos = BandejaAvisos(),
    val error: String? = null
)

// La campanita del móvil (la misma bandeja que la web): lo que se lee aquí queda leído allá y al revés.
class BandejaAvisosViewModel(
    private val repositorio: AvisosRepository = AvisosRepositoryRemoto()
) : ViewModel() {

    private val _estado = MutableStateFlow(BandejaAvisosEstado())
    val estado: StateFlow<BandejaAvisosEstado> = _estado.asStateFlow()

    fun cargar() {
        if (_estado.value.cargando) return
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            when (val resultado = repositorio.bandeja()) {
                is Resultado.Exito -> _estado.update { it.copy(cargando = false, bandeja = resultado.dato) }
                is Resultado.Error -> _estado.update { it.copy(cargando = false, error = resultado.mensaje) }
            }
        }
    }

    // Al tocar un aviso: se marca leído al instante (y en el servidor) y la pantalla lleva a su destino.
    fun abrir(aviso: AvisoUsuario) {
        if (aviso.leido) return
        _estado.update { estado ->
            estado.copy(
                bandeja = estado.bandeja.copy(
                    sinLeer = (estado.bandeja.sinLeer - 1).coerceAtLeast(0),
                    avisos = estado.bandeja.avisos.map { if (it.id == aviso.id) it.copy(leido = true) else it }
                )
            )
        }
        viewModelScope.launch { repositorio.marcarLeido(aviso.id) }
    }

    fun leerTodos() {
        _estado.update { estado ->
            estado.copy(bandeja = BandejaAvisos(0, estado.bandeja.avisos.map { it.copy(leido = true) }))
        }
        viewModelScope.launch { repositorio.marcarTodos() }
    }
}
