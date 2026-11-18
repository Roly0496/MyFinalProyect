package com.horneo.app.ui.almacen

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
import com.horneo.app.data.remote.IngredienteRespuesta
import com.horneo.app.data.remote.MateriaPrimaRespuesta
import com.horneo.app.data.remote.Unidad
import com.horneo.app.data.remote.mensajeDeError
import com.horneo.app.data.repository.MateriaPrimaRepository
import com.horneo.app.data.repository.ProductoRepository
import com.horneo.app.ui.navegacion.FormularioIngredienteRuta
import com.horneo.app.ui.navegacion.NUEVO_INGREDIENTE
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FormularioIngredienteUiState(
    val cargando: Boolean = true,
    val errorCarga: String? = null,
    // Al añadir: las materias primas que se pueden elegir y la elegida.
    val disponibles: List<MateriaPrimaRespuesta> = emptyList(),
    val elegida: MateriaPrimaRespuesta? = null,
    val errorMateria: String? = null,
    // Al editar: el ingrediente tal como está en la receta (la materia prima ya no se cambia).
    val ingrediente: IngredienteRespuesta? = null,
    val cantidad: String = "",
    val errorCantidad: String? = null,
    val enviando: Boolean = false,
    // Error del backend, por ejemplo si otra persona ha añadido la misma materia prima a la vez.
    val errorEnvio: String? = null,
    val guardado: Boolean = false,
    val quitando: Boolean = false,
    val quitado: Boolean = false,
) {
    // La unidad que acompaña a la cantidad: la de la materia prima elegida o la del ingrediente.
    val unidad: Unidad? get() = elegida?.unidad ?: ingrediente?.unidad
}

class FormularioIngredienteViewModel(
    savedStateHandle: SavedStateHandle,
    private val productoRepository: ProductoRepository,
    private val materiaPrimaRepository: MateriaPrimaRepository,
) : ViewModel() {

    private val ruta = savedStateHandle.toRoute<FormularioIngredienteRuta>()
    private val productoId = ruta.productoId
    private val ingredienteId = ruta.ingredienteId
    val esNuevo: Boolean = ingredienteId == NUEVO_INGREDIENTE

    private val _estado = MutableStateFlow(FormularioIngredienteUiState())
    val estado: StateFlow<FormularioIngredienteUiState> = _estado.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        _estado.update { it.copy(cargando = true, errorCarga = null) }
        viewModelScope.launch {
            if (esNuevo) cargarParaAnadir() else cargarParaEditar()
        }
    }

    // Al añadir hacen falta las materias primas y la receta actual, para no ofrecer las que ya están.
    // coroutineScope agrupa las dos peticiones: la función no termina hasta que acaban las dos.
    private suspend fun cargarParaAnadir() = coroutineScope {
        val materias = async { materiaPrimaRepository.listar() }
        val receta = async { productoRepository.receta(productoId) }
        val resultadoMaterias = materias.await()
        val resultadoReceta = receta.await()

        val error = resultadoMaterias.exceptionOrNull() ?: resultadoReceta.exceptionOrNull()
        if (error != null) {
            _estado.update { it.copy(cargando = false, errorCarga = mensajeDeError(error)) }
        } else {
            val disponibles = materiasDisponibles(resultadoMaterias.getOrThrow(), resultadoReceta.getOrThrow())
            _estado.update { it.copy(cargando = false, disponibles = disponibles) }
        }
    }

    // El backend no tiene un endpoint para un solo ingrediente: se pide la receta y se busca en ella.
    private suspend fun cargarParaEditar() {
        productoRepository.receta(productoId).fold(
            onSuccess = { receta ->
                val ingrediente = receta.find { it.id == ingredienteId }
                _estado.update {
                    if (ingrediente == null) {
                        // Por ejemplo, si otra persona lo ha quitado mientras tanto.
                        it.copy(cargando = false, errorCarga = "Este ingrediente ya no está en la receta")
                    } else {
                        it.copy(cargando = false, ingrediente = ingrediente, cantidad = textoParaEditar(ingrediente.cantidad))
                    }
                }
            },
            onFailure = { error -> _estado.update { it.copy(cargando = false, errorCarga = mensajeDeError(error)) } }
        )
    }

    fun elegir(materiaPrima: MateriaPrimaRespuesta) {
        _estado.update { it.copy(elegida = materiaPrima, errorMateria = null, errorEnvio = null) }
    }

    fun cambiarCantidad(texto: String) {
        _estado.update { it.copy(cantidad = texto, errorCantidad = null, errorEnvio = null) }
    }

    fun guardar() {
        val actual = _estado.value
        if (actual.enviando) return

        val errorMateria = if (esNuevo && actual.elegida == null) "Elige la materia prima" else null
        val errorCantidad = errorCantidadIngrediente(actual.cantidad)
        val cantidad = leerCantidad(actual.cantidad)
        if (errorMateria != null || errorCantidad != null || cantidad == null) {
            _estado.update { it.copy(errorMateria = errorMateria, errorCantidad = errorCantidad) }
            return
        }

        _estado.update { it.copy(enviando = true, errorEnvio = null) }
        viewModelScope.launch {
            val elegida = actual.elegida
            val resultado = if (esNuevo && elegida != null) {
                productoRepository.agregarIngrediente(productoId, elegida.id, cantidad)
            } else {
                productoRepository.cambiarCantidadIngrediente(productoId, ingredienteId, cantidad)
            }
            resultado.fold(
                onSuccess = { _estado.update { it.copy(enviando = false, guardado = true) } },
                onFailure = { error -> _estado.update { it.copy(enviando = false, errorEnvio = mensajeDeError(error)) } }
            )
        }
    }

    // La confirmación la pide la pantalla antes de llamar aquí.
    fun quitar() {
        if (esNuevo || _estado.value.quitando) return
        _estado.update { it.copy(quitando = true, errorEnvio = null) }
        viewModelScope.launch {
            productoRepository.quitarIngrediente(productoId, ingredienteId).fold(
                onSuccess = { _estado.update { it.copy(quitando = false, quitado = true) } },
                onFailure = { error -> _estado.update { it.copy(quitando = false, errorEnvio = mensajeDeError(error)) } }
            )
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as HorneoApplication
                FormularioIngredienteViewModel(
                    createSavedStateHandle(),
                    app.container.productoRepository,
                    app.container.materiaPrimaRepository,
                )
            }
        }
    }
}
