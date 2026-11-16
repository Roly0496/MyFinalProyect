package com.horneo.app.ui.cuenta

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReglasPasswordTest {

    @Test
    fun aceptaUnCambioCorrecto() {
        assertTrue(validarCambioPassword("antigua123", "nueva12345", "nueva12345").esValido)
    }

    @Test
    fun ochoCaracteresEsElMinimo() {
        assertNull(errorPasswordNueva("12345678"))
        assertEquals("Debe tener al menos 8 caracteres", errorPasswordNueva("1234567"))
    }

    @Test
    fun setentaYDosCaracteresEsElMaximo() {
        assertNull(errorPasswordNueva("a".repeat(72)))
        assertEquals("No puede tener más de 72 caracteres", errorPasswordNueva("a".repeat(73)))
    }

    @Test
    fun pideLaContrasenaActual() {
        val validacion = validarCambioPassword("", "nueva12345", "nueva12345")

        assertFalse(validacion.esValido)
        assertEquals("Escribe tu contraseña actual", validacion.errorActual)
    }

    @Test
    fun laNuevaNoPuedeSerIgualQueLaActual() {
        val validacion = validarCambioPassword("misma1234", "misma1234", "misma1234")

        assertEquals("Debe ser distinta de la actual", validacion.errorNueva)
    }

    @Test
    fun laRepetidaTieneQueCoincidir() {
        val validacion = validarCambioPassword("antigua123", "nueva12345", "nueva12346")

        assertEquals("No coincide con la contraseña nueva", validacion.errorRepetida)
        assertNull(validacion.errorNueva)
    }

    @Test
    fun marcaVariosErroresALaVez() {
        // Así el usuario ve todo lo que tiene que corregir de una vez, no un error cada vez que pulsa.
        val validacion = validarCambioPassword("", "corta", "otra")

        assertEquals("Escribe tu contraseña actual", validacion.errorActual)
        assertEquals("Debe tener al menos 8 caracteres", validacion.errorNueva)
        assertEquals("No coincide con la contraseña nueva", validacion.errorRepetida)
    }
}
