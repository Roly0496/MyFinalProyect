package com.horneo.app.ui.almacen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.horneo.app.HorneoApplication
import com.horneo.app.data.remote.mensajeDeError
import com.horneo.app.ui.componentes.ListaUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Lista de elementos desactivados (productos o materias primas, solo administrador) para activarlos
// otra vez. Es genérica (<T>), como ContenidoLista: lo que cambia entre los dos casos (cómo se pide la
// lista, cómo se activa uno y cómo se llama) llega como funciones. Así no hay dos copias iguales.
class DesactivadosViewModel<T : Any>(
    private val listar: suspend () -> Result<List<T>>,
    private val activarEnServidor: suspend (T) -> Result<Unit>,
    private val nombre: (T) -> String,
) : ViewModel() {

    private val _elementos = MutableStateFlow<ListaUiState<T>>(ListaUiState.Cargando)
    val elementos: StateFlow<ListaUiState<T>> = _elementos.asStateFlow()

    // El que se está activando, para mostrar la rueda en su fila y no enviar dos a la vez.
    private val _activando = MutableStateFlow<T?>(null)
    val activando: StateFlow<T?> = _activando.asStateFlow()

    // Aviso corto para un Toast: «Se ha activado Harina». Se borra con avisoMostrado(), para no repetirlo.
    private val _aviso = MutableStateFlow<String?>(null)
    val aviso: StateFlow<String?> = _aviso.asStateFlow()

    // Error del backend al activar, por ejemplo un producto cuya receta usa una materia prima
    // desactivada. Va en un diálogo y no en un Toast: el Toast solo enseña dos líneas y se cortaba
    // justo lo que hay que hacer («Actívala antes»).
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        if (_elementos.value !is ListaUiState.Listo) _elementos.value = ListaUiState.Cargando
        viewModelScope.launch {
            _elementos.value = listar().fold(
                onSuccess = { ListaUiState.Listo(it) },
                onFailure = { ListaUiState.Error(mensajeDeError(it)) }
            )
        }
    }

    // Sin confirmación, como «Activar usuario»: si fue un error, se vuelve a desactivar.
    fun activar(elemento: T) {
        if (_activando.value != null) return
        _activando.value = elemento
        viewModelScope.launch {
            activarEnServidor(elemento).fold(
                onSuccess = {
                    // Se quita de la lista sin volver a pedirla: ya no está desactivado.
                    _elementos.update { estado ->
                        if (estado is ListaUiState.Listo) ListaUiState.Listo(estado.elementos - elemento) else estado
                    }
                    // «Se ha activado...» vale igual para «la harina» que para «el croissant».
                    _aviso.value = "Se ha activado ${nombre(elemento)}"
                },
                onFailure = { _error.value = mensajeDeError(it) }
            )
            _activando.value = null
        }
    }

    fun avisoMostrado() {
        _aviso.value = null
    }

    fun errorVisto() {
        _error.value = null
    }

    companion object {
        val FactoryProductos: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val repositorio = (this[APPLICATION_KEY] as HorneoApplication).container.productoRepository
                DesactivadosViewModel(
                    listar = { repositorio.listarDesactivados() },
                    activarEnServidor = { producto -> repositorio.activar(producto.id) },
                    nombre = { it.nombre },
                )
            }
        }

        val FactoryMateriasPrimas: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val repositorio = (this[APPLICATION_KEY] as HorneoApplication).container.materiaPrimaRepository
                DesactivadosViewModel(
                    listar = { repositorio.listarDesactivadas() },
                    activarEnServidor = { materiaPrima -> repositorio.activar(materiaPrima.id) },
                    nombre = { it.nombre },
                )
            }
        }
    }
}
