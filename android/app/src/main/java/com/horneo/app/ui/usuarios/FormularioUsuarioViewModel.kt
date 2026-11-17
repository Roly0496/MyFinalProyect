package com.horneo.app.ui.usuarios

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
import com.horneo.app.data.remote.Rol
import com.horneo.app.data.remote.mensajeDeError
import com.horneo.app.data.repository.AuthRepository
import com.horneo.app.data.repository.UsuarioRepository
import com.horneo.app.ui.cuenta.errorPasswordNueva
import com.horneo.app.ui.navegacion.FormularioUsuarioRuta
import com.horneo.app.ui.navegacion.NUEVO_USUARIO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FormularioUsuarioUiState(
    // Al editar, primero se pide el usuario al backend. Al crear no hay nada que cargar.
    val cargando: Boolean = false,
    val errorCarga: String? = null,
    val nombre: String = "",
    val username: String = "",
    val password: String = "",
    // Al crear, empleado por defecto: es lo más habitual y lo más prudente.
    val rol: Rol = Rol.EMPLEADO,
    // Si el usuario que se edita es el que tiene la sesión iniciada: entonces no puede cambiarse el rol.
    val esYo: Boolean = false,
    val validacion: ValidacionUsuario = ValidacionUsuario(),
    val enviando: Boolean = false,
    // Error que devuelve el backend, por ejemplo «Ya existe el usuario carmen».
    val errorEnvio: String? = null,
    val guardado: Boolean = false,
    // Solo al editar: si el usuario está activo (decide si se ofrece Desactivar o Activar).
    val activo: Boolean = true,
    // Diálogo «Poner contraseña nueva»: si está abierto, lo escrito y su error.
    val dialogoPassword: Boolean = false,
    val passwordNueva: String = "",
    val errorPasswordNueva: String? = null,
    // Mientras se envía una acción (contraseña, desactivar o activar).
    val enviandoAccion: Boolean = false,
    // Aviso corto para mostrar cuando una acción sale bien. La pantalla lo muestra y avisa con avisoMostrado().
    val aviso: String? = null,
)

class FormularioUsuarioViewModel(
    savedStateHandle: SavedStateHandle,
    private val usuarioRepository: UsuarioRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val id = savedStateHandle.toRoute<FormularioUsuarioRuta>().id
    val esNuevo: Boolean = id == NUEVO_USUARIO

    private val _estado = MutableStateFlow(FormularioUsuarioUiState(cargando = !esNuevo))
    val estado: StateFlow<FormularioUsuarioUiState> = _estado.asStateFlow()

    init {
        if (!esNuevo) cargar()
    }

    fun cargar() {
        _estado.update { it.copy(cargando = true, errorCarga = null) }
        viewModelScope.launch {
            val miId = authRepository.sesion.first()?.usuarioId
            usuarioRepository.obtener(id).fold(
                onSuccess = { usuario ->
                    _estado.update {
                        it.copy(
                            cargando = false,
                            nombre = usuario.nombre,
                            username = usuario.username,
                            rol = usuario.rol,
                            esYo = usuario.id == miId,
                            activo = usuario.activo,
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

    fun cambiarUsername(texto: String) {
        _estado.update {
            it.copy(username = texto, validacion = it.validacion.copy(errorUsername = null), errorEnvio = null)
        }
    }

    fun cambiarPassword(texto: String) {
        _estado.update {
            it.copy(password = texto, validacion = it.validacion.copy(errorPassword = null), errorEnvio = null)
        }
    }

    fun cambiarRol(rol: Rol) {
        // La pantalla ya bloquea el selector, pero se comprueba también aquí por si acaso.
        if (_estado.value.esYo) return
        _estado.update { it.copy(rol = rol, errorEnvio = null) }
    }

    fun guardar() {
        val actual = _estado.value
        if (actual.enviando) return  // evita enviar dos veces si se pulsa el botón muy rápido

        val validacion = validarUsuario(esNuevo, actual.nombre, actual.username, actual.password)
        if (!validacion.esValido) {
            _estado.update { it.copy(validacion = validacion) }
            return
        }

        _estado.update { it.copy(enviando = true, errorEnvio = null) }
        viewModelScope.launch {
            val resultado = if (esNuevo) {
                usuarioRepository.crear(actual.nombre, actual.username, actual.password, actual.rol)
            } else {
                usuarioRepository.actualizar(id, actual.nombre, actual.rol)
            }
            resultado.fold(
                onSuccess = { usuario ->
                    if (actual.esYo) authRepository.actualizarNombreSesion(usuario.nombre)
                    _estado.update { it.copy(enviando = false, guardado = true) }
                },
                onFailure = { error -> _estado.update { it.copy(enviando = false, errorEnvio = mensajeDeError(error)) } }
            )
        }
    }

    // --- Acciones sobre un usuario que ya existe (solo al editar) ---

    fun abrirDialogoPassword() {
        _estado.update { it.copy(dialogoPassword = true, passwordNueva = "", errorPasswordNueva = null) }
    }

    fun cerrarDialogoPassword() {
        _estado.update { it.copy(dialogoPassword = false) }
    }

    fun cambiarPasswordNueva(texto: String) {
        _estado.update { it.copy(passwordNueva = texto, errorPasswordNueva = null) }
    }

    fun guardarPasswordNueva() {
        val actual = _estado.value
        if (actual.enviandoAccion) return
        errorPasswordNueva(actual.passwordNueva)?.let { error ->
            _estado.update { it.copy(errorPasswordNueva = error) }
            return
        }
        _estado.update { it.copy(enviandoAccion = true) }
        viewModelScope.launch {
            usuarioRepository.cambiarPassword(id, actual.passwordNueva).fold(
                onSuccess = {
                    _estado.update {
                        it.copy(enviandoAccion = false, dialogoPassword = false, aviso = "Contraseña cambiada")
                    }
                },
                // El error del backend se muestra dentro del diálogo, debajo del campo.
                onFailure = { error ->
                    _estado.update { it.copy(enviandoAccion = false, errorPasswordNueva = mensajeDeError(error)) }
                }
            )
        }
    }

    // Desactiva si está activo y activa si está desactivado. La confirmación la pide la pantalla.
    fun cambiarActivo() {
        val actual = _estado.value
        if (actual.enviandoAccion || actual.esYo) return
        _estado.update { it.copy(enviandoAccion = true, errorEnvio = null) }
        viewModelScope.launch {
            val resultado = if (actual.activo) usuarioRepository.desactivar(id) else usuarioRepository.activar(id)
            resultado.fold(
                onSuccess = {
                    _estado.update {
                        it.copy(
                            enviandoAccion = false,
                            activo = !actual.activo,
                            aviso = if (actual.activo) "Usuario desactivado" else "Usuario activado"
                        )
                    }
                },
                // Por ejemplo, si no hay conexión. «Debe quedar al menos un administrador activo» no puede
                // salir aquí: quien desactiva es un administrador activo y no puede desactivarse a sí mismo.
                onFailure = { error ->
                    _estado.update { it.copy(enviandoAccion = false, errorEnvio = mensajeDeError(error)) }
                }
            )
        }
    }

    // La pantalla ya ha mostrado el aviso: se borra para que no vuelva a salir (por ejemplo, al girar).
    fun avisoMostrado() {
        _estado.update { it.copy(aviso = null) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as HorneoApplication
                FormularioUsuarioViewModel(
                    createSavedStateHandle(),
                    app.container.usuarioRepository,
                    app.container.authRepository,
                )
            }
        }
    }
}
