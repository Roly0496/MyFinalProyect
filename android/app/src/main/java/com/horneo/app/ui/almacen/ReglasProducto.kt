package com.horneo.app.ui.almacen

import com.horneo.app.data.remote.TipoProducto
import java.math.BigDecimal

// Reglas del formulario de productos (alta y edición), en Kotlin normal para probarlas sin emulador.

const val NOMBRE_PRODUCTO_MAXIMO = 100

// Nombre de cada tipo, para las listas, el detalle y el selector del formulario.
val TipoProducto.texto: String
    get() = when (this) {
        TipoProducto.ELABORADO -> "Elaborado"
        TipoProducto.REVENTA -> "Reventa"
    }

// Explicación de cada tipo, para que el administrador elija sabiendo lo que implica.
val TipoProducto.ayuda: String
    get() = when (this) {
        TipoProducto.ELABORADO -> "Se fabrica en el obrador con su receta. Su stock sube al producir."
        TipoProducto.REVENTA -> "Se compra hecho y se vende tal cual. Su stock sube con una entrada."
    }

// Los precios de los productos son DECIMAL(10,2): dos decimales, como se escriben en euros.
private const val DECIMALES_PRECIO = 2
private val PRECIO_MAXIMO = BigDecimal("99999999.99")

data class ValidacionProducto(
    val errorNombre: String? = null,
    val errorPrecioVenta: String? = null,
    val errorPrecioCompra: String? = null,
    // Valores ya leídos, listos para enviar. precioCompra es null en los elaborados (y si hay errores).
    val precioVenta: BigDecimal? = null,
    val precioCompra: BigDecimal? = null,
) {
    val esValido: Boolean get() = errorNombre == null && errorPrecioVenta == null && errorPrecioCompra == null
}

// El mismo criterio para los dos precios: obligatorio, número, dos decimales y que quepa en la base de datos.
private fun errorPrecio(texto: String, precio: BigDecimal?, vacio: String): String? = when {
    texto.isBlank() -> vacio
    precio == null -> "Escribe solo números, sin signo menos, por ejemplo 1,20"
    precio.scale() > DECIMALES_PRECIO -> "Como mucho $DECIMALES_PRECIO decimales"
    precio > PRECIO_MAXIMO -> "Es demasiado grande"
    else -> null
}

fun validarProducto(
    nombre: String,
    tipo: TipoProducto,
    textoPrecioVenta: String,
    textoPrecioCompra: String,
): ValidacionProducto {
    val errorNombre = when {
        nombre.isBlank() -> "Escribe el nombre"
        nombre.trim().length > NOMBRE_PRODUCTO_MAXIMO -> "No puede tener más de $NOMBRE_PRODUCTO_MAXIMO caracteres"
        else -> null
    }

    val precioVenta = leerCantidad(textoPrecioVenta)
    val errorPrecioVenta = errorPrecio(textoPrecioVenta, precioVenta, "Escribe el precio de venta")

    // Misma regla que el backend: el de reventa necesita precio de compra y el elaborado no lo tiene
    // (su coste sale de la receta). En un elaborado, lo que hubiera escrito en ese campo no se mira.
    val precioCompra = if (tipo == TipoProducto.REVENTA) leerCantidad(textoPrecioCompra) else null
    val errorPrecioCompra = if (tipo == TipoProducto.REVENTA) {
        errorPrecio(textoPrecioCompra, precioCompra, "Escribe el precio de compra")
    } else {
        null
    }

    val valido = errorNombre == null && errorPrecioVenta == null && errorPrecioCompra == null
    return ValidacionProducto(
        errorNombre = errorNombre,
        errorPrecioVenta = errorPrecioVenta,
        errorPrecioCompra = errorPrecioCompra,
        precioVenta = if (valido) precioVenta else null,
        precioCompra = if (valido) precioCompra else null,
    )
}

// Aviso (no error) si se vende por menos de lo que cuesta comprarlo: puede ser una oferta, pero
// también un número mal escrito. Solo para los de reventa, que son los que tienen precio de compra.
fun avisoPerdida(precioVenta: BigDecimal?, precioCompra: BigDecimal?): String? =
    if (precioVenta != null && precioCompra != null && precioVenta < precioCompra) {
        "Ojo: se vende por menos de lo que cuesta."
    } else {
        null
    }
