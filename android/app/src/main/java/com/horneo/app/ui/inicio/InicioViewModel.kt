package com.horneo.app.ui.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.horneo.app.HorneoApplication
import com.horneo.app.data.remote.CajaRespuesta
import com.horneo.app.data.remote.MateriaPrimaRespuesta
import com.horneo.app.data.remote.ProductoRespuesta
import com.horneo.app.data.remote.mensajeDeError
import com.horneo.app.data.repository.MateriaPrimaRepository
import com.horneo.app.data.repository.ProduccionRepository
import com.horneo.app.data.repository.ProductoRepository
import com.horneo.app.data.repository.VentaRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

sealed interface InicioUiState {
    data object Cargando : InicioUiState
    data class Error(val mensaje: String) : InicioUiState
    data class Listo(
        val hoy: LocalDate,
        // Alertas: materias primas bajo mínimo (de la más urgente a la menos) y productos agotados.
        val bajoMinimo: List<MateriaPrimaRespuesta>,
        val agotados: List<ProductoRespuesta>,
        // Lo producido hoy, una línea por producto.
        val produccion: List<ResumenProduccion>,
        val caja: CajaRespuesta,
    ) : InicioUiState
}

class InicioViewModel(
    private val materiaPrimaRepository: MateriaPrimaRepository,
    private val productoRepository: ProductoRepository,
    private val produccionRepository: ProduccionRepository,
    private val ventaRepository: VentaRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow<InicioUiState>(InicioUiState.Cargando)
    val estado: StateFlow<InicioUiState> = _estado.asStateFlow()

    private var carga: Job? = null

    // La pantalla lo llama cada vez que se vuelve visible: al volver de vender o de producir,
    // la caja y la producción ya están al día.
    fun cargar() {
        // Si ya hay datos, se siguen viendo mientras llegan los nuevos (sin parpadeo).
        if (_estado.value !is InicioUiState.Listo) _estado.value = InicioUiState.Cargando
        carga?.cancel()
        carga = viewModelScope.launch {
            // "Hoy" se mira en cada carga, por si la app sigue abierta al pasar la medianoche.
            val hoy = LocalDate.now()
            // Las cuatro peticiones a la vez.
            val materias = async { materiaPrimaRepository.listar() }
            val productos = async { productoRepository.listar() }
            val producciones = async { produccionRepository.listarDelDia(hoy) }
            val caja = async { ventaRepository.caja(hoy) }
            val resultadoMaterias = materias.await()
            val resultadoProductos = productos.await()
            val resultadoProducciones = producciones.await()
            val resultadoCaja = caja.await()

            val error = resultadoMaterias.exceptionOrNull()
                ?: resultadoProductos.exceptionOrNull()
                ?: resultadoProducciones.exceptionOrNull()
                ?: resultadoCaja.exceptionOrNull()
            _estado.value = if (error != null) {
                InicioUiState.Error(mensajeDeError(error))
            } else {
                InicioUiState.Listo(
                    hoy = hoy,
                    bajoMinimo = materiasBajoMinimo(resultadoMaterias.getOrThrow()),
                    agotados = productosAgotados(resultadoProductos.getOrThrow()),
                    produccion = resumirProduccion(resultadoProducciones.getOrThrow()),
                    caja = resultadoCaja.getOrThrow(),
                )
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as HorneoApplication
                InicioViewModel(
                    app.container.materiaPrimaRepository,
                    app.container.productoRepository,
                    app.container.produccionRepository,
                    app.container.ventaRepository,
                )
            }
        }
    }
}
