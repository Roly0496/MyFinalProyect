package com.horneo.app.ui.componentes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.horneo.app.data.remote.CajaRespuesta
import com.horneo.app.ui.formatearPrecio

// Caja del día, como en el boceto de Inicio: el total en grande y el número de ventas.
// La usan Ventas e Inicio.
@Composable
fun TarjetaCaja(caja: CajaRespuesta, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "Caja del día",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(formatearPrecio(caja.total), style = MaterialTheme.typography.headlineMedium)
            Text(
                if (caja.numeroVentas == 1) "1 venta" else "${caja.numeroVentas} ventas",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
