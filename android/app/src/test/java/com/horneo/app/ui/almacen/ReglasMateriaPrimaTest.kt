package com.horneo.app.ui.almacen

import com.horneo.app.data.remote.Unidad
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ReglasMateriaPrimaTest {

    @Test
    fun elPrecioPorKiloSeEnviaPorGramo() {
        // 0,80 €/kg es lo mismo que 0,0008 €/g
        val validacion = validarMateriaPrima("Harina", "5000", "0,80", Unidad.GRAMO)

        assertTrue(validacion.esValido)
        assertEquals(0, BigDecimal("0.0008").compareTo(validacion.precioUnitario))
        assertEquals(0, BigDecimal("5000").compareTo(validacion.stockMinimo))
    }

    @Test
    fun elPrecioPorUnidadNoSeConvierte() {
        val validacion = validarMateriaPrima("Huevos", "30", "0,25", Unidad.UNIDAD)

        assertEquals(0, BigDecimal("0.25").compareTo(validacion.precioUnitario))
    }

    @Test
    fun alEditarElPrecioVuelveAlKiloSinCerosSobrantes() {
        // El backend devuelve el precio por gramo con 6 decimales
        val porKilo = precioParaMostrar(BigDecimal("0.000800"), Unidad.GRAMO)

        assertEquals("0,8", textoParaEditar(porKilo))
        assertEquals("5000", textoParaEditar(BigDecimal("5000.00")))
    }

    @Test
    fun pideLosTresCampos() {
        val validacion = validarMateriaPrima(" ", "", "", Unidad.GRAMO)

        assertEquals("Escribe el nombre", validacion.errorNombre)
        assertEquals("Escribe el stock mínimo (puede ser 0)", validacion.errorStockMinimo)
        assertEquals("Escribe el precio (puede ser 0)", validacion.errorPrecio)
        assertNull(validacion.precioUnitario)
    }

    @Test
    fun ceroEsValidoEnElMinimoYEnElPrecio() {
        // Una materia prima sin mínimo (nunca avisa) o de la que aún no se sabe el precio
        assertTrue(validarMateriaPrima("Sal", "0", "0", Unidad.GRAMO).esValido)
    }

    @Test
    fun respetaLosDecimalesDeLaBaseDeDatos() {
        val validacion = validarMateriaPrima("Harina", "1,555", "0,8555", Unidad.GRAMO)

        assertEquals("Como mucho 2 decimales", validacion.errorStockMinimo)
        assertEquals("Como mucho 3 decimales", validacion.errorPrecio)
    }

    @Test
    fun rechazaTextoYNumerosNegativos() {
        val validacion = validarMateriaPrima("Harina", "-5", "barato", Unidad.GRAMO)

        assertEquals("Escribe solo números, sin signo menos, por ejemplo 5000", validacion.errorStockMinimo)
        assertEquals("Escribe solo números, sin signo menos, por ejemplo 0,85", validacion.errorPrecio)
    }

    @Test
    fun respetaElMaximoDelNombre() {
        assertFalse(validarMateriaPrima("a".repeat(101), "0", "0", Unidad.GRAMO).esValido)
        assertTrue(validarMateriaPrima("a".repeat(100), "0", "0", Unidad.GRAMO).esValido)
    }

    @Test
    fun elStockMinimoSePuedeEscribirEnKilos() {
        val validacion = validarMateriaPrima("Harina", "5", "0,80", Unidad.GRAMO, minimoEnGrande = true)
        assertEquals(0, BigDecimal("5000").compareTo(validacion.stockMinimo))
        // Con unidades no hay kilos: se queda como está aunque llegue minimoEnGrande.
        val huevos = validarMateriaPrima("Huevos", "5", "0,20", Unidad.UNIDAD, minimoEnGrande = true)
        assertEquals(0, BigDecimal("5").compareTo(huevos.stockMinimo))
        // Y el 0 sigue valiendo en kilos.
        assertTrue(validarMateriaPrima("Sal", "0", "0", Unidad.GRAMO, minimoEnGrande = true).esValido)
    }
}
