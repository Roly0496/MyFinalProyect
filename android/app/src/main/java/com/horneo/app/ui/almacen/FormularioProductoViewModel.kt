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
import com.horneo.app.data.remote.ProductoRespuesta
import com.horneo.app.data.remote.TipoProducto
import com.horneo.app.data.remote.mensajeDeError
import com.horneo.app.data.repository.ProductoRepository
import com.horneo.app.ui.navegacion.FormularioProductoRuta
import com.horneo.app.ui.navegacion.NUEVO_PRODUCTO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode

data class FormularioProductoUiState(
    val cargando: Boolean = false,
    val errorCarga: String? = null,
    val nombre: String = "",
    // Elaborado por defecto: en una panadería es lo más habitual.
    val tipo: TipoProducto = TipoProducto.ELABORADO,
    val precioVenta: String = "",
    // Solo se usa si es de reventa.
    val precioCompra: String = "",
    val validacion: ValidacionProducto = ValidacionProducto(),
    val enviando: Boolean = false,
    // Por ejemplo «Ya existe un producto llamado Croissant».
    val errorEnvio: String? = null,
    // El producto guardado: la pantalla lo usa para abrir su detalle con el nombre actual.
    val guardado: ProductoRespuesta? = null,
    val desactivando: Boolean = false,
    val errorDesactivar: String? = null,
    val desactivado: Boolean = false,
)

class FormularioProductoViewModel(
    savedStateHandle: SavedStateHandle,
    private val productoRepository: ProductoRepository,
) : ViewModel() {

    private val id = savedStateHandle.toRoute<FormularioProductoRuta>().id
    val esNuevo: Boolean = id == NUEVO_PRODUCTO

    private val _estado = MutableStateFlow(FormularioProductoUiState(cargando = !esNuevo))
    val estado: StateFlow<FormularioProductoUiState> = _estado.asStateFlow()

    init {
        if (!esNuevo) cargar()
    }

    fun cargar() {
        _estado.update { it.copy(cargando = true, errorCarga = null) }
        viewModelScope.launch {
            productoRepository.obtener(id).fold(
                onSuccess = { producto ->
                    _estado.update {
                        it.copy(
                            cargando = false,
                            nombre = producto.nombre,
                            tipo = producto.tipo,
                            precioVenta = textoPrecio(producto.precioVenta),
                            precioCompra = producto.precioCompra?.let(::textoPrecio).orEmpty(),
                        )
                    }
                },
                onFailure = { error -> _estado.update { it.copy(cargando = false, errorCarga = mensajeDeError(error)) } }
            )
        }
    }

    fun cambiarNombre(texto: String) {
        _estado.update { it.copy(nombre = texto, validacion = it.validacion.copy(errorNombre = null), errorEnvio = null) }
    }

    fun cambiarTipo(tipo: TipoProducto) {
        // El tipo no se puede cambiar al editar (el backend tampoco lo permite).
        if (!esNuevo) return
        _estado.update {
            it.copy(tipo = tipo, validacion = it.validacion.copy(errorPrecioCompra = null), errorEnvio = null)
        }
    }

    fun cambiarPrecioVenta(texto: String) {
        _estado.update {
            it.copy(precioVenta = texto, validacion = it.validacion.copy(errorPrecioVenta = null), errorEnvio = null)
        }
    }

    fun cambiarPrecioCompra(texto: String) {
        _estado.update {
            it.copy(precioCompra = texto, validacion = it.validacion.copy(errorPrecioCompra = null), errorEnvio = null)
        }
    }

    fun guardar() {
        val actual = _estado.value
        if (actual.enviando) return

        val validacion = validarProducto(actual.nombre, actual.tipo, actual.precioVenta, actual.precioCompra)
        val precioVenta = validacion.precioVenta
        if (!validacion.esValido || precioVenta == null) {
            _estado.update { it.copy(validacion = validacion) }
            return
        }

        _estado.update { it.copy(enviando = true, errorEnvio = null) }
        viewModelScope.launch {
            val resultado = if (esNuevo) {
                productoRepository.crear(actual.nombre, actual.tipo, precioVenta, validacion.precioCompra)
            } else {
                productoRepository.actualizar(id, actual.nombre, precioVenta, validacion.precioCompra)
            }
            resultado.fold(
                onSuccess = { producto -> _estado.update { it.copy(enviando = false, guardado = producto) } },
                onFailure = { error -> _estado.update { it.copy(enviando = false, errorEnvio = mensajeDeError(error)) } }
            )
        }
    }

    // La confirmación la pide la pantalla antes de llamar aquí.
    fun desactivar() {
        if (esNuevo || _estado.value.desactivando) return
        _estado.update { it.copy(desactivando = true, errorDesactivar = null) }
        viewModelScope.launch {
            productoRepository.desactivar(id).fold(
                onSuccess = { _estado.update { it.copy(desactivando = false, desactivado = true) } },
                // Por ejemplo, si no hay conexión: el backend no pone condiciones para desactivar un producto.
                onFailure = { error ->
                    _estado.update { it.copy(desactivando = false, errorDesactivar = mensajeDeError(error)) }
                }
            )
        }
    }

    companion object {
        // Los precios de los productos se escriben siempre con dos decimales, como en euros: 1.20 → "1,20".
        private fun textoPrecio(precio: BigDecimal): String =
            precio.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',')

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as HorneoApplication
                FormularioProductoViewModel(createSavedStateHandle(), app.container.productoRepository)
            }
        }
    }
}
