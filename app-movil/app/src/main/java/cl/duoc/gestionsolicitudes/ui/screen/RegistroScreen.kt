package cl.duoc.gestionsolicitudes.ui.screen

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.input.KeyboardType
import cl.duoc.gestionsolicitudes.viewmodel.RegistroViewModel

/** Crear una cuenta de cliente. Al terminar entrega el correo para prellenar el login. */
@Composable
fun RegistroScreen(viewModel: RegistroViewModel, onRegistrado: (correo: String) -> Unit, onVolver: () -> Unit) {
    val estado by viewModel.uiState.collectAsState()

    LaunchedEffect(estado.registrado) {
        if (estado.registrado) onRegistrado(estado.correo.trim())
    }

    PantallaCuenta(titulo = "Crear cuenta", onVolver = onVolver) {
        Text(
            "Regístrate como cliente para enviar tus solicitudes",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        CampoFormulario(
            valor = estado.nombre,
            onValorChange = { viewModel.onNombreChange(it) },
            etiqueta = "Nombre completo",
            icono = Icons.Filled.Person,
            error = estado.nombreError
        )
        CampoFormulario(
            valor = estado.correo,
            onValorChange = { viewModel.onCorreoChange(it) },
            etiqueta = "Correo electrónico",
            icono = Icons.Filled.Email,
            error = estado.correoError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )
        CampoClave(estado.clave, { viewModel.onClaveChange(it) }, "Contraseña", estado.claveError)
        CampoClave(
            estado.claveRepetida, { viewModel.onClaveRepetidaChange(it) }, "Repetir contraseña", estado.claveRepetidaError
        )
        AvisoError(estado.mensajeError)
        BotonConCarga("Crear cuenta", estado.cargando, viewModel::registrar)
    }
}
