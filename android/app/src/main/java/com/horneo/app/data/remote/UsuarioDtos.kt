package com.horneo.app.data.remote

import kotlinx.serialization.Serializable

// Un usuario (UsuarioRespuesta en el backend). Nunca trae la contraseña.
@Serializable
data class UsuarioRespuesta(val id: Long, val nombre: String, val username: String, val rol: Rol, val activo: Boolean)

// Petición de PUT /api/usuarios/yo/password. Se pide la contraseña actual para que nadie pueda
// cambiarla con el móvil de otro que se haya dejado la sesión abierta.
@Serializable
data class CambiarMiPasswordPeticion(val passwordActual: String, val passwordNueva: String)

// Solo administrador: alta de un usuario (POST /api/usuarios).
@Serializable
data class CrearUsuarioPeticion(val nombre: String, val username: String, val password: String, val rol: Rol)

// Solo administrador: edición (PUT /api/usuarios/{id}). El nombre de usuario no se puede cambiar,
// y la contraseña va aparte (NuevaPasswordPeticion).
@Serializable
data class ActualizarUsuarioPeticion(val nombre: String, val rol: Rol)

// Solo administrador: poner una contraseña nueva a otro usuario (PUT /api/usuarios/{id}/password),
// por ejemplo si se le ha olvidado. No hace falta saber la anterior.
@Serializable
data class NuevaPasswordPeticion(val password: String)
