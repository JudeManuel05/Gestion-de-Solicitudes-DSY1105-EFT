package cl.duoc.gestionsolicitudes.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.gestionsolicitudes.model.Rol

@Composable
fun MenuScreen(
    nombreUsuario: String,
    rol: String,
    onVerSolicitudes: () -> Unit,
    onEscanearQr: () -> Unit,
    onVerIndicadores: () -> Unit,
    onVerPerfil: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    // Activa la animación de entrada de las opciones
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    // La primera opción cambia según el rol de quien inició sesión
    val (tituloSolicitudes, descripcionSolicitudes) = when (rol) {
        Rol.ADMINISTRADOR -> "Todas las solicitudes" to "Revisa los casos y asígnalos a un técnico"
        Rol.TECNICO -> "Mis casos asignados" to "Solicitudes que te asignó el administrador"
        else -> "Mis solicitudes" to "Revisa, crea y edita tus solicitudes"
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())   // en pantallas pequeñas no caben todas las opciones
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Hola, $nombreUsuario", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            AssistChip(
                onClick = {},
                label = { Text("Rol: ${Rol.nombreVisible(rol)}") },
                leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
            Text(
                "¿Qué deseas hacer?",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(400)) + slideInVertically(tween(400)) { it / 2 }
            ) {
                OpcionMenu(
                    icono = Icons.AutoMirrored.Filled.ListAlt,
                    titulo = tituloSolicitudes,
                    descripcion = descripcionSolicitudes,
                    onClick = onVerSolicitudes
                )
            }
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(400, delayMillis = 150)) +
                        slideInVertically(tween(400, delayMillis = 150)) { it / 2 }
            ) {
                OpcionMenu(
                    icono = Icons.Filled.QrCodeScanner,
                    titulo = "Escanear código QR",
                    descripcion = "Consulta una solicitud con la cámara",
                    onClick = onEscanearQr
                )
            }
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(400, delayMillis = 300)) +
                        slideInVertically(tween(400, delayMillis = 300)) { it / 2 }
            ) {
                OpcionMenu(
                    icono = Icons.Filled.ShowChart,
                    titulo = "Indicadores económicos",
                    descripcion = "UF, dólar, euro y UTM del día (API externa)",
                    onClick = onVerIndicadores
                )
            }

            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(400, delayMillis = 450)) +
                        slideInVertically(tween(400, delayMillis = 450)) { it / 2 }
            ) {
                OpcionMenu(
                    icono = Icons.Filled.ManageAccounts,
                    titulo = "Mi perfil",
                    descripcion = "Cambia tu nombre o tu contraseña",
                    onClick = onVerPerfil
                )
            }

            OutlinedButton(onClick = onCerrarSesion, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Cerrar sesión")
            }
        }
    }
}

@Composable
private fun OpcionMenu(
    icono: ImageVector,
    titulo: String,
    descripcion: String,
    onClick: () -> Unit
) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
            Spacer(Modifier.width(16.dp))
            Column {
                Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(descripcion, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}