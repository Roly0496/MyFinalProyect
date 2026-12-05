package com.horneo.app.ui.componentes

import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.horneo.app.data.remote.Unidad
import com.horneo.app.ui.simboloGrande

// Elige en qué se escribe una cantidad: «g | kg» o «ml | l». Va al lado del campo del número.
// Solo cambia cómo se escribe: la app lo pasa a gramos o mililitros antes de enviarlo.
// Para las unidades no se muestra nada (no tienen unidad grande).
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectorUnidadGrande(
    unidad: Unidad,
    enGrande: Boolean,
    onCambiar: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val grande = unidad.simboloGrande ?: return
    SingleChoiceSegmentedButtonRow(modifier.width(128.dp)) {
        SegmentedButton(
            selected = !enGrande,
            onClick = { onCambiar(false) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            // Sin el icono de marca: en un botón tan estrecho no cabe junto al texto.
            icon = {},
            label = { Text(unidad.simbolo) }
        )
        SegmentedButton(
            selected = enGrande,
            onClick = { onCambiar(true) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            icon = {},
            label = { Text(grande) }
        )
    }
}
