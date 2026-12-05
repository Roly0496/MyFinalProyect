package com.horneo.app.ui.almacen

import com.horneo.app.data.remote.IngredienteRespuesta
import com.horneo.app.data.remote.MateriaPrimaRespuesta
import java.math.BigDecimal

// Reglas del formulario de ingredientes de una receta, en Kotlin normal para probarlas sin emulador.

// La cantidad es DECIMAL(12,2), como el stock de las materias primas.
private const val DECIMALES_CANTIDAD = 2
private val CANTIDAD_MAXIMA = BigDecimal("9999999999.99")

// Materias primas que se pueden añadir a una receta: las activas (el backend solo lista esas) que
// todavía no están en ella. El backend rechaza repetir una («Harina ya está en la receta de...»),
// así que la app ni siquiera la ofrece.
fun materiasDisponibles(
    materiasPrimas: List<MateriaPrimaRespuesta>,
    receta: List<IngredienteRespuesta>,
): List<MateriaPrimaRespuesta> {
    val enLaReceta = receta.map { it.materiaPrimaId }.toSet()
    return materiasPrimas.filter { it.id !in enLaReceta }
}

// Error de la cantidad por unidad, o null si es correcta. Puede tener decimales aunque la materia
// prima se cuente en unidades: una receta puede usar 0,1 huevos por magdalena.
fun errorCantidadIngrediente(texto: String): String? {
    val cantidad = leerCantidad(texto)
    return when {
        texto.isBlank() -> "Escribe la cantidad"
        cantidad == null -> "Escribe solo números positivos, por ejemplo 50"
        cantidad.scale() > DECIMALES_CANTIDAD -> "Como mucho $DECIMALES_CANTIDAD decimales"
        cantidad.signum() == 0 -> "Debe ser mayor que 0"
        cantidad > CANTIDAD_MAXIMA -> "Es demasiado grande"
        else -> null
    }
}
