package com.horneo.app.ui.navegacion

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.horneo.app.data.local.Sesion
import com.horneo.app.data.remote.Rol
import com.horneo.app.ui.almacen.AlmacenScreen
import com.horneo.app.ui.almacen.DetalleMateriaPrimaScreen
import com.horneo.app.ui.almacen.DetalleProductoScreen
import com.horneo.app.ui.almacen.ElementoMovimiento
import com.horneo.app.ui.almacen.FormularioIngredienteScreen
import com.horneo.app.ui.almacen.FormularioMateriaPrimaScreen
import com.horneo.app.ui.almacen.FormularioMovimientoScreen
import com.horneo.app.ui.almacen.FormularioProductoScreen
import com.horneo.app.ui.almacen.MateriasPrimasDesactivadasScreen
import com.horneo.app.ui.almacen.ProductosDesactivadosScreen
import com.horneo.app.ui.cuenta.CambiarPasswordScreen
import com.horneo.app.ui.cuenta.CuentaScreen
import com.horneo.app.ui.inicio.InicioScreen
import com.horneo.app.ui.produccion.DetalleProduccionScreen
import com.horneo.app.ui.produccion.ProduccionScreen
import com.horneo.app.ui.produccion.RegistrarProduccionScreen
import com.horneo.app.ui.usuarios.FormularioUsuarioScreen
import com.horneo.app.ui.usuarios.UsuariosScreen
import com.horneo.app.ui.ventas.NuevaVentaScreen
import com.horneo.app.ui.ventas.TicketScreen
import com.horneo.app.ui.ventas.VentasScreen

// Pantalla principal con sesión iniciada: barra inferior con las cuatro tareas del día a día
// y, en el centro, la pantalla de la pestaña activa.
@Composable
fun PantallaPrincipal(sesion: Sesion, modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    // Se vuelve a dibujar cada vez que cambia la pantalla actual, para marcar la pestaña activa.
    val entradaActual by navController.currentBackStackEntryAsState()
    val destinoActual = entradaActual?.destination
    // launchSingleTop: si ya se está en Cuenta, no se abre otra encima.
    val abrirCuenta = { navController.navigate(CuentaRuta) { launchSingleTop = true } }

    // Para los atajos de Inicio: cambia a la pestaña como si se tocara en la barra inferior y, si hace
    // falta, abre encima una de sus pantallas. Así la barra marca siempre la pestaña en la que se está
    // y el botón Atrás lleva a la lista de esa pestaña. No restaura el estado guardado de la pestaña
    // (restoreState), para que el atajo abra siempre lo que dice y no lo que se dejó abierto allí.
    fun abrirEnPestana(pestana: Any, destino: Any? = null) {
        navController.navigate(pestana) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
        }
        if (destino != null) navController.navigate(destino)
    }

    Scaffold(
        modifier = modifier,
        bottomBar = {
            NavigationBar {
                Pestana.entries.forEach { pestana ->
                    // hierarchy: la pestaña sigue marcada aunque se abra una pantalla "dentro" de ella.
                    val seleccionada = destinoActual?.hierarchy?.any { it.hasRoute(pestana.ruta::class) } == true
                    NavigationBarItem(
                        selected = seleccionada,
                        onClick = {
                            navController.navigate(pestana.ruta) {
                                // Al cambiar de pestaña no se apilan pantallas: se vuelve a la de inicio
                                // y se guarda/restaura el estado de cada pestaña.
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        // Sin descripción: el texto de la pestaña ya la nombra (TalkBack no la lee dos veces).
                        icon = { Icon(painterResource(pestana.icono), contentDescription = null) },
                        label = { Text(pestana.etiqueta) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = InicioRuta,
            // consumeWindowInsets avisa a las pantallas de dentro de que el hueco de las barras del sistema
            // ya está cubierto, para que su TopAppBar no lo vuelva a dejar.
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            composable<InicioRuta> {
                InicioScreen(
                    sesion = sesion,
                    onCuenta = abrirCuenta,
                    onNuevaVenta = { abrirEnPestana(VentasGrafo, NuevaVentaRuta) },
                    onRegistrarProduccion = { abrirEnPestana(ProduccionGrafo, RegistrarProduccionRuta()) },
                    onMateriaPrima = { materiaPrima ->
                        abrirEnPestana(AlmacenGrafo, DetalleMateriaPrimaRuta(materiaPrima.id, materiaPrima.nombre))
                    },
                    onProducto = { producto ->
                        abrirEnPestana(AlmacenGrafo, DetalleProductoRuta(producto.id, producto.nombre))
                    },
                    onVerProduccion = { abrirEnPestana(ProduccionGrafo) },
                    onVerVentas = { abrirEnPestana(VentasGrafo) }
                )
            }
            composable<CuentaRuta> {
                CuentaScreen(
                    sesion = sesion,
                    onVolver = { navController.popBackStack() },
                    onCambiarPassword = { navController.navigate(CambiarPasswordRuta) },
                    onUsuarios = { navController.navigate(UsuariosRuta) }
                )
            }
            composable<UsuariosRuta> {
                UsuariosScreen(
                    miId = sesion.usuarioId,
                    onVolver = { navController.popBackStack() },
                    onNuevoUsuario = { navController.navigate(FormularioUsuarioRuta()) },
                    onUsuario = { usuario -> navController.navigate(FormularioUsuarioRuta(usuario.id)) }
                )
            }
            composable<FormularioUsuarioRuta> {
                FormularioUsuarioScreen(
                    // Cerrar y guardar vuelven a la lista, que se recarga sola al volver a verse.
                    onCerrar = { navController.popBackStack() },
                    onGuardado = { navController.popBackStack() }
                )
            }
            composable<DetalleProduccionRuta> {
                DetalleProduccionScreen(onVolver = { navController.popBackStack() })
            }
            composable<TicketDesdeHistorialRuta> { entrada ->
                // Una venta ya cobrada: sin el botón «Nueva venta», que solo sale al acabar de cobrar.
                TicketScreen(
                    ventaId = entrada.toRoute<TicketDesdeHistorialRuta>().ventaId,
                    recienCobrada = false,
                    onCerrar = { navController.popBackStack() },
                    onNuevaVenta = {}
                )
            }
            composable<CambiarPasswordRuta> {
                CambiarPasswordScreen(
                    onCerrar = { navController.popBackStack() },
                    onGuardado = { navController.popBackStack() }
                )
            }
            navigation<AlmacenGrafo>(startDestination = AlmacenRuta) {
                composable<AlmacenRuta> {
                    AlmacenScreen(
                        onMateriaPrimaClick = { materiaPrima ->
                            navController.navigate(DetalleMateriaPrimaRuta(materiaPrima.id, materiaPrima.nombre))
                        },
                        onProductoClick = { producto ->
                            navController.navigate(DetalleProductoRuta(producto.id, producto.nombre))
                        },
                        onCuenta = abrirCuenta,
                        esAdmin = sesion.rol == Rol.ADMIN,
                        onNuevaMateriaPrima = { navController.navigate(FormularioMateriaPrimaRuta()) },
                        onNuevoProducto = { navController.navigate(FormularioProductoRuta()) },
                        onProductosDesactivados = { navController.navigate(ProductosDesactivadosRuta) },
                        onMateriasPrimasDesactivadas = { navController.navigate(MateriasPrimasDesactivadasRuta) }
                    )
                }
                composable<ProductosDesactivadosRuta> {
                    ProductosDesactivadosScreen(onVolver = { navController.popBackStack() })
                }
                composable<MateriasPrimasDesactivadasRuta> {
                    MateriasPrimasDesactivadasScreen(onVolver = { navController.popBackStack() })
                }
                composable<DetalleMateriaPrimaRuta> { entrada ->
                    // toRoute convierte la entrada de navegación en la ruta con sus datos (id y nombre).
                    val ruta = entrada.toRoute<DetalleMateriaPrimaRuta>()
                    DetalleMateriaPrimaScreen(
                        nombre = ruta.nombre,
                        esAdmin = sesion.rol == Rol.ADMIN,
                        onVolver = { navController.popBackStack() },
                        onMovimiento = { tipo ->
                            navController.navigate(
                                FormularioMovimientoRuta(ruta.id, ruta.nombre, tipo, ElementoMovimiento.MATERIA_PRIMA)
                            )
                        },
                        onEditar = { navController.navigate(FormularioMateriaPrimaRuta(ruta.id)) },
                        onProduccion = { id -> navController.navigate(DetalleProduccionRuta(id)) },
                        onVenta = { id -> navController.navigate(TicketDesdeHistorialRuta(id)) }
                    )
                }
                composable<DetalleProductoRuta> { entrada ->
                    val ruta = entrada.toRoute<DetalleProductoRuta>()
                    DetalleProductoScreen(
                        nombre = ruta.nombre,
                        esAdmin = sesion.rol == Rol.ADMIN,
                        onVolver = { navController.popBackStack() },
                        onMovimiento = { tipo ->
                            navController.navigate(
                                FormularioMovimientoRuta(ruta.id, ruta.nombre, tipo, ElementoMovimiento.PRODUCTO)
                            )
                        },
                        onProducir = { navController.navigate(RegistrarProduccionRuta(ruta.id)) },
                        onEditar = { navController.navigate(FormularioProductoRuta(ruta.id)) },
                        onAnadirIngrediente = {
                            navController.navigate(FormularioIngredienteRuta(ruta.id, ruta.nombre))
                        },
                        onIngrediente = { ingrediente ->
                            navController.navigate(FormularioIngredienteRuta(ruta.id, ruta.nombre, ingrediente.id))
                        },
                        onProduccion = { id -> navController.navigate(DetalleProduccionRuta(id)) },
                        onVenta = { id -> navController.navigate(TicketDesdeHistorialRuta(id)) }
                    )
                }
                composable<FormularioIngredienteRuta> { entrada ->
                    val ruta = entrada.toRoute<FormularioIngredienteRuta>()
                    FormularioIngredienteScreen(
                        productoNombre = ruta.productoNombre,
                        onCerrar = { navController.popBackStack() },
                        // Vuelve al detalle, que se recarga al verse: receta, coste y margen al día.
                        onTerminado = { navController.popBackStack() }
                    )
                }
                composable<FormularioProductoRuta> { entrada ->
                    val esNuevo = entrada.toRoute<FormularioProductoRuta>().id == NUEVO_PRODUCTO
                    FormularioProductoScreen(
                        onCerrar = { navController.popBackStack() },
                        // Igual que en materias primas. Al crear un elaborado, su detalle muestra que aún no
                        // tiene receta, que es lo siguiente que hay que hacer para poder producirlo.
                        onGuardado = { producto ->
                            navController.navigate(DetalleProductoRuta(producto.id, producto.nombre)) {
                                if (esNuevo) {
                                    popUpTo<FormularioProductoRuta> { inclusive = true }
                                } else {
                                    popUpTo<DetalleProductoRuta> { inclusive = true }
                                }
                            }
                        },
                        onDesactivado = { navController.popBackStack(AlmacenRuta, inclusive = false) }
                    )
                }
                composable<FormularioMateriaPrimaRuta> { entrada ->
                    val esNueva = entrada.toRoute<FormularioMateriaPrimaRuta>().id == NUEVA_MATERIA_PRIMA
                    FormularioMateriaPrimaScreen(
                        onCerrar = { navController.popBackStack() },
                        // Al guardar se abre el detalle con el nombre que ha guardado el backend.
                        // Al crear, el formulario se sustituye por el detalle (para registrar la primera
                        // entrada); al editar, se sustituye también el detalle antiguo, que tenía el nombre
                        // anterior en la ruta.
                        onGuardada = { materiaPrima ->
                            val detalle = DetalleMateriaPrimaRuta(materiaPrima.id, materiaPrima.nombre)
                            navController.navigate(detalle) {
                                if (esNueva) {
                                    popUpTo<FormularioMateriaPrimaRuta> { inclusive = true }
                                } else {
                                    popUpTo<DetalleMateriaPrimaRuta> { inclusive = true }
                                }
                            }
                        },
                        // Desactivada ya no tiene detalle que ver: se vuelve directamente a la lista.
                        onDesactivada = { navController.popBackStack(AlmacenRuta, inclusive = false) }
                    )
                }
                composable<FormularioMovimientoRuta> { entrada ->
                    val ruta = entrada.toRoute<FormularioMovimientoRuta>()
                    FormularioMovimientoScreen(
                        nombre = ruta.nombre,
                        // Cerrar y guardar vuelven los dos al detalle.
                        onCerrar = { navController.popBackStack() },
                        onGuardado = { navController.popBackStack() }
                    )
                }
            }
            navigation<ProduccionGrafo>(startDestination = ProduccionRuta) {
                composable<ProduccionRuta> {
                    ProduccionScreen(
                        onRegistrar = { navController.navigate(RegistrarProduccionRuta()) },
                        onProduccion = { produccion -> navController.navigate(DetalleProduccionRuta(produccion.id)) },
                        onCuenta = abrirCuenta
                    )
                }
                composable<RegistrarProduccionRuta> {
                    RegistrarProduccionScreen(
                        // Cerrar y guardar vuelven a la pantalla anterior (la lista o el detalle del producto).
                        onCerrar = { navController.popBackStack() },
                        onGuardado = { navController.popBackStack() }
                    )
                }
            }
            navigation<VentasGrafo>(startDestination = VentasRuta) {
                composable<VentasRuta> {
                    VentasScreen(
                        onNuevaVenta = { navController.navigate(NuevaVentaRuta) },
                        onVenta = { venta -> navController.navigate(TicketRuta(venta.id)) },
                        onCuenta = abrirCuenta
                    )
                }
                composable<NuevaVentaRuta> {
                    NuevaVentaScreen(
                        onCerrar = { navController.popBackStack() },
                        onCobrado = { ventaId ->
                            // El ticket sustituye a la venta: al salir del ticket se vuelve a la lista,
                            // no a una venta ya cobrada.
                            navController.navigate(TicketRuta(ventaId, recienCobrada = true)) {
                                popUpTo<NuevaVentaRuta> { inclusive = true }
                            }
                        }
                    )
                }
                composable<TicketRuta> { entrada ->
                    val ruta = entrada.toRoute<TicketRuta>()
                    TicketScreen(
                        ventaId = ruta.ventaId,
                        recienCobrada = ruta.recienCobrada,
                        onCerrar = { navController.popBackStack() },
                        // Otra venta: el ticket se sustituye por una venta nueva, vacía.
                        onNuevaVenta = {
                            navController.navigate(NuevaVentaRuta) {
                                popUpTo<TicketRuta> { inclusive = true }
                            }
                        }
                    )
                }
            }
        }
    }
}
