package com.horneo.app.data.remote

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class UsuarioDtosTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun leeUnUsuarioDesactivado() {
        // JSON con la misma forma que devuelve GET /api/usuarios
        val usuario = json.decodeFromString<UsuarioRespuesta>(
            """{"id":2,"nombre":"Carmen","username":"carmen","rol":"EMPLEADO","activo":false}"""
        )

        assertEquals("carmen", usuario.username)
        assertEquals(Rol.EMPLEADO, usuario.rol)
        assertFalse(usuario.activo)
    }

    @Test
    fun escribeElCambioDeMiPasswordConLosNombresDelBackend() {
        val peticion = CambiarMiPasswordPeticion("antigua123", "nueva12345")

        assertEquals(
            """{"passwordActual":"antigua123","passwordNueva":"nueva12345"}""",
            json.encodeToString(peticion)
        )
    }

    @Test
    fun escribeElAltaConElRolComoTexto() {
        val peticion = CrearUsuarioPeticion("Carmen", "carmen", "secreta123", Rol.EMPLEADO)

        // El rol viaja como el nombre del enum, igual que lo espera el enum Rol de Java
        assertEquals(
            """{"nombre":"Carmen","username":"carmen","password":"secreta123","rol":"EMPLEADO"}""",
            json.encodeToString(peticion)
        )
    }
}
