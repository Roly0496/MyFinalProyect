package com.horneo.app.ui.navegacion

import androidx.annotation.DrawableRes
import com.horneo.app.R
import com.horneo.app.ui.almacen.ElementoMovimiento
import com.horneo.app.ui.almacen.TipoFormularioMovimiento
import kotlinx.serialization.Serializable

// Rutas de navegación "con tipos" (type-safe): cada pantalla es un objeto en lugar de un texto,
// así el compilador avisa si una ruta está mal escrita. @Serializable es necesario porque
// Navigation Compose convierte la ruta en texto internamente.
@Serializable
data object InicioRuta

// El Almacén es un grupo de pantallas (un subgrafo): la lista y los detalles que se abren desde ella.
// La pestaña apunta al grupo, así sigue marcada mientras se está en cualquiera de sus pantallas.
@Serializable
data object AlmacenGrafo

@Serializable
data object AlmacenRuta

// Ruta con datos: lleva el id para pedir la materia prima y el nombre para el título,
// que así se ve desde el primer momento, sin esperar a que lleguen los datos.
@Serializable
data class DetalleMateriaPrimaRuta(val id: Long, val nombre: String)

@Serializable
data class DetalleProductoRuta(val id: Long, val nombre: String)

// El mismo formulario sirve para entrada, merma y ajuste, de materias primas y de productos:
// el tipo y el elemento viajan en la ruta.
@Serializable
data class FormularioMovimientoRuta(
    val id: Long,
    val nombre: String,
    val tipo: TipoFormularioMovimiento,
    val elemento: ElementoMovimiento,
)

// Alta y edición de una materia prima (solo administrador): -1 para crear, el id para editar.
@Serializable
data class FormularioMateriaPrimaRuta(val id: Long = NUEVA_MATERIA_PRIMA)

const val NUEVA_MATERIA_PRIMA = -1L

// Alta y edición de un producto (solo administrador), igual que la de materias primas.
@Serializable
data class FormularioProductoRuta(val id: Long = NUEVO_PRODUCTO)

const val NUEVO_PRODUCTO = -1L

// Detalle de una producción. Va fuera de las pestañas (como Cuenta) porque se abre desde dos:
// desde el historial del Almacén y desde la lista de Producción. Atrás vuelve a donde se estaba.
@Serializable
data class DetalleProduccionRuta(val id: Long)

// Productos desactivados, para activarlos otra vez (solo administrador).
@Serializable
data object ProductosDesactivadosRuta

// Materias primas desactivadas, igual que los productos.
@Serializable
data object MateriasPrimasDesactivadasRuta

// Añadir un ingrediente a la receta (ingredienteId = NUEVO_INGREDIENTE) o cambiar uno que ya está.
// Lleva el nombre del producto para el título, como el formulario de movimientos.
@Serializable
data class FormularioIngredienteRuta(
    val productoId: Long,
    val productoNombre: String,
    val ingredienteId: Long = NUEVO_INGREDIENTE,
)

const val NUEVO_INGREDIENTE = -1L

// Producción también es un subgrafo: la lista del día y el formulario para registrar.
@Serializable
data object ProduccionGrafo

@Serializable
data object ProduccionRuta

// productoId: si se abre desde el detalle de un producto, llega ya elegido. -1 significa "ninguno"
// (se usa -1 en lugar de null porque es más sencillo para la navegación con tipos).
@Serializable
data class RegistrarProduccionRuta(val productoId: Long = SIN_PRODUCTO)

const val SIN_PRODUCTO = -1L

// Ventas también es un subgrafo: la lista del día, la nueva venta y el ticket.
@Serializable
data object VentasGrafo

@Serializable
data object VentasRuta

@Serializable
data object NuevaVentaRuta

// recienCobrada: si se acaba de cobrar, el ticket muestra "Venta registrada" y los botones para seguir.
@Serializable
data class TicketRuta(val ventaId: Long, val recienCobrada: Boolean = false)

// El mismo ticket, abierto desde «Venta #…» en el historial del Almacén. Va fuera de las pestañas, como
// el detalle de producción: si se abriera la TicketRuta de Ventas, la barra marcaría Ventas aunque
// Atrás volviera al Almacén.
@Serializable
data class TicketDesdeHistorialRuta(val ventaId: Long)

// Cuenta no es una pestaña: se abre con el icono de la barra superior desde cualquiera de ellas.
@Serializable
data object CuentaRuta

@Serializable
data object CambiarPasswordRuta

// Gestión de usuarios: solo se llega desde Cuenta, y la opción solo la ve el administrador.
@Serializable
data object UsuariosRuta

// El mismo formulario sirve para crear (id = NUEVO_USUARIO) y para editar (id del usuario).
// Se usa -1 en lugar de null por lo mismo que en RegistrarProduccionRuta.
@Serializable
data class FormularioUsuarioRuta(val id: Long = NUEVO_USUARIO)

const val NUEVO_USUARIO = -1L

// Pestañas de la barra inferior, en el orden en que aparecen.
enum class Pestana(val ruta: Any, val etiqueta: String, @DrawableRes val icono: Int) {
    INICIO(InicioRuta, "Inicio", R.drawable.ic_home),
    ALMACEN(AlmacenGrafo, "Almacén", R.drawable.ic_inventory_2),
    PRODUCCION(ProduccionGrafo, "Producción", R.drawable.ic_bakery_dining),
    VENTAS(VentasGrafo, "Ventas", R.drawable.ic_point_of_sale),
}
