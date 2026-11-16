package com.horneo.app.ui.usuarios

import com.horneo.app.data.remote.Rol
import com.horneo.app.data.remote.UsuarioRespuesta
import com.horneo.app.ui.cuenta.errorPasswordNueva

// Reglas de la gestión de usuarios: funciones normales de Kotlin para probarlas sin emulador.

// Cómo se muestra el rol en pantalla. Lo usan Cuenta, la lista y el formulario de usuarios.
val Rol.texto: String
    get() = when (this) {
        Rol.ADMIN -> "Administrador"
        Rol.EMPLEADO -> "Empleado"
    }

// Orden de la lista: primero los activos, que son con los que se trabaja a diario;
// dentro de cada grupo, por nombre sin distinguir mayúsculas («ana» va antes que «Bea»).
fun ordenarUsuarios(usuarios: List<UsuarioRespuesta>): List<UsuarioRespuesta> =
    usuarios.sortedWith(
        compareByDescending<UsuarioRespuesta> { it.activo }
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.nombre }
    )

// Los mismos límites que pone el backend (@Size en CrearUsuarioPeticion y en la tabla usuario).
const val NOMBRE_MAXIMO = 100
const val USERNAME_MAXIMO = 50

// Resultado de validar el formulario de usuario: un error por campo (null si ese campo está bien).
data class ValidacionUsuario(
    val errorNombre: String? = null,
    val errorUsername: String? = null,
    val errorPassword: String? = null,
) {
    val esValido: Boolean get() = errorNombre == null && errorUsername == null && errorPassword == null
}

// Al crear se validan los tres campos. Al editar, el nombre de usuario y la contraseña no se envían
// (no se pueden cambiar desde aquí), así que solo se valida el nombre.
fun validarUsuario(esNuevo: Boolean, nombre: String, username: String, password: String): ValidacionUsuario =
    ValidacionUsuario(
        errorNombre = when {
            nombre.isBlank() -> "Escribe el nombre"
            nombre.trim().length > NOMBRE_MAXIMO -> "No puede tener más de $NOMBRE_MAXIMO caracteres"
            else -> null
        },
        errorUsername = if (!esNuevo) null else when {
            username.isBlank() -> "Escribe el nombre de usuario"
            username.trim().length > USERNAME_MAXIMO -> "No puede tener más de $USERNAME_MAXIMO caracteres"
            // El backend lo admitiría, pero un espacio en medio es fácil de olvidar al entrar.
            username.trim().contains(' ') -> "Sin espacios (por ejemplo, carmen.lopez)"
            else -> null
        },
        errorPassword = if (esNuevo) errorPasswordNueva(password) else null,
    )
