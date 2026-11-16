package com.horneo.app.ui.usuarios

import com.horneo.app.data.remote.Rol
import com.horneo.app.data.remote.UsuarioRespuesta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReglasUsuarioTest {

    private fun usuario(id: Long, nombre: String, activo: Boolean = true) =
        UsuarioRespuesta(id, nombre, nombre.lowercase(), Rol.EMPLEADO, activo)

    @Test
    fun losActivosVanPrimeroYLuegoPorNombre() {
        val usuarios = listOf(
            usuario(1, "Luis", activo = false),
            usuario(2, "Carmen"),
            usuario(3, "Ana", activo = false),
            usuario(4, "Bea"),
        )

        assertEquals(listOf("Bea", "Carmen", "Ana", "Luis"), ordenarUsuarios(usuarios).map { it.nombre })
    }

    @Test
    fun ordenaSinDistinguirMayusculas() {
        val usuarios = listOf(usuario(1, "bea"), usuario(2, "Ana"), usuario(3, "carmen"))

        assertEquals(listOf("Ana", "bea", "carmen"), ordenarUsuarios(usuarios).map { it.nombre })
    }

    @Test
    fun traduceElRol() {
        assertEquals("Administrador", Rol.ADMIN.texto)
        assertEquals("Empleado", Rol.EMPLEADO.texto)
    }

    @Test
    fun aceptaUnUsuarioNuevoCorrecto() {
        assertTrue(validarUsuario(esNuevo = true, "Carmen López", "carmen", "secreta123").esValido)
    }

    @Test
    fun alCrearPideLosTresCampos() {
        val validacion = validarUsuario(esNuevo = true, " ", "", "")

        assertEquals("Escribe el nombre", validacion.errorNombre)
        assertEquals("Escribe el nombre de usuario", validacion.errorUsername)
        assertEquals("Debe tener al menos 8 caracteres", validacion.errorPassword)
    }

    @Test
    fun elNombreDeUsuarioNoPuedeTenerEspaciosEnMedio() {
        assertEquals(
            "Sin espacios (por ejemplo, carmen.lopez)",
            validarUsuario(esNuevo = true, "Carmen", "carmen lopez", "secreta123").errorUsername
        )
        // Los espacios de los extremos no cuentan: el repositorio los quita antes de enviar.
        assertNull(validarUsuario(esNuevo = true, "Carmen", " carmen ", "secreta123").errorUsername)
    }

    @Test
    fun respetaLosMaximosDelBackend() {
        val validacion = validarUsuario(esNuevo = true, "a".repeat(101), "b".repeat(51), "secreta123")

        assertEquals("No puede tener más de 100 caracteres", validacion.errorNombre)
        assertEquals("No puede tener más de 50 caracteres", validacion.errorUsername)
    }

    @Test
    fun alEditarSoloSeValidaElNombre() {
        // El nombre de usuario y la contraseña no se envían al editar, así que no se comprueban.
        assertTrue(validarUsuario(esNuevo = false, "Carmen", "", "").esValido)
        assertFalse(validarUsuario(esNuevo = false, "", "", "").esValido)
    }
}
