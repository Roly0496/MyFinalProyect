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
import com.horneo.app.data.remote.ProductoRespuesta
import com.horneo.app.data.remote.TipoProducto

// Alta y edición de un producto (solo administrador). Al editar, el tipo se ve pero no se puede cambiar.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioProductoScreen(
    onCerrar: () -> Unit,
    onGuardado: (ProductoRespuesta) -> Unit,
    onDesactivado: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FormularioProductoViewModel = viewModel(factory = FormularioProductoViewModel.Factory),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val esNuevo = viewModel.esNuevo
    val contexto = LocalContext.current

    LaunchedEffect(estado.guardado) {
        estado.guardado?.let { producto ->
            val aviso = if (esNuevo) "Producto creado" else "Cambios guardados"
            Toast.makeText(contexto, aviso, Toast.LENGTH_SHORT).show()
            onGuardado(producto)
        }
    }

    LaunchedEffect(estado.desactivado) {
        if (estado.desactivado) {
            Toast.makeText(contexto, "Producto desactivado", Toast.LENGTH_SHORT).show()
            onDesactivado()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(if (esNuevo) "Nuevo producto" else "Editar producto") },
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

            else -> CamposProducto(
                esNuevo = esNuevo,
                estado = estado,
                onNombre = viewModel::cambiarNombre,
                onTipo = viewModel::cambiarTipo,
                onPrecioVenta = viewModel::cambiarPrecioVenta,
                onPrecioCompra = viewModel::cambiarPrecioCompra,
                onGuardar = viewModel::guardar,
                onDesactivar = viewModel::desactivar,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CamposProducto(
    esNuevo: Boolean,
    estado: FormularioProductoUiState,
    onNombre: (String) -> Unit,
    onTipo: (TipoProducto) -> Unit,
    onPrecioVenta: (String) -> Unit,
    onPrecioCompra: (String) -> Unit,
    onGuardar: () -> Unit,
    onDesactivar: () -> Unit,
) {
    val esReventa = estado.tipo == TipoProducto.REVENTA
    Column(
        modifier = Modifier
            .fillMaxSize()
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
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Text("Tipo", style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            TipoProducto.entries.forEachIndexed { indice, opcion ->
                SegmentedButton(
                    selected = estado.tipo == opcion,
                    onClick = { onTipo(opcion) },
                    // Al editar no se puede cambiar: un elaborado tiene receta y uno de reventa, precio de compra.
                    enabled = esNuevo,
                    shape = SegmentedButtonDefaults.itemShape(index = indice, count = TipoProducto.entries.size),
                    label = { Text(opcion.texto) }
                )
            }
        }
        Text(
            if (esNuevo) estado.tipo.ayuda else "${estado.tipo.ayuda} No se puede cambiar.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = estado.precioVenta,
            onValueChange = onPrecioVenta,
            label = { Text("Precio de venta") },
            suffix = { Text("€") },
            singleLine = true,
            isError = estado.validacion.errorPrecioVenta != null,
            supportingText = { Text(estado.validacion.errorPrecioVenta ?: "Lo que paga el cliente por unidad.") },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                // En un elaborado es el último campo.
                imeAction = if (esReventa) ImeAction.Next else ImeAction.Done
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        )

        // El precio de compra solo existe en los de reventa. El coste de un elaborado sale de su receta.
        if (esReventa) {
            val aviso = avisoPerdida(leerCantidad(estado.precioVenta), leerCantidad(estado.precioCompra))
            OutlinedTextField(
                value = estado.precioCompra,
                onValueChange = onPrecioCompra,
                label = { Text("Precio de compra") },
                suffix = { Text("€") },
                singleLine = true,
                isError = estado.validacion.errorPrecioCompra != null,
                supportingText = {
                    Text(estado.validacion.errorPrecioCompra ?: aviso ?: "Lo que cuesta comprarlo, por unidad.")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (esNuevo) {
            Text(
                if (esReventa) "El stock empieza en 0. Después, regístralo con una entrada."
                else "El stock empieza en 0. Después de crearlo, añade su receta para poder producirlo.",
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
                Text(if (esNuevo) "Crear producto" else "Guardar cambios")
            }
        }

        if (!esNuevo) {
            BotonDesactivarProducto(estado, onDesactivar)
        }
    }
}

@Composable
private fun BotonDesactivarProducto(estado: FormularioProductoUiState, onDesactivar: () -> Unit) {
    var confirmando by rememberSaveable { mutableStateOf(false) }

    HorizontalDivider(Modifier.padding(vertical = 16.dp))

    OutlinedButton(
        onClick = { confirmando = true },
        enabled = !estado.desactivando,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Desactivar producto")
    }
    estado.errorDesactivar?.let { error ->
        Text(error, color = MaterialTheme.colorScheme.error)
    }

    if (confirmando) {
        AlertDialog(
            onDismissRequest = { confirmando = false },
            title = { Text("¿Desactivar ${estado.nombre}?") },
            text = {
                Text(
                    "Dejará de aparecer en el almacén, en Producción y en Nueva venta. " +
                        "Sus ventas y movimientos se conservan."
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
