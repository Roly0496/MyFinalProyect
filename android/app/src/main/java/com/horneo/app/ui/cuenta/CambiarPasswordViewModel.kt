package com.horneo.app.ui.cuenta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.horneo.app.HorneoApplication
import com.horneo.app.data.remote.mensajeDeError
import com.horneo.app.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CambiarPasswordUiState(
    val actual: String = "",
    val nueva: String = "",
    val repetida: String = "",
    val validacion: ValidacionCambioPassword = ValidacionCambioPassword(),
    val enviando: Boolean = false,
    // Error que devuelve el backend, por ejemplo si la contraseña actual no es correcta.
    val errorEnvio: String? = null,
    val guardado: Boolean = false,
)

class CambiarPasswordViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _estado = MutableStateFlow(CambiarPasswordUiState())
    val estado: StateFlow<CambiarPasswordUiState> = _estado.asStateFlow()

    // Al escribir en un campo se borra su error: ya no se refiere a lo que hay escrito.
    fun cambiarActual(texto: String) {
        _estado.update { it.copy(actual = texto, validacion = it.validacion.copy(errorActual = null), errorEnvio = null) }
    }

    fun cambiarNueva(texto: String) {
        _estado.update { it.copy(nueva = texto, validacion = it.validacion.copy(errorNueva = null), errorEnvio = null) }
    }

    fun cambiarRepetida(texto: String) {
        _estado.update {
            it.copy(repetida = texto, validacion = it.validacion.copy(errorRepetida = null), errorEnvio = null)
        }
    }

    fun guardar() {
        val actual = _estado.value
        if (actual.enviando) return  // evita enviar dos veces si se pulsa el botón muy rápido

        val validacion = validarCambioPassword(actual.actual, actual.nueva, actual.repetida)
        if (!validacion.esValido) {
            _estado.update { it.copy(validacion = validacion) }
            return
        }

        _estado.update { it.copy(enviando = true, errorEnvio = null) }
        viewModelScope.launch {
            authRepository.cambiarMiPassword(actual.actual, actual.nueva).fold(
                onSuccess = { _estado.update { it.copy(enviando = false, guardado = true) } },
                onFailure = { error -> _estado.update { it.copy(enviando = false, errorEnvio = mensajeDeError(error)) } }
            )
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as HorneoApplication
                CambiarPasswordViewModel(app.container.authRepository)
            }
        }
    }
}
