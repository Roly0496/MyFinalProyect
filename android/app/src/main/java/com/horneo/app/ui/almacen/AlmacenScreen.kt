package com.horneo.app.ui.almacen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.horneo.app.R
import com.horneo.app.data.remote.MateriaPrimaRespuesta
import com.horneo.app.data.remote.ProductoRespuesta
import com.horneo.app.ui.componentes.BotonCuenta
import com.horneo.app.ui.componentes.ContenidoLista
import com.horneo.app.ui.componentes.EtiquetaAviso
import com.horneo.app.ui.formatearCantidad
import com.horneo.app.ui.formatearPrecio

private val pestanas = listOf("Materias primas", "Productos")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlmacenScreen(
    // La pantalla no sabe adónde se navega: solo avisa de qué fila se ha tocado.
    // Quien la usa (PantallaPrincipal) decide qué hacer, así la pantalla no depende de la navegación.
    onMateriaPrimaClick: (MateriaPrimaRespuesta) -> Unit,
    onProductoClick: (ProductoRespuesta) -> Unit,
    onCuenta: () -> Unit,
    // Solo el administrador ve el botón para añadir (materia prima o producto, según la pestaña).
    esAdmin: Boolean,
    onNuevaMateriaPrima: () -> Unit,
    onNuevoProducto: () -> Unit,
    onProductosDesactivados: () -> Unit,
    onMateriasPrimasDesactivadas: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AlmacenViewModel = viewModel(factory = AlmacenViewModel.Factory)
) {
    val materiasPrimas by viewModel.materiasPrimas.collectAsStateWithLifecycle()
    val productos by viewModel.productos.collectAsStateWithLifecycle()

    // Se ejecuta cada vez que la pantalla pasa a estar visible y activa (RESUMED): al abrirla
    // y también al volver del detalle, así el stock está al día después de un movimiento.
    LifecycleResumeEffect(Unit) {
        viewModel.cargar()
        onPauseOrDispose { }
    }
    // Pestaña elegida: estado solo visual, se conserva al girar la pantalla.
    var pestanaElegida by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Almacén") }, actions = { BotonCuenta(onCuenta) })

        PrimaryTabRow(selectedTabIndex = pestanaElegida) {
            pestanas.forEachIndexed { indice, titulo ->
                Tab(
                    selected = pestanaElegida == indice,
                    onClick = { pestanaElegida = indice },
                    text = { Text(titulo) }
                )
            }
        }

        // Con el botón flotante, la lista deja sitio al final para que no tape la última fila.
        val margenInferior = if (esAdmin) PaddingValues(bottom = 88.dp) else PaddingValues()

        Box(Modifier.fillMaxSize()) {
            when (pestanaElegida) {
                0 -> ContenidoLista(
                    estado = materiasPrimas,
                    textoVacio = "Todavía no hay materias primas",
                    onReintentar = viewModel::cargarMateriasPrimas,
                    clave = { it.id },
                    margenInferior = margenInferior,
                    pie = enlaceDesactivados(esAdmin, "Ver materias primas desactivadas", onMateriasPrimasDesactivadas),
                ) { materiaPrima -> FilaMateriaPrima(materiaPrima, onClick = { onMateriaPrimaClick(materiaPrima) }) }

                else -> ContenidoLista(
                    estado = productos,
                    textoVacio = "Todavía no hay productos",
                    onReintentar = viewModel::cargarProductos,
                    clave = { it.id },
                    margenInferior = margenInferior,
                    pie = enlaceDesactivados(esAdmin, "Ver productos desactivados", onProductosDesactivados),
                ) { producto -> FilaProducto(producto, onClick = { onProductoClick(producto) }) }
            }

            // Un solo botón que crea lo que se está viendo: materia prima o producto.
            if (esAdmin) {
                val esMateriaPrima = pestanaElegida == 0
                ExtendedFloatingActionButton(
                    onClick = if (esMateriaPrima) onNuevaMateriaPrima else onNuevoProducto,
                    icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                    text = { Text(if (esMateriaPrima) "Nueva materia prima" else "Nuevo producto") },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                )
            }
        }
    }
}

// Enlace al final de cada lista, donde lo buscaría quien no encuentra algo. Solo para el administrador:
// para el empleado no hay pie (null).
private fun enlaceDesactivados(esAdmin: Boolean, texto: String, onClick: () -> Unit): (@Composable () -> Unit)? =
    if (esAdmin) {
        {
            TextButton(onClick = onClick, modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                Text(texto)
            }
        }
    } else {
        null
    }

@Composable
private fun FilaMateriaPrima(materiaPrima: MateriaPrimaRespuesta, onClick: () -> Unit) {
    ListItem(
        // Toda la fila se puede tocar. onClickLabel es lo que TalkBack anuncia: «Doble toque para ver detalle».
        modifier = Modifier.clickable(onClickLabel = "Ver detalle", onClick = onClick),
        headlineContent = { Text(materiaPrima.nombre) },
        supportingContent = { Text("Mínimo ${formatearCantidad(materiaPrima.stockMinimo, materiaPrima.unidad)}") },
        trailingContent = {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    formatearCantidad(materiaPrima.stockActual, materiaPrima.unidad),
                    style = MaterialTheme.typography.titleMedium
                )
                if (materiaPrima.bajoMinimo) {
                    EtiquetaAviso("Bajo mínimo")
                }
            }
        }
    )
}

// Según el boceto: tipo y precio de venta debajo del nombre, y el stock a la derecha.
// El precio de compra no se muestra aquí; el coste irá en el detalle del producto, solo para el admin.
@Composable
private fun FilaProducto(producto: ProductoRespuesta, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClickLabel = "Ver detalle", onClick = onClick),
        headlineContent = { Text(producto.nombre) },
        supportingContent = { Text("${producto.tipo.texto} · ${formatearPrecio(producto.precioVenta)}") },
        trailingContent = {
            Column(horizontalAlignment = Alignment.End) {
                Text("${producto.stockActual} ud", style = MaterialTheme.typography.titleMedium)
                if (producto.stockActual == 0) {
                    EtiquetaAviso("Agotado")
                }
            }
        }
    )
}
