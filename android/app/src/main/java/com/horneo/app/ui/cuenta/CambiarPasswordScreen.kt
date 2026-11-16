package com.horneo.app.ui.cuenta

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.horneo.app.R
import com.horneo.app.ui.componentes.CampoPassword

// Cambiar la contraseña propia. Lo puede hacer cualquier usuario, desde la pantalla Cuenta.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CambiarPasswordScreen(
    onCerrar: () -> Unit,
    onGuardado: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CambiarPasswordViewModel = viewModel(factory = CambiarPasswordViewModel.Factory),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current

    // Cuando el backend confirma el cambio: aviso corto y vuelta a Cuenta.
    // Un Toast sigue visible aunque la pantalla se cierre, por eso sirve para confirmar.
    LaunchedEffect(estado.guardado) {
        if (estado.guardado) {
            Toast.makeText(contexto, "Contraseña cambiada", Toast.LENGTH_SHORT).show()
            onGuardado()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Cambiar contraseña") },
            navigationIcon = {
                IconButton(onClick = onCerrar) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = "Cerrar sin guardar")
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                // Se puede desplazar e imePadding deja sitio al teclado, para que no tape el botón.
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CampoPassword(
                valor = estado.actual,
                onCambio = viewModel::cambiarActual,
                etiqueta = "Contraseña actual",
                error = estado.validacion.errorActual,
                imeAction = ImeAction.Next,
                modifier = Modifier.fillMaxWidth()
            )
            CampoPassword(
                valor = estado.nueva,
                onCambio = viewModel::cambiarNueva,
                etiqueta = "Contraseña nueva",
                error = estado.validacion.errorNueva,
                ayuda = "Al menos $PASSWORD_MINIMO caracteres",
                imeAction = ImeAction.Next,
                modifier = Modifier.fillMaxWidth()
            )
            CampoPassword(
                valor = estado.repetida,
                onCambio = viewModel::cambiarRepetida,
                etiqueta = "Repite la contraseña nueva",
                error = estado.validacion.errorRepetida,
                onListo = viewModel::guardar,
                modifier = Modifier.fillMaxWidth()
            )

            estado.errorEnvio?.let { error ->
                Text(error, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = viewModel::guardar,
                enabled = !estado.enviando,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (estado.enviando) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text("Cambiar contraseña")
                }
            }
        }
    }
}
