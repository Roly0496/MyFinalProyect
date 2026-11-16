package com.horneo.app.ui.componentes

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import com.horneo.app.R

// Icono de cuenta para la barra superior de las cuatro pestañas (se pone en "actions" del TopAppBar).
// Es un botón sin texto, así que lleva descripción para TalkBack.
@Composable
fun BotonCuenta(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painterResource(R.drawable.ic_account_circle), contentDescription = "Cuenta")
    }
}
