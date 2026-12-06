package com.horneo.app.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface HorneoApi {

    @POST("api/login")
    suspend fun login(@Body peticion: LoginPeticion): LoginRespuesta

    // El backend responde 204 No Content (sin cuerpo): por eso la función devuelve Unit.
    @PUT("api/usuarios/yo/password")
    suspend fun cambiarMiPassword(@Body peticion: CambiarMiPasswordPeticion)

    // Gestión de usuarios: todo solo administrador (un empleado recibe 403).
    @GET("api/usuarios")
    suspend fun usuarios(): List<UsuarioRespuesta>

    @GET("api/usuarios/{id}")
    suspend fun usuario(@Path("id") id: Long): UsuarioRespuesta

    @POST("api/usuarios")
    suspend fun crearUsuario(@Body peticion: CrearUsuarioPeticion): UsuarioRespuesta

    @PUT("api/usuarios/{id}")
    suspend fun actualizarUsuario(@Path("id") id: Long, @Body peticion: ActualizarUsuarioPeticion): UsuarioRespuesta

    @PUT("api/usuarios/{id}/password")
    suspend fun cambiarPasswordDeUsuario(@Path("id") id: Long, @Body peticion: NuevaPasswordPeticion)

    // Desactivar no borra al usuario: sus ventas y movimientos siguen apuntando a él.
    @DELETE("api/usuarios/{id}")
    suspend fun desactivarUsuario(@Path("id") id: Long)

    @POST("api/usuarios/{id}/activar")
    suspend fun activarUsuario(@Path("id") id: Long)

    @GET("api/materias-primas")
    suspend fun materiasPrimas(): List<MateriaPrimaRespuesta>

    // {id} se sustituye por el valor del parámetro marcado con @Path("id").
    @GET("api/materias-primas/{id}")
    suspend fun materiaPrima(@Path("id") id: Long): MateriaPrimaRespuesta

    @GET("api/materias-primas/{id}/movimientos")
    suspend fun movimientosDeMateriaPrima(@Path("id") id: Long): List<MovimientoRespuesta>

    // Gestión de materias primas: solo administrador (a un empleado el backend le responde 403).
    @POST("api/materias-primas")
    suspend fun crearMateriaPrima(@Body peticion: CrearMateriaPrimaPeticion): MateriaPrimaRespuesta

    @PUT("api/materias-primas/{id}")
    suspend fun actualizarMateriaPrima(
        @Path("id") id: Long,
        @Body peticion: ActualizarMateriaPrimaPeticion,
    ): MateriaPrimaRespuesta

    // Borrado lógico: responde 204 sin cuerpo. 409 si la usa la receta de un producto activo.
    @DELETE("api/materias-primas/{id}")
    suspend fun desactivarMateriaPrima(@Path("id") id: Long)

    // Como en productos: las desactivadas se piden aparte para poder activarlas otra vez.
    @GET("api/materias-primas/desactivadas")
    suspend fun materiasPrimasDesactivadas(): List<MateriaPrimaRespuesta>

    @POST("api/materias-primas/{id}/activar")
    suspend fun activarMateriaPrima(@Path("id") id: Long)

    @GET("api/productos")
    suspend fun productos(): List<ProductoRespuesta>

    @GET("api/productos/{id}")
    suspend fun producto(@Path("id") id: Long): ProductoRespuesta

    @GET("api/productos/{id}/receta")
    suspend fun recetaDeProducto(@Path("id") id: Long): List<IngredienteRespuesta>

    // Solo administrador: el backend responde 403 si lo pide un empleado.
    @GET("api/productos/{id}/coste")
    suspend fun costeDeProducto(@Path("id") id: Long): CosteRespuesta

    @GET("api/productos/{id}/movimientos")
    suspend fun movimientosDeProducto(@Path("id") id: Long): List<MovimientoRespuesta>

    // Gestión de productos y recetas: solo administrador.
    @POST("api/productos")
    suspend fun crearProducto(@Body peticion: CrearProductoPeticion): ProductoRespuesta

    @PUT("api/productos/{id}")
    suspend fun actualizarProducto(@Path("id") id: Long, @Body peticion: ActualizarProductoPeticion): ProductoRespuesta

    @DELETE("api/productos/{id}")
    suspend fun desactivarProducto(@Path("id") id: Long)

    // Los desactivados no salen en api/productos: se piden aparte para poder activarlos otra vez.
    @GET("api/productos/desactivados")
    suspend fun productosDesactivados(): List<ProductoRespuesta>

    // Responde 204 sin cuerpo, como desactivar.
    @POST("api/productos/{id}/activar")
    suspend fun activarProducto(@Path("id") id: Long)

    @POST("api/productos/{id}/receta")
    suspend fun agregarIngrediente(
        @Path("id") productoId: Long,
        @Body peticion: AgregarIngredientePeticion,
    ): IngredienteRespuesta

    @PUT("api/productos/{id}/receta/{ingredienteId}")
    suspend fun cambiarCantidadIngrediente(
        @Path("id") productoId: Long,
        @Path("ingredienteId") ingredienteId: Long,
        @Body peticion: CambiarCantidadPeticion,
    ): IngredienteRespuesta

    @DELETE("api/productos/{id}/receta/{ingredienteId}")
    suspend fun quitarIngrediente(@Path("id") productoId: Long, @Path("ingredienteId") ingredienteId: Long)

    // Movimientos de materias primas. Los tres devuelven el movimiento creado (201 Created).
    @POST("api/movimientos/entradas/materias-primas")
    suspend fun entradaMateriaPrima(@Body peticion: MovimientoMateriaPrimaPeticion): MovimientoRespuesta

    @POST("api/movimientos/mermas/materias-primas")
    suspend fun mermaMateriaPrima(@Body peticion: MovimientoMateriaPrimaPeticion): MovimientoRespuesta

    // Solo administrador: el backend responde 403 si lo intenta un empleado.
    @POST("api/movimientos/ajustes/materias-primas")
    suspend fun ajusteMateriaPrima(@Body peticion: AjusteMateriaPrimaPeticion): MovimientoRespuesta

    // Movimientos de productos. La entrada solo vale para productos de reventa.
    @POST("api/movimientos/entradas/productos")
    suspend fun entradaProducto(@Body peticion: MovimientoProductoPeticion): MovimientoRespuesta

    @POST("api/movimientos/mermas/productos")
    suspend fun mermaProducto(@Body peticion: MovimientoProductoPeticion): MovimientoRespuesta

    // Solo administrador.
    @POST("api/movimientos/ajustes/productos")
    suspend fun ajusteProducto(@Body peticion: AjusteProductoPeticion): MovimientoRespuesta

    // Producciones de un día. @Query añade el parámetro a la URL: api/producciones?fecha=2026-11-09
    @GET("api/producciones")
    suspend fun producciones(@Query("fecha") fecha: String): List<ProduccionRespuesta>

    @GET("api/producciones/{id}")
    suspend fun produccion(@Path("id") id: Long): ProduccionRespuesta

    @GET("api/producciones/{id}/consumos")
    suspend fun consumosDeProduccion(@Path("id") id: Long): List<ConsumoRespuesta>

    @POST("api/producciones")
    suspend fun registrarProduccion(@Body peticion: RegistrarProduccionPeticion): ProduccionRespuesta

    @GET("api/ventas")
    suspend fun ventas(@Query("fecha") fecha: String): List<VentaRespuesta>

    @GET("api/ventas/{id}")
    suspend fun ticket(@Path("id") id: Long): TicketRespuesta

    // Solo administrador.
    @GET("api/ventas/caja")
    suspend fun caja(@Query("fecha") fecha: String): CajaRespuesta

    @POST("api/ventas")
    suspend fun registrarVenta(@Body peticion: RegistrarVentaPeticion): TicketRespuesta
}
