package com.horneo.app.ui.inicio

import com.horneo.app.data.remote.MateriaPrimaRespuesta
import com.horneo.app.data.remote.ProduccionRespuesta
import com.horneo.app.data.remote.ProductoRespuesta
import com.horneo.app.data.remote.TipoProducto
import com.horneo.app.data.remote.Unidad
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDateTime

class ReglasInicioTest {

    private fun produccion(productoId: Long, producto: String, cantidad: Int) =
        ProduccionRespuesta(productoId * 100 + cantidad, LocalDateTime.of(2026, 11, 18, 7, 0), productoId, producto, cantidad, "Carmen")

    private fun materia(nombre: String, stock: String, minimo: String, bajoMinimo: Boolean) =
        MateriaPrimaRespuesta(1, nombre, Unidad.GRAMO, BigDecimal(stock), BigDecimal(minimo), null, true, bajoMinimo)

    private fun producto(nombre: String, stock: Int) =
        ProductoRespuesta(1, nombre, TipoProducto.ELABORADO, BigDecimal("1.20"), null, stock, true)

    @Test
    fun sumaLasHornadasDeUnMismoProducto() {
        val resumen = resumirProduccion(
            listOf(produccion(1, "Croissant", 24), produccion(2, "Pan", 30), produccion(1, "Croissant", 24))
        )

        assertEquals(listOf(ResumenProduccion(1, "Croissant", 48), ResumenProduccion(2, "Pan", 30)), resumen)
    }

    @Test
    fun siEmpatanVanPorNombre() {
        val resumen = resumirProduccion(listOf(produccion(1, "Pan", 10), produccion(2, "Magdalena", 10)))

        assertEquals(listOf("Magdalena", "Pan"), resumen.map { it.producto })
    }

    @Test
    fun sinProduccionNoHayResumen() {
        assertTrue(resumirProduccion(emptyList()).isEmpty())
    }

    @Test
    fun lasMateriasMasUrgentesVanPrimero() {
        val materias = listOf(
            materia("Azúcar", stock = "900", minimo = "1000", bajoMinimo = true),     // 90 % del mínimo
            materia("Harina", stock = "5000", minimo = "1000", bajoMinimo = false),   // por encima: no sale
            materia("Mantequilla", stock = "100", minimo = "1000", bajoMinimo = true), // 10 % del mínimo
        )

        assertEquals(listOf("Mantequilla", "Azúcar"), materiasBajoMinimo(materias).map { it.nombre })
    }

    @Test
    fun soloSalenLosProductosAgotadosPorNombre() {
        val productos = listOf(producto("Pan", 0), producto("Croissant", 12), producto("Ensaimada", 0))

        assertEquals(listOf("Ensaimada", "Pan"), productosAgotados(productos).map { it.nombre })
    }
}
