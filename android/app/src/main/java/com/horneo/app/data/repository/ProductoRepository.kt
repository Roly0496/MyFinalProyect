package com.horneo.app.data.repository

import com.horneo.app.data.remote.ActualizarProductoPeticion
import com.horneo.app.data.remote.AgregarIngredientePeticion
import com.horneo.app.data.remote.CambiarCantidadPeticion
import com.horneo.app.data.remote.CosteRespuesta
import com.horneo.app.data.remote.CrearProductoPeticion
import com.horneo.app.data.remote.HorneoApi
import com.horneo.app.data.remote.IngredienteRespuesta
import com.horneo.app.data.remote.MovimientoRespuesta
import com.horneo.app.data.remote.ProductoRespuesta
import com.horneo.app.data.remote.TipoProducto
import java.math.BigDecimal

class ProductoRepository(private val api: HorneoApi) {

    // Productos activos de los dos tipos, ordenados por nombre (el orden lo da el backend).
    suspend fun listar(): Result<List<ProductoRespuesta>> = runCatching { api.productos() }

    suspend fun obtener(id: Long): Result<ProductoRespuesta> = runCatching { api.producto(id) }

    // Receta por unidad. Solo para productos elaborados: para uno de reventa el backend responde 409.
    suspend fun receta(id: Long): Result<List<IngredienteRespuesta>> = runCatching { api.recetaDeProducto(id) }

    // Solo para el administrador: a un empleado el backend le responde 403.
    suspend fun coste(id: Long): Result<CosteRespuesta> = runCatching { api.costeDeProducto(id) }

    // Historial del producto, del más reciente al más antiguo (el orden lo da el backend).
    suspend fun movimientos(id: Long): Result<List<MovimientoRespuesta>> = runCatching { api.movimientosDeProducto(id) }

    // Gestión (solo administrador). precioCompra: null en los elaborados.
    suspend fun crear(
        nombre: String,
        tipo: TipoProducto,
        precioVenta: BigDecimal,
        precioCompra: BigDecimal?,
    ): Result<ProductoRespuesta> = runCatching {
        api.crearProducto(CrearProductoPeticion(nombre.trim(), tipo, precioVenta, precioCompra))
    }

    suspend fun actualizar(
        id: Long,
        nombre: String,
        precioVenta: BigDecimal,
        precioCompra: BigDecimal?,
    ): Result<ProductoRespuesta> = runCatching {
        api.actualizarProducto(id, ActualizarProductoPeticion(nombre.trim(), precioVenta, precioCompra))
    }

    suspend fun desactivar(id: Long): Result<Unit> = runCatching { api.desactivarProducto(id) }

    suspend fun listarDesactivados(): Result<List<ProductoRespuesta>> = runCatching { api.productosDesactivados() }

    suspend fun activar(id: Long): Result<Unit> = runCatching { api.activarProducto(id) }

    // Receta (solo elaborados y solo administrador). Las cantidades son por unidad de producto.
    suspend fun agregarIngrediente(productoId: Long, materiaPrimaId: Long, cantidad: BigDecimal): Result<IngredienteRespuesta> =
        runCatching { api.agregarIngrediente(productoId, AgregarIngredientePeticion(materiaPrimaId, cantidad)) }

    suspend fun cambiarCantidadIngrediente(productoId: Long, ingredienteId: Long, cantidad: BigDecimal): Result<IngredienteRespuesta> =
        runCatching { api.cambiarCantidadIngrediente(productoId, ingredienteId, CambiarCantidadPeticion(cantidad)) }

    suspend fun quitarIngrediente(productoId: Long, ingredienteId: Long): Result<Unit> =
        runCatching { api.quitarIngrediente(productoId, ingredienteId) }
}
