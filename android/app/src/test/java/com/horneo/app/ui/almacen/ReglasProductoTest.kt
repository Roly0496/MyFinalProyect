package com.horneo.app.ui.almacen

import com.horneo.app.data.remote.TipoProducto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ReglasProductoTest {

    @Test
    fun unElaboradoNoLlevaPrecioDeCompra() {
        // Aunque haya algo escrito en ese campo (por ejemplo, si antes se eligió Reventa), no se envía
        val validacion = validarProducto("Croissant", TipoProducto.ELABORADO, "1,20", "0,50")

        assertTrue(validacion.esValido)
        assertEquals(0, BigDecimal("1.20").compareTo(validacion.precioVenta))
        assertNull(validacion.precioCompra)
    }

    @Test
    fun unoDeReventaNecesitaPrecioDeCompra() {
        val validacion = validarProducto("Zumo", TipoProducto.REVENTA, "2", "")

        assertEquals("Escribe el precio de compra", validacion.errorPrecioCompra)
    }

    @Test
    fun aceptaUnoDeReventaCorrecto() {
        val validacion = validarProducto("Zumo", TipoProducto.REVENTA, "2", "0,80")

        assertTrue(validacion.esValido)
        assertEquals(0, BigDecimal("0.80").compareTo(validacion.precioCompra))
    }

    @Test
    fun pideNombreYPrecioDeVenta() {
        val validacion = validarProducto("", TipoProducto.ELABORADO, "", "")

        assertEquals("Escribe el nombre", validacion.errorNombre)
        assertEquals("Escribe el precio de venta", validacion.errorPrecioVenta)
        assertNull(validacion.errorPrecioCompra)
    }

    @Test
    fun losPreciosTienenComoMuchoDosDecimales() {
        val validacion = validarProducto("Zumo", TipoProducto.REVENTA, "1,205", "abc")

        assertEquals("Como mucho 2 decimales", validacion.errorPrecioVenta)
        assertEquals("Escribe solo números, sin signo menos, por ejemplo 1,20", validacion.errorPrecioCompra)
    }

    @Test
    fun avisaSiSeVendePorMenosDeLoQueCuesta() {
        assertEquals("Ojo: se vende por menos de lo que cuesta.", avisoPerdida(BigDecimal("0.50"), BigDecimal("0.80")))
        assertNull(avisoPerdida(BigDecimal("2.00"), BigDecimal("0.80")))
        assertNull(avisoPerdida(BigDecimal("1.20"), null))
    }
}
