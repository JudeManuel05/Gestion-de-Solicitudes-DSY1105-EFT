package cl.duoc.gestionsolicitudes.ui.screen

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import cl.duoc.gestionsolicitudes.data.remote.dto.UsuarioDto
import cl.duoc.gestionsolicitudes.viewmodel.PerfilViewModel

/** Modificar el nombre y, opcionalmente, la contraseña del usuario que inició sesión. */
@Composable
fun PerfilScreen(
    viewModel: PerfilViewModel,
    usuario: UsuarioDto,
    onGuardado: (UsuarioDto) -> Unit,
    onVolver: () -> Unit
) {
    val estado by viewModel.uiState.collectAsState()
    val guardado by viewModel.guardado.collectAsState()

    LaunchedEffect(usuario.id) { viewModel.iniciar(usuario) }
    LaunchedEffect(guardado) { guardado?.let(onGuardado) }

    PantallaCuenta(titulo = "Mi perfil", onVolver = onVolver) {
        CampoFormulario(
            valor = estado.nombre,
            onValorChange = { viewModel.onNombreChange(it) },
            etiqueta = "Nombre completo",
            icono = Icons.Filled.Person,
            error = estado.nombreError
        )
        // El correo identifica las solicitudes del usuario, por eso no se edita
        CampoFormulario(
            valor = estado.correo,
            onValorChange = {},
            etiqueta = "Correo (no se puede cambiar)",
            icono = Icons.Filled.Email,
            error = null,
            enabled = false
        )
        CampoClave(
            estado.claveActual, { viewModel.onClaveActualChange(it) }, "Contraseña actual", estado.claveActualError
        )
        Text(
            "Si quieres cambiar tu contraseña, completa también estos campos:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        CampoClave(
            estado.claveNueva, { viewModel.onClaveNuevaChange(it) }, "Contraseña nueva (opcional)", estado.claveNuevaError
        )
        CampoClave(
            estado.claveRepetida, { viewModel.onClaveRepetidaChange(it) }, "Repetir contraseña nueva", estado.claveRepetidaError
        )
        AvisoError(estado.mensajeError)
        BotonConCarga("Guardar cambios", estado.cargando, viewModel::guardar)
    }
}
