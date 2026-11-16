package com.horneo.app.ui.usuarios

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.horneo.app.HorneoApplication
import com.horneo.app.data.remote.UsuarioRespuesta
import com.horneo.app.data.remote.mensajeDeError
import com.horneo.app.data.repository.UsuarioRepository
import com.horneo.app.ui.componentes.ListaUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class UsuariosViewModel(private val usuarioRepository: UsuarioRepository) : ViewModel() {

    private val _usuarios = MutableStateFlow<ListaUiState<UsuarioRespuesta>>(ListaUiState.Cargando)
    val usuarios: StateFlow<ListaUiState<UsuarioRespuesta>> = _usuarios.asStateFlow()

    // La pantalla lo llama cada vez que se vuelve visible (así, al volver del formulario, la lista
    // ya tiene los cambios) y también "Reintentar".
    fun cargar() {
        // Si ya hay una lista, se deja a la vista mientras llega la nueva, en lugar de parpadear.
        if (_usuarios.value !is ListaUiState.Listo) _usuarios.value = ListaUiState.Cargando
        viewModelScope.launch {
            _usuarios.value = usuarioRepository.listar().fold(
                onSuccess = { ListaUiState.Listo(ordenarUsuarios(it)) },
                onFailure = { ListaUiState.Error(mensajeDeError(it)) }
            )
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as HorneoApplication
                UsuariosViewModel(app.container.usuarioRepository)
            }
        }
    }
}
