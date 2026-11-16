package com.horneo.app.ui.cuenta

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.horneo.app.R
import com.horneo.app.data.local.Sesion
import com.horneo.app.data.remote.Rol
import com.horneo.app.ui.usuarios.texto

// Pantalla Cuenta: quién ha iniciado sesión y las opciones de la cuenta.
// Se abre con el icono de cuenta de la barra superior.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CuentaScreen(
    sesion: Sesion,
    onVolver: () -> Unit,
    onCambiarPassword: () -> Unit,
    onUsuarios: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CuentaViewModel = viewModel(factory = CuentaViewModel.Factory),
) {
    // Si el diálogo de confirmación está abierto. rememberSaveable: sigue abierto al girar la pantalla.
    var confirmandoCierre by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Cuenta") },
            navigationIcon = {
                IconButton(onClick = onVolver) {
                    Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Volver")
                }
            }
        )

        // Quién soy: el nombre en grande y el rol debajo.
        Column(Modifier.padding(horizontal = 16.dp, vertical = 24.dp)) {
            Text(sesion.nombre, style = MaterialTheme.typography.headlineSmall)
            Text(
                sesion.rol.texto,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HorizontalDivider()

        ListItem(
            headlineContent = { Text("Cambiar contraseña") },
            leadingContent = { Icon(painterResource(R.drawable.ic_password), contentDescription = null) },
            // La flecha indica que se abre otra pantalla.
            trailingContent = { Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null) },
            modifier = Modifier.clickable(onClick = onCambiarPassword)
        )

        // Solo el administrador: al empleado la opción se le oculta (la API le respondería 403).
        if (sesion.rol == Rol.ADMIN) {
            ListItem(
                headlineContent = { Text("Usuarios") },
                leadingContent = { Icon(painterResource(R.drawable.ic_group), contentDescription = null) },
                trailingContent = { Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null) },
                modifier = Modifier.clickable(onClick = onUsuarios)
            )
        }

        // Cerrar sesión va en rojo (color "error" del tema) porque saca al usuario de la app.
        ListItem(
            headlineContent = { Text("Cerrar sesión", color = MaterialTheme.colorScheme.error) },
            leadingContent = {
                Icon(
                    painterResource(R.drawable.ic_logout),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            modifier = Modifier.clickable { confirmandoCierre = true }
        )
    }

    // Se pide confirmación: en el mostrador es fácil tocar sin querer, y volver a entrar
    // obliga a escribir otra vez el usuario y la contraseña.
    if (confirmandoCierre) {
        AlertDialog(
            onDismissRequest = { confirmandoCierre = false },
            title = { Text("¿Cerrar sesión?") },
            text = { Text("Tendrás que volver a escribir tu usuario y contraseña para entrar.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmandoCierre = false
                    viewModel.cerrarSesion()
                }) { Text("Cerrar sesión") }
            },
            dismissButton = {
                TextButton(onClick = { confirmandoCierre = false }) { Text("Cancelar") }
            }
        )
    }
}
