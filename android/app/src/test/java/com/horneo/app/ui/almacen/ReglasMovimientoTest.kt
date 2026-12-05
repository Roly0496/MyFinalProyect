package com.horneo.app.ui.almacen

import com.horneo.app.data.remote.Unidad
import com.horneo.app.ui.almacen.TipoFormularioMovimiento.AJUSTE
import com.horneo.app.ui.almacen.TipoFormularioMovimiento.ENTRADA
import com.horneo.app.ui.almacen.TipoFormularioMovimiento.MERMA
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ReglasMovimientoTest {

    private val stock = BigDecimal("850.00")

    private fun validar(tipo: TipoFormularioMovimiento, cantidad: String, motivo: String = "") =
        validarMovimiento(tipo, cantidad, motivo, stock, Unidad.GRAMO)

    @Test
    fun aceptaComaYPuntoComoSeparadorDecimal() {
        assertEquals(BigDecimal("1.5"), leerCantidad("1,5"))
        assertEquals(BigDecimal("1.5"), leerCantidad(" 1.5 "))
        assertEquals(BigDecimal("150"), leerCantidad("150"))
    }

    @Test
    fun rechazaLoQueNoEsUnNumero() {
        assertNull(leerCantidad("abc"))
        assertNull(leerCantidad("-5"))
        assertNull(leerCantidad("1,5,0"))
        assertNull(leerCantidad(""))
    }

    @Test
    fun elMensajeDeNumeroNoValidoDependeDeSiAdmiteCero() {
        // En una entrada o una merma la cantidad debe ser mayor que 0; en un ajuste puede ser 0.
        assertEquals("Escribe solo números positivos, por ejemplo 1,5", validar(ENTRADA, "-5").errorCantidad)
        assertEquals("Escribe solo números, sin signo menos, por ejemplo 1,5", validar(AJUSTE, "-5").errorCantidad)
    }

    @Test
    fun enKilosSeConvierteAGramosAntesDeValidar() {
        // Un saco de 25 kg entra como 25000 g, que es lo que se envía al backend.
        val resultado = validarMovimiento(ENTRADA, "25", "", stock, Unidad.GRAMO, enGrande = true)
        assertEquals(BigDecimal("25000"), resultado.cantidad)
        assertEquals(BigDecimal("1250"), validarMovimiento(ENTRADA, "1,25", "", stock, Unidad.GRAMO, enGrande = true).cantidad)
        // En kilos se admiten tres decimales (1,255 kg = 1255 g), pero no cuatro.
        assertTrue(validarMovimiento(ENTRADA, "1,255", "", stock, Unidad.GRAMO, enGrande = true).esValido)
        assertEquals(
            "Como mucho tres decimales",
            validarMovimiento(ENTRADA, "1,2555", "", stock, Unidad.GRAMO, enGrande = true).errorCantidad
        )
        // La merma se compara con el stock en gramos: 1 kg es más que 850 g.
        assertEquals(
            "No puede ser mayor que el stock actual (850 g)",
            validarMovimiento(MERMA, "1", "Caducado", stock, Unidad.GRAMO, enGrande = true).errorCantidad
        )
    }

    @Test
    fun noConfundeElSeparadorDeMilesConDecimales() {
        // "1.000" no se guarda como 1: tiene tres decimales y se rechaza
        assertEquals("Como mucho dos decimales", validar(ENTRADA, "1.000").errorCantidad)
    }

    @Test
    fun unaEntradaValidaNoNecesitaMotivo() {
        val resultado = validar(ENTRADA, "1000")

        assertTrue(resultado.esValido)
        assertEquals(BigDecimal("1000"), resultado.cantidad)
    }

    @Test
    fun laCantidadDebeSerMayorQueCero() {
        assertEquals("La cantidad debe ser mayor que 0", validar(ENTRADA, "0").errorCantidad)
        assertEquals("Escribe la cantidad", validar(ENTRADA, "  ").errorCantidad)
    }

    @Test
    fun laMermaExigeMotivoYNoPuedeSuperarElStock() {
        assertEquals("El motivo es obligatorio", validar(MERMA, "150", motivo = " ").errorMotivo)
        assertEquals(
            "No puede ser mayor que el stock actual (850 g)",
            validar(MERMA, "900", motivo = "Caducada").errorCantidad
        )
        assertTrue(validar(MERMA, "850", motivo = "Caducada").esValido)
    }

    @Test
    fun elAjustePermiteCeroPeroNoElMismoStock() {
        assertTrue(validar(AJUSTE, "0", motivo = "Recuento").esValido)
        assertEquals("El stock ya es 850 g", validar(AJUSTE, "850", motivo = "Recuento").errorCantidad)
    }

    @Test
    fun conErroresNoDevuelveCantidad() {
        val resultado = validar(MERMA, "900", motivo = "Caducada")

        assertFalse(resultado.esValido)
        assertNull(resultado.cantidad)
    }

    @Test
    fun losProductosSoloAdmitenUnidadesEnteras() {
        val stockProducto = BigDecimal(24)
        fun validarProducto(cantidad: String) =
            validarMovimiento(MERMA, cantidad, "Caídos", stockProducto, Unidad.UNIDAD, soloEnteros = true)

        assertTrue(validarProducto("3").esValido)
        assertEquals("Solo unidades enteras, sin decimales", validarProducto("1,5").errorCantidad)
        // También "1.000": no se guarda como 1
        assertEquals("Solo unidades enteras, sin decimales", validarProducto("1.000").errorCantidad)
        assertEquals("No puede ser mayor que el stock actual (24 ud)", validarProducto("30").errorCantidad)
    }

    @Test
    fun lasMateriasPrimasEnUnidadesSiAdmitenDecimales() {
        // Los huevos se cuentan en "ud", pero una receta puede usar 0,1 ud: no es lo mismo que un producto
        val resultado = validarMovimiento(MERMA, "0,5", "Roto", BigDecimal(10), Unidad.UNIDAD)

        assertTrue(resultado.esValido)
    }

    @Test
    fun calculaComoQuedaraElStock() {
        assertEquals(BigDecimal("1850.00"), stockDespues(ENTRADA, BigDecimal("1000"), stock))
        assertEquals(BigDecimal("700.00"), stockDespues(MERMA, BigDecimal("150"), stock))
        assertEquals(BigDecimal("600"), stockDespues(AJUSTE, BigDecimal("600"), stock))
    }
}
