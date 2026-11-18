package com.horneo.app.ui.almacen

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.horneo.app.R
import com.horneo.app.data.remote.MateriaPrimaRespuesta

// Añadir un ingrediente a la receta o cambiar la cantidad de uno que ya está (solo administrador).
// La cantidad es por UNA unidad del producto, como se muestra en el detalle.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioIngredienteScreen(
    productoNombre: String,
    onCerrar: () -> Unit,
    // Guardar y quitar vuelven al detalle, que se recarga solo (receta y coste).
    onTerminado: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FormularioIngredienteViewModel = viewModel(factory = FormularioIngredienteViewModel.Factory),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val esNuevo = viewModel.esNuevo
    val contexto = LocalContext.current

    LaunchedEffect(estado.guardado, estado.quitado) {
        val aviso = when {
            estado.guardado && esNuevo -> "Ingrediente añadido"
            estado.guardado -> "Cantidad cambiada"
            estado.quitado -> "Ingrediente quitado"
            else -> null
        }
        if (aviso != null) {
            Toast.makeText(contexto, aviso, Toast.LENGTH_SHORT).show()
            onTerminado()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(if (esNuevo) "Añadir a $productoNombre" else "Receta de $productoNombre") },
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

            // Si todas las materias primas activas ya están en la receta, no hay nada que elegir.
            esNuevo && estado.disponibles.isEmpty() -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Todas las materias primas ya están en la receta. Para usar otra, créala antes en el almacén.",
                    textAlign = TextAlign.Center
                )
            }

            else -> CamposIngrediente(
                esNuevo = esNuevo,
                estado = estado,
                onElegir = viewModel::elegir,
                onCantidad = viewModel::cambiarCantidad,
                onGuardar = viewModel::guardar,
                onQuitar = viewModel::quitar,
            )
        }
    }
}

@Composable
private fun CamposIngrediente(
    esNuevo: Boolean,
    estado: FormularioIngredienteUiState,
    onElegir: (MateriaPrimaRespuesta) -> Unit,
    onCantidad: (String) -> Unit,
    onGuardar: () -> Unit,
    onQuitar: () -> Unit,
) {
    val unidad = estado.unidad
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (esNuevo) {
            SelectorMateriaPrima(estado.disponibles, estado.elegida, estado.errorMateria, onElegir)
        } else {
            // Al editar, la materia prima no se cambia: para usar otra, se quita esta y se añade la nueva.
            Text(estado.ingrediente?.materiaPrimaNombre.orEmpty(), style = MaterialTheme.typography.titleLarge)
        }

        OutlinedTextField(
            value = estado.cantidad,
            onValueChange = onCantidad,
            label = { Text("Cantidad por unidad") },
            // La unidad aparece en cuanto se elige la materia prima.
            suffix = unidad?.let { { Text(it.simbolo) } },
            singleLine = true,
            isError = estado.errorCantidad != null,
            supportingText = { Text(estado.errorCantidad ?: "Lo que lleva un solo producto. Al producir se multiplica.") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onGuardar() }),
            modifier = Modifier.fillMaxWidth()
        )

        estado.errorEnvio?.let { error ->
            Text(error, color = MaterialTheme.colorScheme.error)
        }

        Button(
            onClick = onGuardar,
            enabled = !estado.enviando && !estado.quitando,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) {
            if (estado.enviando) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text(if (esNuevo) "Añadir a la receta" else "Guardar cantidad")
            }
        }

        if (!esNuevo) {
            BotonQuitar(estado, onQuitar)
        }
    }
}

// Desplegable con las materias primas que se pueden añadir, como el de productos en Registrar producción.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorMateriaPrima(
    disponibles: List<MateriaPrimaRespuesta>,
    elegida: MateriaPrimaRespuesta?,
    error: String?,
    onElegir: (MateriaPrimaRespuesta) -> Unit,
) {
    var abierto by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }) {
        OutlinedTextField(
            value = elegida?.nombre.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text("Materia prima") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto) },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            disponibles.forEach { materiaPrima ->
                DropdownMenuItem(
                    // Con la unidad, para saber en qué se escribirá la cantidad.
                    text = { Text("${materiaPrima.nombre} (${materiaPrima.unidad.simbolo})") },
                    onClick = {
                        onElegir(materiaPrima)
                        abierto = false
                    }
                )
            }
        }
    }
}

@Composable
private fun BotonQuitar(estado: FormularioIngredienteUiState, onQuitar: () -> Unit) {
    var confirmando by rememberSaveable { mutableStateOf(false) }
    val nombre = estado.ingrediente?.materiaPrimaNombre.orEmpty()

    HorizontalDivider(Modifier.padding(vertical = 16.dp))

    OutlinedButton(
        onClick = { confirmando = true },
        enabled = !estado.quitando && !estado.enviando,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Quitar de la receta")
    }

    if (confirmando) {
        AlertDialog(
            onDismissRequest = { confirmando = false },
            title = { Text("¿Quitar $nombre de la receta?") },
            text = { Text("Las producciones ya registradas no cambian: guardan lo que se gastó.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmando = false
                    onQuitar()
                }) { Text("Quitar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmando = false }) { Text("Cancelar") }
            }
        )
    }
}
