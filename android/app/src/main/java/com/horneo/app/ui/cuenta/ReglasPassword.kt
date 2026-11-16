package com.horneo.app.ui.cuenta

// Reglas de las contraseñas. Como las de los movimientos, son funciones normales de Kotlin
// (sin Compose ni Android) para poder probarlas con pruebas unitarias, sin emulador.

// Los mismos límites que pone el backend (@Size en CambiarMiPasswordPeticion y CrearUsuarioPeticion).
// El máximo de 72 viene de BCrypt, el algoritmo con el que el backend guarda las contraseñas:
// solo tiene en cuenta los primeros 72 bytes.
const val PASSWORD_MINIMO = 8
const val PASSWORD_MAXIMO = 72

// Error de una contraseña nueva, o null si es válida. Se usa también al crear usuarios.
fun errorPasswordNueva(password: String): String? = when {
    password.length < PASSWORD_MINIMO -> "Debe tener al menos $PASSWORD_MINIMO caracteres"
    password.length > PASSWORD_MAXIMO -> "No puede tener más de $PASSWORD_MAXIMO caracteres"
    else -> null
}

// Resultado de validar el formulario: un error por campo (null si ese campo está bien).
data class ValidacionCambioPassword(
    val errorActual: String? = null,
    val errorNueva: String? = null,
    val errorRepetida: String? = null,
) {
    val esValido: Boolean get() = errorActual == null && errorNueva == null && errorRepetida == null
}

fun validarCambioPassword(actual: String, nueva: String, repetida: String): ValidacionCambioPassword =
    ValidacionCambioPassword(
        errorActual = if (actual.isEmpty()) "Escribe tu contraseña actual" else null,
        // El backend no lo comprueba, pero cambiarla por la misma no tiene sentido.
        errorNueva = errorPasswordNueva(nueva)
            ?: if (nueva == actual) "Debe ser distinta de la actual" else null,
        errorRepetida = if (repetida != nueva) "No coincide con la contraseña nueva" else null,
    )
