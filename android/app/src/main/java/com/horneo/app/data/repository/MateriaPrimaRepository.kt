package com.horneo.app.data.repository

import com.horneo.app.data.remote.ActualizarMateriaPrimaPeticion
import com.horneo.app.data.remote.CrearMateriaPrimaPeticion
import com.horneo.app.data.remote.HorneoApi
import com.horneo.app.data.remote.MateriaPrimaRespuesta
import com.horneo.app.data.remote.MovimientoRespuesta
import com.horneo.app.data.remote.Unidad
import java.math.BigDecimal

class MateriaPrimaRepository(private val api: HorneoApi) {

    // Materias primas activas, ordenadas por nombre (el orden lo da el backend).
    suspend fun listar(): Result<List<MateriaPrimaRespuesta>> = runCatching { api.materiasPrimas() }

    suspend fun obtener(id: Long): Result<MateriaPrimaRespuesta> = runCatching { api.materiaPrima(id) }

    // Historial de una materia prima, del más reciente al más antiguo (el orden lo da el backend).
    suspend fun movimientos(id: Long): Result<List<MovimientoRespuesta>> =
        runCatching { api.movimientosDeMateriaPrima(id) }

    // Gestión (solo administrador). Al nombre se le quitan los espacios de los extremos, como en Usuarios.
    suspend fun crear(
        nombre: String,
        unidad: Unidad,
        stockMinimo: BigDecimal,
        precioUnitario: BigDecimal,
    ): Result<MateriaPrimaRespuesta> = runCatching {
        api.crearMateriaPrima(CrearMateriaPrimaPeticion(nombre.trim(), unidad, stockMinimo, precioUnitario))
    }

    suspend fun actualizar(
        id: Long,
        nombre: String,
        stockMinimo: BigDecimal,
        precioUnitario: BigDecimal,
    ): Result<MateriaPrimaRespuesta> = runCatching {
        api.actualizarMateriaPrima(id, ActualizarMateriaPrimaPeticion(nombre.trim(), stockMinimo, precioUnitario))
    }

    suspend fun desactivar(id: Long): Result<Unit> = runCatching { api.desactivarMateriaPrima(id) }

    suspend fun listarDesactivadas(): Result<List<MateriaPrimaRespuesta>> =
        runCatching { api.materiasPrimasDesactivadas() }

    suspend fun activar(id: Long): Result<Unit> = runCatching { api.activarMateriaPrima(id) }
}
