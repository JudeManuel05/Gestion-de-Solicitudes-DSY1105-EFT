package cl.duoc.gestionsolicitudes.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.input.KeyboardType
import cl.duoc.gestionsolicitudes.viewmodel.RecuperarViewModel

/** Recuperar la contraseña: paso 1 pide el código, paso 2 define la contraseña nueva. */
@Composable
fun RecuperarClaveScreen(
    viewModel: RecuperarViewModel,
    onRestablecida: (correo: String) -> Unit,
    onVolver: () -> Unit
) {
    val estado by viewModel.uiState.collectAsState()

    LaunchedEffect(estado.restablecida) {
        if (estado.restablecida) onRestablecida(estado.correo.trim())
    }

    PantallaCuenta(titulo = "Recuperar contraseña", onVolver = onVolver) {
        Text(
            if (estado.codigoEnviado) "Si el correo está registrado, recibirás un código de 6 dígitos. Vence en 10 minutos."
            else "Ingresa el correo de tu cuenta y te enviaremos un código",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        CampoFormulario(
            valor = estado.correo,
            onValorChange = { viewModel.onCorreoChange(it) },
            etiqueta = "Correo electrónico",
            icono = Icons.Filled.Email,
            error = estado.correoError,
            enabled = !estado.codigoEnviado,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )
        AnimatedVisibility(visible = estado.codigoEnviado) {
            Column {
                CampoFormulario(
                    valor = estado.codigo,
                    onValorChange = { viewModel.onCodigoChange(it) },
                    etiqueta = "Código de 6 dígitos",
                    icono = Icons.Filled.Pin,
                    error = estado.codigoError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                CampoClave(
                    estado.claveNueva, { viewModel.onClaveNuevaChange(it) }, "Contraseña nueva", estado.claveNuevaError
                )
            }
        }
        AvisoError(estado.mensajeError)
        if (estado.codigoEnviado) {
            BotonConCarga("Cambiar contraseña", estado.cargando, viewModel::restablecer)
            TextButton(
                onClick = viewModel::solicitarCodigo,
                enabled = !estado.cargando,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Enviar otro código") }
        } else {
            BotonConCarga("Enviar código", estado.cargando, viewModel::solicitarCodigo)
        }
    }
}
