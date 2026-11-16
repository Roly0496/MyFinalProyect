package com.horneo.app.data.repository

import com.horneo.app.data.remote.ActualizarUsuarioPeticion
import com.horneo.app.data.remote.CrearUsuarioPeticion
import com.horneo.app.data.remote.HorneoApi
import com.horneo.app.data.remote.NuevaPasswordPeticion
import com.horneo.app.data.remote.Rol
import com.horneo.app.data.remote.UsuarioRespuesta

// Gestión de usuarios del administrador. A un empleado el backend le responde 403 en todo.
class UsuarioRepository(private val api: HorneoApi) {

    suspend fun listar(): Result<List<UsuarioRespuesta>> = runCatching { api.usuarios() }

    suspend fun obtener(id: Long): Result<UsuarioRespuesta> = runCatching { api.usuario(id) }

    // trim(): quita los espacios del principio y del final, que se cuelan fácilmente al escribir.
    // La contraseña no se toca: un espacio puede ser parte de ella.
    suspend fun crear(nombre: String, username: String, password: String, rol: Rol): Result<UsuarioRespuesta> =
        runCatching { api.crearUsuario(CrearUsuarioPeticion(nombre.trim(), username.trim(), password, rol)) }

    suspend fun actualizar(id: Long, nombre: String, rol: Rol): Result<UsuarioRespuesta> =
        runCatching { api.actualizarUsuario(id, ActualizarUsuarioPeticion(nombre.trim(), rol)) }

    suspend fun cambiarPassword(id: Long, password: String): Result<Unit> =
        runCatching { api.cambiarPasswordDeUsuario(id, NuevaPasswordPeticion(password)) }

    // El backend no deja desactivar (ni quitar el rol) al último administrador activo: responde 409
    // con un mensaje que la pantalla puede mostrar tal cual.
    suspend fun desactivar(id: Long): Result<Unit> = runCatching { api.desactivarUsuario(id) }

    suspend fun activar(id: Long): Result<Unit> = runCatching { api.activarUsuario(id) }
}
