package com.horneo.app.ui.almacen

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.horneo.app.R
import com.horneo.app.data.remote.ProductoRespuesta
import com.horneo.app.ui.componentes.ContenidoLista
import com.horneo.app.ui.formatearPrecio

// Productos desactivados (solo administrador). Se llega desde el final de la lista de productos.
// Activar uno lo devuelve a las listas, con el stock, los precios y la receta que tenía.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductosDesactivadosScreen(
    onVolver: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProductosDesactivadosViewModel = viewModel(factory = ProductosDesactivadosViewModel.Factory),
) {
    val productos by viewModel.productos.collectAsStateWithLifecycle()
    val activando by viewModel.activando.collectAsStateWithLifecycle()
    val aviso by viewModel.aviso.collectAsStateWithLifecycle()
    val contexto = LocalContext.current

    LaunchedEffect(aviso) {
        aviso?.let {
            Toast.makeText(contexto, it, Toast.LENGTH_SHORT).show()
            viewModel.avisoMostrado()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Productos desactivados") },
            navigationIcon = {
                IconButton(onClick = onVolver) {
                    Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Volver")
                }
            }
        )

        ContenidoLista(
            estado = productos,
            textoVacio = "No hay productos desactivados",
            onReintentar = viewModel::cargar,
            clave = { it.id },
        ) { producto ->
            FilaDesactivado(
                producto = producto,
                activando = activando == producto.id,
                // Mientras se activa uno, los demás botones esperan (el ViewModel tampoco enviaría otro).
                habilitado = activando == null,
                onActivar = { viewModel.activar(producto) },
            )
        }
    }
}

@Composable
private fun FilaDesactivado(
    producto: ProductoRespuesta,
    activando: Boolean,
    habilitado: Boolean,
    onActivar: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(producto.nombre) },
        supportingContent = { Text("${producto.tipo.texto} · ${formatearPrecio(producto.precioVenta)}") },
        trailingContent = {
            if (activando) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                TextButton(onClick = onActivar, enabled = habilitado) { Text("Activar") }
            }
        }
    )
}
