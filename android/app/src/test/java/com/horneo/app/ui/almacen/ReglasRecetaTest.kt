package com.horneo.app.ui.almacen

import com.horneo.app.data.remote.IngredienteRespuesta
import com.horneo.app.data.remote.MateriaPrimaRespuesta
import com.horneo.app.data.remote.Unidad
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class ReglasRecetaTest {

    private fun materia(id: Long, nombre: String) =
        MateriaPrimaRespuesta(id, nombre, Unidad.GRAMO, BigDecimal.ZERO, BigDecimal.ZERO, null, true, false)

    private fun ingrediente(id: Long, materiaPrimaId: Long, nombre: String) =
        IngredienteRespuesta(id, materiaPrimaId, nombre, Unidad.GRAMO, BigDecimal("50"))

    @Test
    fun noOfreceLasQueYaEstanEnLaReceta() {
        val materias = listOf(materia(1, "Azúcar"), materia(2, "Harina"), materia(3, "Mantequilla"))
        val receta = listOf(ingrediente(10, materiaPrimaId = 2, "Harina"))

        assertEquals(listOf("Azúcar", "Mantequilla"), materiasDisponibles(materias, receta).map { it.nombre })
    }

    @Test
    fun conLaRecetaVaciaOfreceTodas() {
        val materias = listOf(materia(1, "Azúcar"), materia(2, "Harina"))

        assertEquals(2, materiasDisponibles(materias, emptyList()).size)
    }

    @Test
    fun aceptaDecimalesAunqueSeCuenteEnUnidades() {
        // 0,1 huevos por magdalena
        assertNull(errorCantidadIngrediente("0,1"))
        assertNull(errorCantidadIngrediente("50"))
    }

    @Test
    fun laCantidadDebeSerMayorQueCero() {
        assertEquals("Escribe la cantidad", errorCantidadIngrediente(""))
        assertEquals("Debe ser mayor que 0", errorCantidadIngrediente("0"))
        assertEquals("Escribe solo números positivos, por ejemplo 50", errorCantidadIngrediente("-5"))
        assertEquals("Como mucho 2 decimales", errorCantidadIngrediente("0,125"))
    }
}
