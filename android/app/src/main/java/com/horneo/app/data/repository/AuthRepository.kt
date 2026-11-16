package com.horneo.app.data.repository

import com.horneo.app.data.local.Sesion
import com.horneo.app.data.local.SesionStore
import com.horneo.app.data.remote.CambiarMiPasswordPeticion
import com.horneo.app.data.remote.HorneoApi
import com.horneo.app.data.remote.LoginPeticion
import com.horneo.app.data.remote.UsuarioRespuesta
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class AuthRepository(private val api: HorneoApi, private val sesionStore: SesionStore) {

    val sesion: Flow<Sesion?> = sesionStore.sesion

    suspend fun login(username: String, password: String): Result<Sesion> = runCatching {
        val respuesta = api.login(LoginPeticion(username.trim(), password))
        val sesion = Sesion(respuesta.token, respuesta.id, respuesta.nombre, respuesta.rol)
        sesionStore.guardar(sesion)
        sesion
    }

    suspend fun comprobarSesion(): Result<UsuarioRespuesta> = runCatching { api.yo() }

    suspend fun cambiarMiPassword(actual: String, nueva: String): Result<Unit> =
        runCatching { api.cambiarMiPassword(CambiarMiPasswordPeticion(actual, nueva)) }

    // Si el administrador se cambia su propio nombre, se guarda también en la sesión, para que
    // la pantalla Cuenta muestre el nuevo sin tener que volver a entrar.
    suspend fun actualizarNombreSesion(nombre: String) {
        sesionStore.sesion.first()?.let { sesionStore.guardar(it.copy(nombre = nombre)) }
    }

    suspend fun logout() {
        sesionStore.borrar()
    }
}
