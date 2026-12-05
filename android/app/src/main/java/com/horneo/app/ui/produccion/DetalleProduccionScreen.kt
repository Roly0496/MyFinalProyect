package com.horneo.app.ui.produccion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.horneo.app.R
import com.horneo.app.data.remote.ConsumoRespuesta
import com.horneo.app.data.remote.ProduccionRespuesta
import com.horneo.app.ui.formatearCantidad
import com.horneo.app.ui.formatearFechaHora

// Detalle de una producción: qué se fabricó, cuántas unidades, quién, cuándo y qué materias primas
// gastó. Se abre desde «Producción #45» en un historial y desde la lista de la pestaña Producción.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleProduccionScreen(
    onVolver: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DetalleProduccionViewModel = viewModel(factory = DetalleProduccionViewModel.Factory),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            // El número ya se conoce antes de cargar: viene en la ruta.
            title = { Text("Producción #${viewModel.id}") },
            navigationIcon = {
                IconButton(onClick = onVolver) {
                    Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Volver")
                }
            }
        )

        when (val actual = estado) {
            DetalleProduccionUiState.Cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            is DetalleProduccionUiState.Error -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(actual.mensaje, textAlign = TextAlign.Center)
                Button(onClick = viewModel::cargar) { Text("Reintentar") }
            }

            is DetalleProduccionUiState.Listo -> LazyColumn(Modifier.fillMaxSize()) {
                item { TarjetaProduccion(actual.produccion) }
                item {
                    Text(
                        "Materias primas gastadas",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                // key: el id de la materia prima, que no se repite dentro de una producción.
                items(actual.consumos, key = { it.materiaPrimaId }) { consumo ->
                    FilaConsumo(consumo)
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun TarjetaProduccion(produccion: ProduccionRespuesta) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(produccion.producto, style = MaterialTheme.typography.titleLarge)
            Text("${produccion.cantidad} ud", style = MaterialTheme.typography.headlineMedium)
            Text(
                "${formatearFechaHora(produccion.fecha)} · ${produccion.usuario}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FilaConsumo(consumo: ConsumoRespuesta) {
    ListItem(
        headlineContent = { Text(consumo.materiaPrima) },
        trailingContent = {
            Text(formatearCantidad(consumo.cantidad, consumo.unidad), style = MaterialTheme.typography.titleMedium)
        }
    )
}
