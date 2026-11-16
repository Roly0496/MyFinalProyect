package com.horneo.app.ui.usuarios

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.horneo.app.R
import com.horneo.app.data.remote.UsuarioRespuesta
import com.horneo.app.ui.componentes.ContenidoLista
import com.horneo.app.ui.componentes.EtiquetaAviso

// Gestión de usuarios (solo administrador): todos los usuarios, activos y desactivados.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsuariosScreen(
    // Id del usuario con la sesión iniciada, para marcar su fila con «(tú)».
    miId: Long,
    onVolver: () -> Unit,
    onNuevoUsuario: () -> Unit,
    onUsuario: (UsuarioRespuesta) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: UsuariosViewModel = viewModel(factory = UsuariosViewModel.Factory),
) {
    val usuarios by viewModel.usuarios.collectAsStateWithLifecycle()

    // Se recarga cada vez que la pantalla vuelve a estar visible.
    LifecycleResumeEffect(Unit) {
        viewModel.cargar()
        onPauseOrDispose { }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Usuarios") },
            navigationIcon = {
                IconButton(onClick = onVolver) {
                    Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Volver")
                }
            }
        )

        Box(Modifier.fillMaxSize()) {
            ContenidoLista(
                estado = usuarios,
                // No debería verse nunca (como mínimo está el administrador), pero ContenidoLista lo pide.
                textoVacio = "No hay usuarios",
                onReintentar = viewModel::cargar,
                clave = { it.id },
                // Hueco al final para que el botón flotante no tape la última fila.
                margenInferior = PaddingValues(bottom = 88.dp),
            ) { usuario -> FilaUsuario(usuario, esYo = usuario.id == miId, onClick = { onUsuario(usuario) }) }

            ExtendedFloatingActionButton(
                onClick = onNuevoUsuario,
                icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                text = { Text("Nuevo usuario") },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            )
        }
    }
}

@Composable
private fun FilaUsuario(usuario: UsuarioRespuesta, esYo: Boolean, onClick: () -> Unit) {
    ListItem(
        // Los desactivados se ven atenuados, como los productos agotados en Nueva venta, y además
        // llevan la etiqueta con texto, para que se entienda sin depender del color.
        // onClickLabel: TalkBack dice «doble toque para editar» en lugar de solo «doble toque para activar».
        modifier = Modifier
            .clickable(onClickLabel = "Editar", onClick = onClick)
            .then(if (usuario.activo) Modifier else Modifier.alpha(0.5f)),
        headlineContent = { Text(if (esYo) "${usuario.nombre} (tú)" else usuario.nombre) },
        // Debajo: el nombre de usuario con el que entra y su rol.
        supportingContent = { Text("${usuario.username} · ${usuario.rol.texto}") },
        trailingContent = if (usuario.activo) null else {
            { EtiquetaAviso("Desactivado") }
        }
    )
}
