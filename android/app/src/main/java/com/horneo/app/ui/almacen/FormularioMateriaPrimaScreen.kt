package com.horneo.app.ui.almacen

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.horneo.app.R
import com.horneo.app.data.remote.MateriaPrimaRespuesta
import com.horneo.app.data.remote.Unidad
import com.horneo.app.ui.componentes.SelectorUnidadGrande
import com.horneo.app.ui.simboloGrande

// Alta y edición de una materia prima (solo administrador). Como en Usuarios, la misma pantalla
// sirve para las dos cosas; al editar, la unidad se ve pero no se puede cambiar.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioMateriaPrimaScreen(
    onCerrar: () -> Unit,
    // Recibe la materia prima guardada, para volver a su detalle con el nombre actualizado.
    onGuardada: (MateriaPrimaRespuesta) -> Unit,
    onDesactivada: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FormularioMateriaPrimaViewModel = viewModel(factory = FormularioMateriaPrimaViewModel.Factory),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val esNueva = viewModel.esNueva
    val contexto = LocalContext.current

    LaunchedEffect(estado.guardada) {
        estado.guardada?.let { materiaPrima ->
            val aviso = if (esNueva) "Materia prima creada" else "Cambios guardados"
            Toast.makeText(contexto, aviso, Toast.LENGTH_SHORT).show()
            onGuardada(materiaPrima)
        }
    }

    LaunchedEffect(estado.desactivada) {
        if (estado.desactivada) {
            Toast.makeText(contexto, "Materia prima desactivada", Toast.LENGTH_SHORT).show()
            onDesactivada()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(if (esNueva) "Nueva materia prima" else "Editar materia prima") },
            navigationIcon = {
                IconButton(onClick = onCerrar) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = "Cerrar sin guardar")
                }
            }
        )

        when {
            estado.errorCarga != null -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(estado.errorCarga.orEmpty(), textAlign = TextAlign.Center)
                Button(onClick = viewModel::cargar) { Text("Reintentar") }
            }

            estado.cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            else -> CamposMateriaPrima(
                esNueva = esNueva,
                estado = estado,
                onNombre = viewModel::cambiarNombre,
                onUnidad = viewModel::cambiarUnidad,
                onStockMinimo = viewModel::cambiarStockMinimo,
                onMinimoEnGrande = viewModel::cambiarMinimoEnGrande,
                onPrecio = viewModel::cambiarPrecio,
                onGuardar = viewModel::guardar,
                onDesactivar = viewModel::desactivar,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CamposMateriaPrima(
    esNueva: Boolean,
    estado: FormularioMateriaPrimaUiState,
    onNombre: (String) -> Unit,
    onUnidad: (Unidad) -> Unit,
    onStockMinimo: (String) -> Unit,
    onMinimoEnGrande: (Boolean) -> Unit,
    onPrecio: (String) -> Unit,
    onGuardar: () -> Unit,
    onDesactivar: () -> Unit,
) {
    val unidad = estado.unidad
    Column(
        modifier = Modifier
            .fillMaxSize()
            // Se puede desplazar e imePadding deja sitio al teclado, para que no tape el botón.
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = estado.nombre,
            onValueChange = onNombre,
            label = { Text("Nombre") },
            singleLine = true,
            isError = estado.validacion.errorNombre != null,
            supportingText = estado.validacion.errorNombre?.let { error -> { Text(error) } },
            // Sentences: mayúscula solo en la primera letra (Harina de fuerza).
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Text("Unidad", style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            Unidad.entries.forEachIndexed { indice, opcion ->
                SegmentedButton(
                    selected = unidad == opcion,
                    onClick = { onUnidad(opcion) },
                    // Al editar no se puede cambiar: el historial y las recetas están en esa unidad.
                    enabled = esNueva,
                    shape = SegmentedButtonDefaults.itemShape(index = indice, count = Unidad.entries.size),
                    label = { Text(opcion.texto) }
                )
            }
        }
        Text(
            if (esNueva) "Elígela bien: después no se podrá cambiar." else "No se puede cambiar.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Como en el formulario de movimientos: el número y, al lado, si va en g o en kg.
        val minimoEnGrande = estado.minimoEnGrande && unidad.simboloGrande != null
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 8.dp)
        ) {
            OutlinedTextField(
                value = estado.stockMinimo,
                onValueChange = onStockMinimo,
                label = { Text("Stock mínimo") },
                suffix = { Text(if (minimoEnGrande) unidad.simboloGrande.orEmpty() else unidad.simbolo) },
                singleLine = true,
                isError = estado.validacion.errorStockMinimo != null,
                supportingText = {
                    Text(estado.validacion.errorStockMinimo ?: "Por debajo de esta cantidad saldrá «Bajo mínimo».")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.weight(1f)
            )
            SelectorUnidadGrande(unidad, estado.minimoEnGrande, onMinimoEnGrande, Modifier.padding(top = 8.dp))
        }

        OutlinedTextField(
            value = estado.precio,
            onValueChange = onPrecio,
            label = { Text("Precio de compra") },
            // Por kilo, por litro o por unidad: cambia al elegir otra unidad.
            suffix = { Text(unidad.etiquetaPrecio) },
            singleLine = true,
            isError = estado.validacion.errorPrecio != null,
            supportingText = { Text(estado.validacion.errorPrecio ?: "Se usa para calcular el coste de las recetas.") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth()
        )

        // El stock no se escribe aquí: empieza en 0 y sube con las entradas, para que quede registrado.
        if (esNueva) {
            Text(
                "El stock empieza en 0. Después, regístralo con una entrada.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        estado.errorEnvio?.let { error ->
            Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
        }

        Button(
            onClick = onGuardar,
            enabled = !estado.enviando,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) {
            if (estado.enviando) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text(if (esNueva) "Crear materia prima" else "Guardar cambios")
            }
        }

        if (!esNueva) {
            BotonDesactivar(estado, onDesactivar)
        }
    }
}

@Composable
private fun BotonDesactivar(estado: FormularioMateriaPrimaUiState, onDesactivar: () -> Unit) {
    var confirmando by rememberSaveable { mutableStateOf(false) }

    HorizontalDivider(Modifier.padding(vertical = 16.dp))

    // En rojo: desde la app no se puede volver a activar.
    OutlinedButton(
        onClick = { confirmando = true },
        enabled = !estado.desactivando,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Desactivar materia prima")
    }
    // Aquí sale, por ejemplo, el aviso de que una receta la está usando.
    estado.errorDesactivar?.let { error ->
        Text(error, color = MaterialTheme.colorScheme.error)
    }

    if (confirmando) {
        AlertDialog(
            onDismissRequest = { confirmando = false },
            title = { Text("¿Desactivar ${estado.nombre}?") },
            text = {
                Text(
                    "Dejará de aparecer en el almacén y no se podrá añadir a recetas. " +
                        "Su historial de movimientos se conserva."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmando = false
                    onDesactivar()
                }) { Text("Desactivar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmando = false }) { Text("Cancelar") }
            }
        )
    }
}
