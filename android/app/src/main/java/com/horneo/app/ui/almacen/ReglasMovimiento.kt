package com.horneo.app.ui.almacen

import com.horneo.app.data.remote.Unidad
import com.horneo.app.ui.aUnidadBase
import com.horneo.app.ui.formatearCantidad
import kotlinx.serialization.Serializable
import java.math.BigDecimal

// Reglas del formulario de movimientos. Están aparte, en funciones normales de Kotlin (sin Compose
// ni Android), para poder probarlas con pruebas unitarias rápidas, sin emulador.

// Los tres formularios comparten pantalla: cada tipo dice sus textos y si el motivo es obligatorio.
// @Serializable porque el tipo viaja dentro de la ruta de navegación.
@Serializable
enum class TipoFormularioMovimiento(
    val titulo: String,
    val etiquetaCantidad: String,
    val ayudaCantidad: String,
    val motivoObligatorio: Boolean,
    val textoBoton: String,
) {
    ENTRADA("Entrada", "Cantidad que entra", "Se sumará al stock.", false, "Guardar entrada"),
    MERMA("Merma", "Cantidad perdida", "Escríbela en positivo. Se restará del stock.", true, "Guardar merma"),
    AJUSTE("Ajuste", "Stock real contado", "El stock pasará a ser esta cantidad.", true, "Guardar ajuste"),
}

// A qué se aplica el movimiento. El formulario es el mismo; cambian la dirección a la que se envía
// y que los productos se cuentan por unidades enteras.
@Serializable
enum class ElementoMovimiento { MATERIA_PRIMA, PRODUCTO }

// En kilos o litros se pueden escribir tres decimales: 1,250 kg son 1250 g, sin decimales.
const val DECIMALES_EN_GRANDE = 3

// Lee un número escrito por el usuario. Acepta coma o punto como separador decimal, porque en España
// se escribe con coma pero algunos teclados solo muestran el punto. Devuelve null si no es un número.
// No acepta signos ni separador de miles: "1.000" se lee como 1,000 (tres decimales) y lo rechaza
// la regla de los dos decimales, en lugar de guardar 1 cuando el usuario quería decir mil.
fun leerCantidad(texto: String): BigDecimal? {
    val limpio = texto.trim().replace(',', '.')
    if (!Regex("""\d+(\.\d*)?|\.\d+""").matches(limpio)) return null
    return BigDecimal(limpio)
}

data class ResultadoValidacion(
    val cantidad: BigDecimal?,
    val errorCantidad: String?,
    val errorMotivo: String?,
) {
    val esValido: Boolean get() = errorCantidad == null && errorMotivo == null
}

// Comprueba el formulario antes de enviarlo. Son las mismas reglas que aplica el backend: la app las
// repite para avisar al momento y al lado del campo, pero quien decide de verdad es el backend.
fun validarMovimiento(
    tipo: TipoFormularioMovimiento,
    textoCantidad: String,
    motivo: String,
    stockActual: BigDecimal,
    unidad: Unidad,
    // Los productos se cuentan por unidades enteras: no se puede perder medio croissant.
    soloEnteros: Boolean = false,
    // Si se escribe en kilos o litros en lugar de gramos o mililitros.
    enGrande: Boolean = false,
): ResultadoValidacion {
    val escrita = leerCantidad(textoCantidad)
    // Decimales que se pueden escribir: en gramos, los dos de la base de datos; en kilos, tres
    // (1,250 kg = 1250 g), que al pasar a gramos se quedan en ninguno.
    val decimales = if (enGrande) DECIMALES_EN_GRANDE else 2
    // Desde aquí, todo en gramos o mililitros, como el stock y como lo guarda el backend.
    val cantidad = escrita?.let { aUnidadBase(it, enGrande) }
    val errorCantidad = when {
        textoCantidad.isBlank() -> "Escribe la cantidad"
        cantidad == null -> {
            // En un ajuste se escribe el stock real, que puede ser 0: "positivos" no sería verdad.
            val clase = if (tipo == TipoFormularioMovimiento.AJUSTE) "números, sin signo menos," else "números positivos,"
            val ejemplo = if (soloEnteros) "12" else "1,5"
            "Escribe solo $clase por ejemplo $ejemplo"
        }
        // Va antes que la regla de los dos decimales para que "1.000" también dé este mensaje.
        soloEnteros && cantidad.scale() > 0 -> "Solo unidades enteras, sin decimales"
        // En la base de datos las cantidades tienen dos decimales.
        escrita != null && escrita.scale() > decimales -> if (enGrande) "Como mucho tres decimales" else "Como mucho dos decimales"
        // El backend guarda el stock de los productos en un INT.
        soloEnteros && cantidad > BigDecimal(Int.MAX_VALUE) -> "La cantidad es demasiado grande"
        tipo != TipoFormularioMovimiento.AJUSTE && cantidad.signum() == 0 -> "La cantidad debe ser mayor que 0"
        // El stock nunca puede quedar en negativo.
        tipo == TipoFormularioMovimiento.MERMA && cantidad > stockActual ->
            "No puede ser mayor que el stock actual (${formatearCantidad(stockActual, unidad)})"
        // Un ajuste que no cambia nada lo rechazaría el backend.
        tipo == TipoFormularioMovimiento.AJUSTE && cantidad.compareTo(stockActual) == 0 ->
            "El stock ya es ${formatearCantidad(stockActual, unidad)}"
        else -> null
    }
    val errorMotivo = when {
        tipo.motivoObligatorio && motivo.isBlank() -> "El motivo es obligatorio"
        motivo.trim().length > 255 -> "Como mucho 255 caracteres"
        else -> null
    }
    return ResultadoValidacion(if (errorCantidad == null) cantidad else null, errorCantidad, errorMotivo)
}

// Cómo quedará el stock al guardar, para enseñarlo antes de enviar.
fun stockDespues(tipo: TipoFormularioMovimiento, cantidad: BigDecimal, stockActual: BigDecimal): BigDecimal =
    when (tipo) {
        TipoFormularioMovimiento.ENTRADA -> stockActual + cantidad
        TipoFormularioMovimiento.MERMA -> stockActual - cantidad
        TipoFormularioMovimiento.AJUSTE -> cantidad
    }
