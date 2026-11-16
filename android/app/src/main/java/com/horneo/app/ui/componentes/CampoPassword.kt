package com.horneo.app.ui.componentes

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.horneo.app.R

// Campo de contraseña con el botón del ojo para mostrarla u ocultarla.
// Lo usan el login, el cambio de contraseña y la gestión de usuarios.
@Composable
fun CampoPassword(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    // Texto de debajo del campo: el error si lo hay; si no, la ayuda (si se pasa).
    error: String? = null,
    ayuda: String? = null,
    // Next: el botón del teclado pasa al campo siguiente. Done: lo cierra y ejecuta onListo.
    imeAction: ImeAction = ImeAction.Done,
    onListo: () -> Unit = {},
) {
    // Estado solo visual (no afecta a la lógica), por eso vive aquí y no en el ViewModel.
    // Cada campo tiene el suyo. rememberSaveable lo conserva también al girar la pantalla.
    var verPassword by rememberSaveable { mutableStateOf(false) }
    val textoDebajo = error ?: ayuda

    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        singleLine = true,
        isError = error != null,
        supportingText = textoDebajo?.let { texto -> { Text(texto) } },
        visualTransformation = if (verPassword) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { verPassword = !verPassword }) {
                Icon(
                    painter = painterResource(
                        if (verPassword) R.drawable.ic_visibility_off else R.drawable.ic_visibility
                    ),
                    contentDescription = if (verPassword) "Ocultar contraseña" else "Mostrar contraseña"
                )
            }
        },
        // KeyboardType.Password: el teclado no sugiere palabras ni recuerda lo escrito.
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onListo() }),
        modifier = modifier
    )
}
