package com.horneo.app.ui.almacen

import com.horneo.app.data.remote.Unidad
import com.horneo.app.ui.aUnidadBase
import com.horneo.app.ui.simboloGrande
import java.math.BigDecimal

// Reglas del formulario de materias primas (alta y edición). Como en ReglasMovimiento, son funciones
// normales de Kotlin para poder probarlas sin emulador.

// Máximo del nombre en la base de datos (VARCHAR(100)), igual que en el backend.
const val NOMBRE_MATERIA_PRIMA_MAXIMO = 100

// Nombre de cada unidad para el selector del formulario. Se ven las dos formas de escribirla (g y kg),
// porque se guarda en gramos pero se puede escribir y se ve también en kilos.
val Unidad.texto: String
    get() = when (this) {
        Unidad.GRAMO -> "g / kg"
        Unidad.MILILITRO -> "ml / l"
        Unidad.UNIDAD -> "Unidades"
    }

// El backend guarda el precio por unidad base (euros por gramo o por mililitro), pero nadie compra la
// harina pensando en 0,0008 €/g: en el formulario se escribe por kilo o por litro, como en la factura,
// y como ya se muestra en el detalle (formatearPrecioUnitario).
private val MIL = BigDecimal(1000)

private fun Unidad.factorPrecio(): BigDecimal = if (this == Unidad.UNIDAD) BigDecimal.ONE else MIL

// Texto que acompaña al campo del precio: "€/kg", "€/l" o "€/ud".
val Unidad.etiquetaPrecio: String
    get() = when (this) {
        Unidad.GRAMO -> "€/kg"
        Unidad.MILILITRO -> "€/l"
        Unidad.UNIDAD -> "€/ud"
    }

// Del precio escrito (por kilo, litro o unidad) al que espera el backend (por gramo, mililitro o unidad).
// 0,80 €/kg → 0,0008 €/g. La división es exacta: dividir entre 1000 solo mueve la coma.
fun precioParaEnviar(precioEscrito: BigDecimal, unidad: Unidad): BigDecimal =
    precioEscrito.divide(unidad.factorPrecio())

// Al revés, para rellenar el formulario al editar: 0,0008 €/g → 0,8 €/kg.
fun precioParaMostrar(precioBase: BigDecimal, unidad: Unidad): BigDecimal =
    precioBase.multiply(unidad.factorPrecio())

// Un número como se escribiría a mano, para ponerlo en un campo: coma decimal y sin ceros sobrantes
// (5000.00 → "5000", 0.80 → "0,8"). Sin separador de miles, porque leerCantidad no lo acepta.
fun textoParaEditar(numero: BigDecimal): String =
    numero.stripTrailingZeros().toPlainString().replace('.', ',')

// Decimales que admite la base de datos: el stock tiene 2 y el precio por unidad base, 6. Como el precio
// por kilo o por litro se divide entre 1000, ahí caben 3; por unidad, también se limita a 3 para que la
// regla sea la misma en los tres casos (0,125 € por huevo sigue siendo posible).
private const val DECIMALES_STOCK = 2
private const val DECIMALES_PRECIO = 3

// Límites para no enviar números que no caben en la base de datos (DECIMAL(12,2) y DECIMAL(12,6)).
private val STOCK_MAXIMO = BigDecimal("9999999999.99")
private val PRECIO_MAXIMO = BigDecimal("999999")

data class ValidacionMateriaPrima(
    val errorNombre: String? = null,
    val errorStockMinimo: String? = null,
    val errorPrecio: String? = null,
    // Valores ya convertidos, listos para enviar (null si hay algún error).
    val stockMinimo: BigDecimal? = null,
    val precioUnitario: BigDecimal? = null,
) {
    val esValido: Boolean get() = errorNombre == null && errorStockMinimo == null && errorPrecio == null
}

fun validarMateriaPrima(
    nombre: String,
    textoStockMinimo: String,
    textoPrecio: String,
    unidad: Unidad,
    // Si el stock mínimo se ha escrito en kilos o litros. Con unidades no cuenta: no tienen.
    minimoEnGrande: Boolean = false,
): ValidacionMateriaPrima {
    val errorNombre = when {
        nombre.isBlank() -> "Escribe el nombre"
        nombre.trim().length > NOMBRE_MATERIA_PRIMA_MAXIMO -> "No puede tener más de $NOMBRE_MATERIA_PRIMA_MAXIMO caracteres"
        else -> null
    }

    val enGrande = minimoEnGrande && unidad.simboloGrande != null
    val minimoEscrito = leerCantidad(textoStockMinimo)
    // En gramos o mililitros, que es como lo guarda el backend.
    val stockMinimo = minimoEscrito?.let { aUnidadBase(it, enGrande) }
    val errorStockMinimo = when {
        textoStockMinimo.isBlank() -> "Escribe el stock mínimo (puede ser 0)"
        minimoEscrito == null || stockMinimo == null ->
            "Escribe solo números, sin signo menos, por ejemplo ${if (enGrande) "5" else "5000"}"
        // En kilos caben tres decimales (1,250 kg = 1250 g); en gramos, los dos de la base de datos.
        enGrande && minimoEscrito.scale() > DECIMALES_EN_GRANDE -> "Como mucho $DECIMALES_EN_GRANDE decimales"
        !enGrande && minimoEscrito.scale() > DECIMALES_STOCK -> "Como mucho $DECIMALES_STOCK decimales"
        stockMinimo > STOCK_MAXIMO -> "Es demasiado grande"
        else -> null
    }

    val precio = leerCantidad(textoPrecio)
    val errorPrecio = when {
        textoPrecio.isBlank() -> "Escribe el precio (puede ser 0)"
        precio == null -> "Escribe solo números, sin signo menos, por ejemplo 0,85"
        precio.scale() > DECIMALES_PRECIO -> "Como mucho $DECIMALES_PRECIO decimales"
        precio > PRECIO_MAXIMO -> "Es demasiado grande"
        else -> null
    }

    val valido = errorNombre == null && errorStockMinimo == null && errorPrecio == null
    return ValidacionMateriaPrima(
        errorNombre = errorNombre,
        errorStockMinimo = errorStockMinimo,
        errorPrecio = errorPrecio,
        stockMinimo = if (valido) stockMinimo else null,
        precioUnitario = if (valido) precio?.let { precioParaEnviar(it, unidad) } else null,
    )
}
