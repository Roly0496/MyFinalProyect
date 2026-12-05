package com.horneo.app.ui.almacen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.horneo.app.HorneoApplication
import com.horneo.app.data.remote.ProductoRespuesta
import com.horneo.app.data.remote.mensajeDeError
import com.horneo.app.data.repository.ProductoRepository
import com.horneo.app.ui.componentes.ListaUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Productos desactivados (solo administrador), para poder activarlos otra vez.
class ProductosDesactivadosViewModel(private val productoRepository: ProductoRepository) : ViewModel() {

    private val _productos = MutableStateFlow<ListaUiState<ProductoRespuesta>>(ListaUiState.Cargando)
    val productos: StateFlow<ListaUiState<ProductoRespuesta>> = _productos.asStateFlow()

    // Id del producto que se está activando, para mostrar la rueda en su fila y no enviar dos veces.
    private val _activando = MutableStateFlow<Long?>(null)
    val activando: StateFlow<Long?> = _activando.asStateFlow()

    // Avisos para la pantalla (un Toast): «Croissant activado» o el error del backend.
    // Se borran con avisoMostrado(), para que no se repitan al girar la pantalla.
    private val _aviso = MutableStateFlow<String?>(null)
    val aviso: StateFlow<String?> = _aviso.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        if (_productos.value !is ListaUiState.Listo) _productos.value = ListaUiState.Cargando
        viewModelScope.launch {
            _productos.value = productoRepository.listarDesactivados().fold(
                onSuccess = { ListaUiState.Listo(it) },
                onFailure = { ListaUiState.Error(mensajeDeError(it)) }
            )
        }
    }

    // No pide confirmación, como «Activar usuario»: activar no tiene consecuencias que lamentar
    // (si fue un error, se vuelve a desactivar).
    fun activar(producto: ProductoRespuesta) {
        if (_activando.value != null) return
        _activando.value = producto.id
        viewModelScope.launch {
            productoRepository.activar(producto.id).fold(
                onSuccess = {
                    // Se quita de la lista sin volver a pedirla: ya no está desactivado.
                    _productos.update { estado ->
                        if (estado is ListaUiState.Listo) ListaUiState.Listo(estado.elementos - producto) else estado
                    }
                    _aviso.value = "${producto.nombre} activado"
                },
                onFailure = { _aviso.value = mensajeDeError(it) }
            )
            _activando.value = null
        }
    }

    fun avisoMostrado() {
        _aviso.value = null
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as HorneoApplication
                ProductosDesactivadosViewModel(app.container.productoRepository)
            }
        }
    }
}
