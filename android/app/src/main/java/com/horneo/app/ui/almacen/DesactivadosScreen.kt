package com.horneo.app.ui.almacen

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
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
import com.horneo.app.data.remote.MateriaPrimaRespuesta
import com.horneo.app.data.remote.ProductoRespuesta
import com.horneo.app.ui.componentes.ContenidoLista
import com.horneo.app.ui.formatearCantidad
import com.horneo.app.ui.formatearPrecio

// Las dos pantallas de desactivados (solo administrador). Se llega desde el final de cada lista del
// Almacén. Las dos usan la misma pantalla genérica; solo cambian los textos y la línea de debajo.

@Composable
fun ProductosDesactivadosScreen(
    onVolver: () -> Unit,
    viewModel: DesactivadosViewModel<ProductoRespuesta> = viewModel(factory = DesactivadosViewModel.FactoryProductos),
) {
    DesactivadosScreen(
        titulo = "Productos desactivados",
        textoVacio = "No hay productos desactivados",
        viewModel = viewModel,
        clave = { it.id },
        nombre = { it.nombre },
        detalle = { "${it.tipo.texto} · ${formatearPrecio(it.precioVenta)}" },
        onVolver = onVolver,
    )
}

@Composable
fun MateriasPrimasDesactivadasScreen(
    onVolver: () -> Unit,
    viewModel: DesactivadosViewModel<MateriaPrimaRespuesta> =
        viewModel(factory = DesactivadosViewModel.FactoryMateriasPrimas),
) {
    DesactivadosScreen(
        titulo = "Materias primas desactivadas",
        textoVacio = "No hay materias primas desactivadas",
        viewModel = viewModel,
        clave = { it.id },
        nombre = { it.nombre },
        // El stock que tenía: al activarla vuelve con él.
        detalle = { "Stock ${formatearCantidad(it.stockActual, it.unidad)}" },
        onVolver = onVolver,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T : Any> DesactivadosScreen(
    titulo: String,
    textoVacio: String,
    viewModel: DesactivadosViewModel<T>,
    clave: (T) -> Any,
    nombre: (T) -> String,
    detalle: (T) -> String,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val elementos by viewModel.elementos.collectAsStateWithLifecycle()
    val activando by viewModel.activando.collectAsStateWithLifecycle()
    val aviso by viewModel.aviso.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val contexto = LocalContext.current

    LaunchedEffect(aviso) {
        aviso?.let {
            Toast.makeText(contexto, it, Toast.LENGTH_SHORT).show()
            viewModel.avisoMostrado()
        }
    }

    // Los errores, enteros y hasta que se pulse el botón (ver DesactivadosViewModel.error).
    error?.let { mensaje ->
        AlertDialog(
            onDismissRequest = viewModel::errorVisto,
            title = { Text("No se ha podido activar") },
            text = { Text(mensaje) },
            confirmButton = { TextButton(onClick = viewModel::errorVisto) { Text("Entendido") } }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(titulo) },
            navigationIcon = {
                IconButton(onClick = onVolver) {
                    Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Volver")
                }
            }
        )

        ContenidoLista(
            estado = elementos,
            textoVacio = textoVacio,
            onReintentar = viewModel::cargar,
            clave = clave,
        ) { elemento ->
            ListItem(
                headlineContent = { Text(nombre(elemento)) },
                supportingContent = { Text(detalle(elemento)) },
                trailingContent = {
                    if (activando == elemento) {
                        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                    } else {
                        // Mientras se activa uno, los demás esperan (el ViewModel tampoco enviaría otro).
                        TextButton(onClick = { viewModel.activar(elemento) }, enabled = activando == null) {
                            Text("Activar")
                        }
                    }
                }
            )
        }
    }
}
