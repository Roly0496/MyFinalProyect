package com.horneo.app.data.remote

import kotlinx.serialization.Serializable
import java.math.BigDecimal

// Mismos valores que el enum Unidad del backend. El símbolo es el que se muestra junto a las cantidades.
@Serializable
enum class Unidad(val simbolo: String) {
    GRAMO("g"),
    MILILITRO("ml"),
    UNIDAD("ud"),
}

// Respuesta de GET /api/materias-primas (MateriaPrimaRespuesta en el backend).
@Serializable
data class MateriaPrimaRespuesta(
    val id: Long,
    val nombre: String,
    val unidad: Unidad,
    @Serializable(with = BigDecimalSerializer::class) val stockActual: BigDecimal,
    @Serializable(with = BigDecimalSerializer::class) val stockMinimo: BigDecimal,
    // Solo llega al administrador; para el empleado viene a null, porque no puede ver costes.
    @Serializable(with = BigDecimalSerializer::class) val precioUnitario: BigDecimal?,
    val activo: Boolean,
    val bajoMinimo: Boolean,
)

// Cuerpo de POST /api/materias-primas (solo administrador). El stock no se envía: empieza en 0 y
// sube con las entradas, para que cada cambio de stock quede como movimiento.
@Serializable
data class CrearMateriaPrimaPeticion(
    val nombre: String,
    val unidad: Unidad,
    @Serializable(with = BigDecimalSerializer::class) val stockMinimo: BigDecimal,
    @Serializable(with = BigDecimalSerializer::class) val precioUnitario: BigDecimal,
)

// Cuerpo de PUT /api/materias-primas/{id}. Sin la unidad: no se puede cambiar, porque dejaría sin
// sentido el historial y las recetas.
@Serializable
data class ActualizarMateriaPrimaPeticion(
    val nombre: String,
    @Serializable(with = BigDecimalSerializer::class) val stockMinimo: BigDecimal,
    @Serializable(with = BigDecimalSerializer::class) val precioUnitario: BigDecimal,
)
