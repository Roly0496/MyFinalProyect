package com.horneo.app.ui.inicio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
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
            InicioUiState.Cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            is InicioUiState.Error -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(estadoActual.mensaje, textAlign = TextAlign.Center)
                Button(onClick = viewModel::cargar) { Text("Reintentar") }
            }

            is InicioUiState.Listo -> ContenidoInicio(sesion.nombre, estadoActual)
        }
    }
}

@Composable
private fun ContenidoInicio(nombre: String, estado: InicioUiState.Listo) {
    // Una sola LazyColumn, como en los detalles: toda la pantalla se desplaza junta.
    LazyColumn(Modifier.fillMaxSize()) {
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

        seccionAvisos(estado.bajoMinimo, estado.agotados)
        seccionProduccion(estado.produccion)

        item {
            TarjetaCaja(estado.caja, Modifier.padding(16.dp))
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
private fun LazyListScope.seccionAvisos(bajoMinimo: List<MateriaPrimaRespuesta>, agotados: List<ProductoRespuesta>) {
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
        ListItem(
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
            headlineContent = { Text(producto.nombre) },
            supportingContent = { Text(producto.tipo.texto) },
            trailingContent = { EtiquetaAviso("Agotado") }
        )
    }
}

// Lo producido hoy, una línea por producto (las hornadas sumadas).
private fun LazyListScope.seccionProduccion(produccion: List<ResumenProduccion>) {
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
        ListItem(
            headlineContent = { Text(linea.producto) },
            trailingContent = { Text("${linea.cantidad} ud", style = MaterialTheme.typography.titleMedium) }
        )
    }
}
