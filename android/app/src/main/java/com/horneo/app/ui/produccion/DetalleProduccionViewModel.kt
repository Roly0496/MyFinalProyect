package com.horneo.app.ui.produccion

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.horneo.app.HorneoApplication
import com.horneo.app.data.remote.ConsumoRespuesta
import com.horneo.app.data.remote.ProduccionRespuesta
import com.horneo.app.data.remote.mensajeDeError
import com.horneo.app.data.repository.ProduccionRepository
import com.horneo.app.ui.navegacion.DetalleProduccionRuta
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface DetalleProduccionUiState {
    data object Cargando : DetalleProduccionUiState
    data class Error(val mensaje: String) : DetalleProduccionUiState
    data class Listo(val produccion: ProduccionRespuesta, val consumos: List<ConsumoRespuesta>) : DetalleProduccionUiState
}

class DetalleProduccionViewModel(
    savedStateHandle: SavedStateHandle,
    private val produccionRepository: ProduccionRepository,
) : ViewModel() {

    val id: Long = savedStateHandle.toRoute<DetalleProduccionRuta>().id

    private val _estado = MutableStateFlow<DetalleProduccionUiState>(DetalleProduccionUiState.Cargando)
    val estado: StateFlow<DetalleProduccionUiState> = _estado.asStateFlow()

    init {
        cargar()
    }

    // Una producción no cambia después de registrarse, así que basta con cargarla al abrir.
    fun cargar() {
        _estado.value = DetalleProduccionUiState.Cargando
        viewModelScope.launch {
            // Las dos peticiones a la vez (async), como en el Inicio: no depende una de la otra.
            val produccion = async { produccionRepository.obtener(id) }
            val consumos = async { produccionRepository.consumos(id) }
            val resultadoProduccion = produccion.await()
            val resultadoConsumos = consumos.await()
            val error = resultadoProduccion.exceptionOrNull() ?: resultadoConsumos.exceptionOrNull()
            _estado.value = if (error != null) {
                DetalleProduccionUiState.Error(mensajeDeError(error))
            } else {
                DetalleProduccionUiState.Listo(resultadoProduccion.getOrThrow(), resultadoConsumos.getOrThrow())
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as HorneoApplication
                DetalleProduccionViewModel(createSavedStateHandle(), app.container.produccionRepository)
            }
        }
    }
}
