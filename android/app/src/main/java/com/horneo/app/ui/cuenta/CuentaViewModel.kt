package com.horneo.app.ui.cuenta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.horneo.app.HorneoApplication
import com.horneo.app.data.repository.AuthRepository
import kotlinx.coroutines.launch

class CuentaViewModel(private val authRepository: AuthRepository) : ViewModel() {

    // Solo borra la sesión guardada. No hace falta navegar al login: MainActivity observa la sesión
    // y, al quedar vacía, muestra el login por sí sola.
    fun cerrarSesion() {
        viewModelScope.launch { authRepository.logout() }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as HorneoApplication
                CuentaViewModel(app.container.authRepository)
            }
        }
    }
}
