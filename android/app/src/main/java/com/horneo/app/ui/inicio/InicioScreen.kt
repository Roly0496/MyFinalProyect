package com.horneo.app.ui.inicio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.horneo.app.R
import com.horneo.app.data.local.Sesion
import com.horneo.app.data.remote.MateriaPrimaRespuesta
import com.horneo.app.data.remote.ProductoRespuesta
import com.horneo.app.ui.almacen.texto
import com.horneo.app.ui.componentes.BotonCuenta
import com.horneo.app.ui.componentes.EtiquetaAviso
import com.horneo.app.ui.componentes.TarjetaCaja
import com.horneo.app.ui.formatearCantidad
import com.horneo.app.ui.formatearFechaLarga

// Inicio (boceto 02): lo que hay que saber al empezar el día. Primero los avisos (lo que falta),
// después lo producido hoy y la caja.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InicioScreen(
    sesion: Sesion,
    onCuenta: () -> Unit,
    // Atajos del boceto.
    onNuevaVenta: () -> Unit,
    onRegistrarProduccion: () -> Unit,
    // Cada sección lleva a donde se resuelve: el detalle de lo que falta, la producción o las ventas.
    onMateriaPrima: (MateriaPrimaRespuesta) -> Unit,
    onProducto: (ProductoRespuesta) -> Unit,
    onVerProduccion: () -> Unit,
    onVerVentas: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InicioViewModel = viewModel(factory = InicioViewModel.Factory)
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    // Se recarga cada vez que la pantalla vuelve a estar visible (por ejemplo, después de vender).
    LifecycleResumeEffect(Unit) {
        viewModel.cargar()
        onPauseOrDispose { }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Inicio") }, actions = { BotonCuenta(onCuenta) })

        when (val estadoActual = estado) {
            // weight(1f) en los tres casos: ocupan el alto libre y dejan los atajos abajo.
            InicioUiState.Cargando -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            is InicioUiState.Error -> Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(estadoActual.mensaje, textAlign = TextAlign.Center)
                Button(onClick = viewModel::cargar) { Text("Reintentar") }
            }

            is InicioUiState.Listo -> ContenidoInicio(
                nombre = sesion.nombre,
                estado = estadoActual,
                onMateriaPrima = onMateriaPrima,
                onProducto = onProducto,
                onVerProduccion = onVerProduccion,
                onVerVentas = onVerVentas,
                modifier = Modifier.weight(1f)
            )
        }

        // Los atajos van fijos abajo, fuera de la lista: con muchos avisos siguen a la vista,
        // sin tener que desplazarse. Se ven aunque los datos no hayan cargado, porque no dependen de ellos.
        Atajos(onNuevaVenta, onRegistrarProduccion)
    }
}

@Composable
private fun Atajos(onNuevaVenta: () -> Unit, onRegistrarProduccion: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Vender es lo más frecuente en el mostrador: botón relleno. Producir, tonal (menos peso).
        Button(onClick = onNuevaVenta, modifier = Modifier.weight(1f)) {
            Icon(painterResource(R.drawable.ic_point_of_sale), contentDescription = null)
            Text("Nueva venta", modifier = Modifier.padding(start = 8.dp))
        }
        FilledTonalButton(onClick = onRegistrarProduccion, modifier = Modifier.weight(1f)) {
            Icon(painterResource(R.drawable.ic_bakery_dining), contentDescription = null)
            Text("Producir", modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun ContenidoInicio(
    nombre: String,
    estado: InicioUiState.Listo,
    onMateriaPrima: (MateriaPrimaRespuesta) -> Unit,
    onProducto: (ProductoRespuesta) -> Unit,
    onVerProduccion: () -> Unit,
    onVerVentas: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Una sola LazyColumn, como en los detalles: toda la pantalla se desplaza junta.
    LazyColumn(modifier.fillMaxWidth()) {
        item {
            Column(Modifier.padding(16.dp)) {
                Text("Hola, $nombre", style = MaterialTheme.typography.headlineSmall)
                Text(
                    formatearFechaLarga(estado.hoy),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        seccionAvisos(estado.bajoMinimo, estado.agotados, onMateriaPrima, onProducto)
        seccionProduccion(estado.produccion, onVerProduccion)

        item {
            TarjetaCaja(
                estado.caja,
                Modifier
                    .padding(16.dp)
                    // clip: el efecto al tocar sigue las esquinas redondeadas de la tarjeta.
                    .clip(CardDefaults.shape)
                    .clickable(onClickLabel = "Ver ventas", onClick = onVerVentas)
            )
        }
    }
}

// Título de cada sección, igual en todas.
private fun LazyListScope.tituloSeccion(texto: String) {
    item {
        Text(
            texto,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)
        )
    }
}

// Lo que falta: materias primas bajo mínimo (hay que comprarlas) y productos agotados
// (hay que producirlos o comprarlos). Con texto además de color, como en el almacén.
private fun LazyListScope.seccionAvisos(
    bajoMinimo: List<MateriaPrimaRespuesta>,
    agotados: List<ProductoRespuesta>,
    onMateriaPrima: (MateriaPrimaRespuesta) -> Unit,
    onProducto: (ProductoRespuesta) -> Unit,
) {
    tituloSeccion("Avisos")
    if (bajoMinimo.isEmpty() && agotados.isEmpty()) {
        // En positivo: que no haya avisos también es información.
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text("Todo en orden: no falta nada en el almacén.", modifier = Modifier.padding(16.dp))
            }
        }
        return
    }
    items(bajoMinimo, key = { "materia-${it.id}" }) { materiaPrima ->
        // Al tocarla se abre su detalle, donde se registra la entrada.
        ListItem(
            modifier = Modifier.clickable(onClickLabel = "Ver detalle") { onMateriaPrima(materiaPrima) },
            headlineContent = { Text(materiaPrima.nombre) },
            supportingContent = { Text("Mínimo ${formatearCantidad(materiaPrima.stockMinimo, materiaPrima.unidad)}") },
            trailingContent = {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        formatearCantidad(materiaPrima.stockActual, materiaPrima.unidad),
                        style = MaterialTheme.typography.titleMedium
                    )
                    EtiquetaAviso("Bajo mínimo")
                }
            }
        )
    }
    // Las claves llevan prefijo porque una materia prima y un producto pueden tener el mismo id.
    items(agotados, key = { "producto-${it.id}" }) { producto ->
        ListItem(
            modifier = Modifier.clickable(onClickLabel = "Ver detalle") { onProducto(producto) },
            headlineContent = { Text(producto.nombre) },
            supportingContent = { Text(producto.tipo.texto) },
            trailingContent = { EtiquetaAviso("Agotado") }
        )
    }
}

// Lo producido hoy, una línea por producto (las hornadas sumadas).
private fun LazyListScope.seccionProduccion(produccion: List<ResumenProduccion>, onVerProduccion: () -> Unit) {
    tituloSeccion("Producción de hoy")
    if (produccion.isEmpty()) {
        item {
            Text(
                "Todavía no se ha producido nada hoy.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        return
    }
    items(produccion, key = { it.productoId }) { linea ->
        // Lleva a la pestaña Producción, donde está el detalle de cada hornada.
        ListItem(
            modifier = Modifier.clickable(onClickLabel = "Ver producción", onClick = onVerProduccion),
            headlineContent = { Text(linea.producto) },
            trailingContent = { Text("${linea.cantidad} ud", style = MaterialTheme.typography.titleMedium) }
        )
    }
}
