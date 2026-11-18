package com.horneo.app.ui.inicio

import com.horneo.app.data.remote.MateriaPrimaRespuesta
import com.horneo.app.data.remote.ProduccionRespuesta
import com.horneo.app.data.remote.ProductoRespuesta
import java.math.RoundingMode

// Reglas de la pantalla de Inicio: qué se muestra en cada sección y en qué orden.
// En Kotlin normal, para probarlas sin emulador.

// Una línea del resumen de producción: lo fabricado hoy de un producto, sumando todas sus hornadas.
data class ResumenProduccion(val productoId: Long, val producto: String, val cantidad: Int)

// Agrupa las producciones del día por producto: tres hornadas de 24 croissants salen como
// «Croissant 72 ud». Primero lo que más se ha producido; si empatan, por nombre.
fun resumirProduccion(producciones: List<ProduccionRespuesta>): List<ResumenProduccion> =
    producciones
        .groupBy { it.productoId }
        .map { (productoId, delProducto) ->
            ResumenProduccion(productoId, delProducto.first().producto, delProducto.sumOf { it.cantidad })
        }
        .sortedWith(compareByDescending<ResumenProduccion> { it.cantidad }.thenBy { it.producto.lowercase() })

// Materias primas bajo mínimo, de la más urgente a la menos: la que tiene menos stock en proporción
// a su mínimo va primero (un 10 % del mínimo es más urgente que un 90 %). El mínimo nunca es 0 aquí:
// para estar por debajo de 0 el stock tendría que ser negativo, y eso no puede pasar.
fun materiasBajoMinimo(materiasPrimas: List<MateriaPrimaRespuesta>): List<MateriaPrimaRespuesta> =
    materiasPrimas
        .filter { it.bajoMinimo && it.stockMinimo.signum() > 0 }
        .sortedBy { it.stockActual.divide(it.stockMinimo, 4, RoundingMode.HALF_UP) }

// Productos con stock 0, por nombre. Los elaborados hay que producirlos y los de reventa, comprarlos.
fun productosAgotados(productos: List<ProductoRespuesta>): List<ProductoRespuesta> =
    productos.filter { it.stockActual == 0 }.sortedBy { it.nombre.lowercase() }
