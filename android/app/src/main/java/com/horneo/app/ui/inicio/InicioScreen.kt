package com.horneo.app.ui.inicio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.horneo.app.data.local.Sesion
import com.horneo.app.ui.componentes.BotonCuenta

// Pantalla provisional: se rehará con las alertas, la producción y la caja del día (boceto 02).
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InicioScreen(
    sesion: Sesion,
    onCuenta: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InicioViewModel = viewModel(factory = InicioViewModel.Factory)
) {
    val resultado by viewModel.resultado.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Inicio") }, actions = { BotonCuenta(onCuenta) })

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Hola, ${sesion.nombre}", style = MaterialTheme.typography.headlineMedium)

            Button(onClick = viewModel::comprobarConexion) {
                Text("Comprobar conexión")
            }
            resultado?.let { Text(it) }
        }
    }
}
