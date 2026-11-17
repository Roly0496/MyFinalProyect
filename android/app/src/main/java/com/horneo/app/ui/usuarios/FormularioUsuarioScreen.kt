package com.horneo.app.ui.usuarios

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
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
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
import com.horneo.app.data.remote.Rol
import com.horneo.app.ui.componentes.CampoPassword
import com.horneo.app.ui.cuenta.PASSWORD_MINIMO

// Alta y edición de un usuario (solo administrador). La misma pantalla sirve para las dos cosas:
// al crear se piden el nombre de usuario y la contraseña; al editar, solo el nombre y el rol.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioUsuarioScreen(
    onCerrar: () -> Unit,
    onGuardado: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FormularioUsuarioViewModel = viewModel(factory = FormularioUsuarioViewModel.Factory),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val esNuevo = viewModel.esNuevo
    val contexto = LocalContext.current

    LaunchedEffect(estado.guardado) {
        if (estado.guardado) {
            val aviso = if (esNuevo) "Usuario creado" else "Cambios guardados"
            Toast.makeText(contexto, aviso, Toast.LENGTH_SHORT).show()
            onGuardado()
        }
    }

    // Avisos de las acciones (contraseña, desactivar, activar). La pantalla no se cierra.
    LaunchedEffect(estado.aviso) {
        estado.aviso?.let { aviso ->
            Toast.makeText(contexto, aviso, Toast.LENGTH_SHORT).show()
            viewModel.avisoMostrado()
        }
    }

    if (estado.dialogoPassword) {
        DialogoPasswordNueva(
            estado = estado,
            onCambio = viewModel::cambiarPasswordNueva,
            onGuardar = viewModel::guardarPasswordNueva,
            onCancelar = viewModel::cerrarDialogoPassword,
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(if (esNuevo) "Nuevo usuario" else "Editar usuario") },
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

            else -> CamposUsuario(
                esNuevo = esNuevo,
                estado = estado,
                onNombre = viewModel::cambiarNombre,
                onUsername = viewModel::cambiarUsername,
                onPassword = viewModel::cambiarPassword,
                onRol = viewModel::cambiarRol,
                onGuardar = viewModel::guardar,
                onPasswordNueva = viewModel::abrirDialogoPassword,
                onCambiarActivo = viewModel::cambiarActivo,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CamposUsuario(
    esNuevo: Boolean,
    estado: FormularioUsuarioUiState,
    onNombre: (String) -> Unit,
    onUsername: (String) -> Unit,
    onPassword: (String) -> Unit,
    onRol: (Rol) -> Unit,
    onGuardar: () -> Unit,
    onPasswordNueva: () -> Unit,
    onCambiarActivo: () -> Unit,
) {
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
            supportingText = { Text(estado.validacion.errorNombre ?: "Como aparecerá en las ventas y movimientos") },
            // Words: el teclado pone en mayúscula la primera letra de cada palabra (Carmen López).
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )

        // Al editar, el nombre de usuario se ve pero no se puede cambiar (el backend tampoco lo permite).
        OutlinedTextField(
            value = estado.username,
            onValueChange = onUsername,
            label = { Text("Nombre de usuario") },
            singleLine = true,
            enabled = esNuevo,
            isError = estado.validacion.errorUsername != null,
            supportingText = {
                Text(estado.validacion.errorUsername ?: if (esNuevo) "Con el que entrará en la app" else "No se puede cambiar")
            },
            // Sin autocorrector ni mayúscula automática: el nombre de usuario se escribe tal cual.
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )

        // La contraseña solo se pide al crear. Para cambiar la de un usuario que ya existe
        // está el botón «Poner contraseña nueva», más abajo.
        if (esNuevo) {
            CampoPassword(
                valor = estado.password,
                onCambio = onPassword,
                etiqueta = "Contraseña",
                error = estado.validacion.errorPassword,
                ayuda = "Al menos $PASSWORD_MINIMO caracteres. Dísela al usuario para que entre.",
                modifier = Modifier.fillMaxWidth()
            )
        }

        Text("Rol", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
        // Botones segmentados: las dos opciones a la vista y solo una elegida, como unos radio buttons.
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            Rol.entries.forEachIndexed { indice, rol ->
                SegmentedButton(
                    selected = estado.rol == rol,
                    onClick = { onRol(rol) },
                    // Nadie puede cambiarse su propio rol, para no quedarse sin permisos por error.
                    enabled = !estado.esYo,
                    shape = SegmentedButtonDefaults.itemShape(index = indice, count = Rol.entries.size),
                    label = { Text(rol.texto) }
                )
            }
        }
        Text(
            if (estado.esYo) "No puedes cambiar tu propio rol." else ayudaRol(estado.rol),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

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
                Text(if (esNuevo) "Crear usuario" else "Guardar cambios")
            }
        }

        // Las acciones solo tienen sentido con un usuario que ya existe, y nunca sobre uno mismo:
        // la contraseña propia se cambia desde Cuenta (que pide la actual) y nadie puede desactivarse.
        if (!esNuevo && !estado.esYo) {
            AccionesUsuario(estado, onPasswordNueva, onCambiarActivo)
        }
    }
}

@Composable
private fun AccionesUsuario(
    estado: FormularioUsuarioUiState,
    onPasswordNueva: () -> Unit,
    onCambiarActivo: () -> Unit,
) {
    // Confirmación antes de desactivar. Activar no la pide: no tiene consecuencias que lamentar.
    var confirmandoDesactivar by rememberSaveable { mutableStateOf(false) }

    HorizontalDivider(Modifier.padding(vertical = 16.dp))

    OutlinedButton(
        onClick = onPasswordNueva,
        enabled = !estado.enviandoAccion,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Poner contraseña nueva")
    }

    if (estado.activo) {
        // En rojo porque deja al usuario sin poder entrar.
        OutlinedButton(
            onClick = { confirmandoDesactivar = true },
            enabled = !estado.enviandoAccion,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Desactivar usuario")
        }
    } else {
        OutlinedButton(
            onClick = onCambiarActivo,
            enabled = !estado.enviandoAccion,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Activar usuario")
        }
    }

    if (confirmandoDesactivar) {
        AlertDialog(
            onDismissRequest = { confirmandoDesactivar = false },
            title = { Text("¿Desactivar a ${estado.nombre}?") },
            text = {
                Text(
                    "No podrá entrar en la app. Sus ventas y movimientos se conservan, " +
                        "y puedes volver a activarlo cuando quieras."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmandoDesactivar = false
                    onCambiarActivo()
                }) { Text("Desactivar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmandoDesactivar = false }) { Text("Cancelar") }
            }
        )
    }
}

// Diálogo para poner una contraseña nueva a otro usuario, por ejemplo si se le ha olvidado.
// No hace falta saber la anterior: por eso solo lo puede hacer el administrador.
@Composable
private fun DialogoPasswordNueva(
    estado: FormularioUsuarioUiState,
    onCambio: (String) -> Unit,
    onGuardar: () -> Unit,
    onCancelar: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Contraseña nueva") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Para ${estado.nombre}. Dísela para que pueda entrar; después podrá cambiarla desde su cuenta.")
                CampoPassword(
                    valor = estado.passwordNueva,
                    onCambio = onCambio,
                    etiqueta = "Contraseña nueva",
                    error = estado.errorPasswordNueva,
                    ayuda = "Al menos $PASSWORD_MINIMO caracteres",
                    onListo = onGuardar,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onGuardar, enabled = !estado.enviandoAccion) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) { Text("Cancelar") }
        }
    )
}

// Qué puede hacer cada rol, para que el administrador elija sabiendo lo que da.
private fun ayudaRol(rol: Rol): String = when (rol) {
    Rol.ADMIN -> "Puede hacer de todo: ajustes de stock, costes, caja y usuarios."
    Rol.EMPLEADO -> "Registra entradas, mermas, producción y ventas."
}
