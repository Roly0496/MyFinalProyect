package com.horneo.app.ui.usuarios

import com.horneo.app.data.remote.Rol
import com.horneo.app.data.remote.UsuarioRespuesta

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
