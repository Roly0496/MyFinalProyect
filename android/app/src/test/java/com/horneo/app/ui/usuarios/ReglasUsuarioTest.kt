package com.horneo.app.ui.usuarios

import com.horneo.app.data.remote.Rol
import com.horneo.app.data.remote.UsuarioRespuesta
import org.junit.Assert.assertEquals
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
}
