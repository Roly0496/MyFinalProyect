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
import com.horneo.app.data.remote.MateriaPrimaRespuesta
import com.horneo.app.data.remote.Unidad
import com.horneo.app.data.remote.mensajeDeError
import com.horneo.app.data.repository.MateriaPrimaRepository
import com.horneo.app.ui.aUnidadGrande
import com.horneo.app.ui.cabeEnGrande
import com.horneo.app.ui.navegacion.FormularioMateriaPrimaRuta
import com.horneo.app.ui.navegacion.NUEVA_MATERIA_PRIMA
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FormularioMateriaPrimaUiState(
    // Al editar, primero se pide la materia prima al backend. Al crear no hay nada que cargar.
    val cargando: Boolean = false,
    val errorCarga: String? = null,
    val nombre: String = "",
    // Gramos por defecto: es lo más habitual en un obrador (harina, azúcar, mantequilla...).
    val unidad: Unidad = Unidad.GRAMO,
    // Los números se guardan como texto, tal cual los escribe el usuario; se leen al validar.
    val stockMinimo: String = "",
    // Si el stock mínimo se escribe en kilos o litros. Por defecto sí, como la unidad (gramos).
    val minimoEnGrande: Boolean = true,
    // Precio por kilo, por litro o por unidad (ver ReglasMateriaPrima).
    val precio: String = "",
    val validacion: ValidacionMateriaPrima = ValidacionMateriaPrima(),
    val enviando: Boolean = false,
    // Error que devuelve el backend, por ejemplo «Ya existe una materia prima llamada Harina».
    val errorEnvio: String? = null,
    // La materia prima tal como la ha guardado el backend. La pantalla la usa para volver al detalle
    // con el nombre nuevo, por si se ha cambiado.
    val guardada: MateriaPrimaRespuesta? = null,
    // Desactivar (solo al editar).
    val desactivando: Boolean = false,
    // Por ejemplo «Harina se usa en la receta de Croissant: quítala de esas recetas...».
    val errorDesactivar: String? = null,
    val desactivada: Boolean = false,
)

class FormularioMateriaPrimaViewModel(
    savedStateHandle: SavedStateHandle,
    private val materiaPrimaRepository: MateriaPrimaRepository,
) : ViewModel() {

    private val id = savedStateHandle.toRoute<FormularioMateriaPrimaRuta>().id
    val esNueva: Boolean = id == NUEVA_MATERIA_PRIMA

    private val _estado = MutableStateFlow(FormularioMateriaPrimaUiState(cargando = !esNueva))
    val estado: StateFlow<FormularioMateriaPrimaUiState> = _estado.asStateFlow()

    init {
        if (!esNueva) cargar()
    }

    fun cargar() {
        _estado.update { it.copy(cargando = true, errorCarga = null) }
        viewModelScope.launch {
            materiaPrimaRepository.obtener(id).fold(
                onSuccess = { materiaPrima ->
                    _estado.update {
                        it.copy(
                            cargando = false,
                            nombre = materiaPrima.nombre,
                            unidad = materiaPrima.unidad,
                            // En kilos si se puede mostrar así sin perder nada (5000 g → «5» kg);
                            // si no, en gramos (500 g, o 0).
                            minimoEnGrande = cabeEnGrande(materiaPrima.stockMinimo, materiaPrima.unidad),
                            stockMinimo = if (cabeEnGrande(materiaPrima.stockMinimo, materiaPrima.unidad)) {
                                textoParaEditar(aUnidadGrande(materiaPrima.stockMinimo))
                            } else {
                                textoParaEditar(materiaPrima.stockMinimo)
                            },
                            // Este formulario solo lo abre el administrador, que siempre recibe el precio.
                            precio = materiaPrima.precioUnitario
                                ?.let { textoParaEditar(precioParaMostrar(it, materiaPrima.unidad)) }
                                .orEmpty(),
                        )
                    }
                },
                onFailure = { error -> _estado.update { it.copy(cargando = false, errorCarga = mensajeDeError(error)) } }
            )
        }
    }

    // Al escribir en un campo se borra su error: ya no se refiere a lo que hay escrito.
    fun cambiarNombre(texto: String) {
        _estado.update { it.copy(nombre = texto, validacion = it.validacion.copy(errorNombre = null), errorEnvio = null) }
    }

    fun cambiarUnidad(unidad: Unidad) {
        // La unidad no se puede cambiar al editar: la pantalla bloquea el selector y aquí se comprueba también.
        if (!esNueva) return
        _estado.update { it.copy(unidad = unidad, errorEnvio = null) }
    }

    fun cambiarStockMinimo(texto: String) {
        _estado.update {
            it.copy(stockMinimo = texto, validacion = it.validacion.copy(errorStockMinimo = null), errorEnvio = null)
        }
    }

    fun cambiarMinimoEnGrande(enGrande: Boolean) {
        _estado.update {
            it.copy(minimoEnGrande = enGrande, validacion = it.validacion.copy(errorStockMinimo = null), errorEnvio = null)
        }
    }

    fun cambiarPrecio(texto: String) {
        _estado.update { it.copy(precio = texto, validacion = it.validacion.copy(errorPrecio = null), errorEnvio = null) }
    }

    fun guardar() {
        val actual = _estado.value
        if (actual.enviando) return  // evita enviar dos veces si se pulsa el botón muy rápido

        val validacion = validarMateriaPrima(
            actual.nombre, actual.stockMinimo, actual.precio, actual.unidad, actual.minimoEnGrande
        )
        val stockMinimo = validacion.stockMinimo
        val precioUnitario = validacion.precioUnitario
        if (!validacion.esValido || stockMinimo == null || precioUnitario == null) {
            _estado.update { it.copy(validacion = validacion) }
            return
        }

        _estado.update { it.copy(enviando = true, errorEnvio = null) }
        viewModelScope.launch {
            val resultado = if (esNueva) {
                materiaPrimaRepository.crear(actual.nombre, actual.unidad, stockMinimo, precioUnitario)
            } else {
                materiaPrimaRepository.actualizar(id, actual.nombre, stockMinimo, precioUnitario)
            }
            resultado.fold(
                onSuccess = { materiaPrima -> _estado.update { it.copy(enviando = false, guardada = materiaPrima) } },
                onFailure = { error -> _estado.update { it.copy(enviando = false, errorEnvio = mensajeDeError(error)) } }
            )
        }
    }

    // La confirmación la pide la pantalla antes de llamar aquí.
    fun desactivar() {
        val actual = _estado.value
        if (esNueva || actual.desactivando) return
        _estado.update { it.copy(desactivando = true, errorDesactivar = null) }
        viewModelScope.launch {
            materiaPrimaRepository.desactivar(id).fold(
                onSuccess = { _estado.update { it.copy(desactivando = false, desactivada = true) } },
                // El caso esperado es el 409 de la receta: el mensaje del backend ya dice qué hacer.
                onFailure = { error ->
                    _estado.update { it.copy(desactivando = false, errorDesactivar = mensajeDeError(error)) }
                }
            )
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as HorneoApplication
                FormularioMateriaPrimaViewModel(createSavedStateHandle(), app.container.materiaPrimaRepository)
            }
        }
    }
}
