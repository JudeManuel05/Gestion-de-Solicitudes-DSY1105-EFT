package cl.duoc.gestionsolicitudes.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import android.app.Application
import android.widget.Toast
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cl.duoc.gestionsolicitudes.data.remote.dto.UsuarioDto
import cl.duoc.gestionsolicitudes.ui.screen.IndicadoresScreen
import cl.duoc.gestionsolicitudes.ui.screen.ListaSolicitudesScreen
import cl.duoc.gestionsolicitudes.ui.screen.LoginScreen
import cl.duoc.gestionsolicitudes.ui.screen.MenuScreen
import cl.duoc.gestionsolicitudes.ui.screen.PerfilScreen
import cl.duoc.gestionsolicitudes.ui.screen.QrScannerScreen
import cl.duoc.gestionsolicitudes.ui.screen.RecuperarClaveScreen
import cl.duoc.gestionsolicitudes.ui.screen.RegistroScreen
import cl.duoc.gestionsolicitudes.ui.screen.SolicitudFormScreen
import cl.duoc.gestionsolicitudes.viewmodel.IndicadoresViewModel
import cl.duoc.gestionsolicitudes.viewmodel.LoginViewModel
import cl.duoc.gestionsolicitudes.viewmodel.appViewModelFactory
import cl.duoc.gestionsolicitudes.viewmodel.QrViewModel
import cl.duoc.gestionsolicitudes.viewmodel.SolicitudViewModel

/** Nombres de las rutas en un solo lugar. */
object Rutas {
    const val LOGIN = "login"
    const val REGISTRO = "registro"
    const val RECUPERAR = "recuperar"
    const val MENU = "menu"
    const val PERFIL = "perfil"
    const val LISTA = "lista"
    const val QR = "qr"
    const val INDICADORES = "indicadores"
    const val FORMULARIO = "formulario/{id}"
    fun formulario(id: Long = 0L) = "formulario/$id" // 0 = nueva solicitud
}

private const val DURACION = 350

/**
 * Secuencia: Login -> Menú -> ListaSolicitudesScreen -> SolicitudFormScreen
 * Los ViewModel se crean aquí una sola vez (con la fábrica que les entrega
 * sus repositorios) y se comparten entre pantallas.
 */
@Composable
fun AppNavigation(
    hasCameraPermission: Boolean,
    onRequestCameraPermission: () -> Unit
) {
    val navController = rememberNavController()
    val app = LocalContext.current.applicationContext as Application
    val avisar = { mensaje: String -> Toast.makeText(app, mensaje, Toast.LENGTH_SHORT).show() }
    val factory = remember { appViewModelFactory(app) }
    val loginViewModel: LoginViewModel = viewModel(factory = factory)
    val solicitudViewModel: SolicitudViewModel = viewModel(factory = factory)
    val qrViewModel: QrViewModel = viewModel(factory = factory)
    val indicadoresViewModel: IndicadoresViewModel = viewModel(factory = factory)
    val loginState by loginViewModel.uiState.collectAsState()

    // Quién inició sesión y con qué ROL (cliente, administrador o técnico):
    // define qué solicitudes ve y qué puede hacer con ellas
    LaunchedEffect(loginState.usuarioCorreo, loginState.usuarioRol) {
        solicitudViewModel.configurarUsuario(loginState.usuarioCorreo, loginState.usuarioRol)
    }

    // Mientras se lee la sesión guardada en el teléfono todavía no se sabe qué pantalla abrir
    if (loginState.verificandoSesion) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val inicio = rememberSaveable { if (loginState.loginExitoso) Rutas.MENU else Rutas.LOGIN }

    NavHost(
        navController = navController,
        startDestination = inicio,
        // Animaciones de transición entre pantallas
        enterTransition = {
            slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(DURACION)) + fadeIn(tween(DURACION))
        },
        exitTransition = {
            slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(DURACION)) + fadeOut(tween(DURACION))
        },
        popEnterTransition = {
            slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(DURACION)) + fadeIn(tween(DURACION))
        },
        popExitTransition = {
            slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(DURACION)) + fadeOut(tween(DURACION))
        }
    ) {
        composable(Rutas.LOGIN) {
            LoginScreen(
                viewModel = loginViewModel,
                onLoginExitoso = {
                    // Se quita el login del historial: "atrás" no vuelve a él
                    navController.navigate(Rutas.MENU) {
                        popUpTo(Rutas.LOGIN) { inclusive = true }
                    }
                },
                onCrearCuenta = { navController.navigate(Rutas.REGISTRO) },
                onOlvideClave = { navController.navigate(Rutas.RECUPERAR) }
            )
        }

        composable(Rutas.REGISTRO) {
            RegistroScreen(
                viewModel = viewModel(factory = factory),
                onRegistrado = { correo ->
                    avisar("Cuenta creada. Ya puedes ingresar")
                    loginViewModel.onCorreoChange(correo)   // deja el login listo
                    navController.popBackStack()
                },
                onVolver = { navController.popBackStack() }
            )
        }

        composable(Rutas.RECUPERAR) {
            RecuperarClaveScreen(
                viewModel = viewModel(factory = factory),
                onRestablecida = { correo ->
                    avisar("Contraseña actualizada. Ya puedes ingresar")
                    loginViewModel.onCorreoChange(correo)
                    navController.popBackStack()
                },
                onVolver = { navController.popBackStack() }
            )
        }

        composable(Rutas.PERFIL) {
            PerfilScreen(
                viewModel = viewModel(factory = factory),
                usuario = UsuarioDto(
                    loginState.usuarioId, loginState.usuarioNombre, loginState.usuarioCorreo, loginState.usuarioRol
                ),
                onGuardado = { usuario ->
                    avisar("Perfil actualizado")
                    loginViewModel.actualizarSesion(usuario)
                    navController.popBackStack()
                },
                onVolver = { navController.popBackStack() }
            )
        }

        composable(Rutas.MENU) {
            MenuScreen(
                nombreUsuario = loginState.usuarioNombre,
                rol = loginState.usuarioRol,
                onVerSolicitudes = { navController.navigate(Rutas.LISTA) },
                onEscanearQr = { navController.navigate(Rutas.QR) },
                onVerIndicadores = { navController.navigate(Rutas.INDICADORES) },
                onVerPerfil = { navController.navigate(Rutas.PERFIL) },
                onCerrarSesion = {
                    solicitudViewModel.borrarDatosLocales()
                    loginViewModel.cerrarSesion()
                    navController.navigate(Rutas.LOGIN) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                }
            )
        }

        composable(Rutas.LISTA) {
            ListaSolicitudesScreen(
                viewModel = solicitudViewModel,
                onNuevaSolicitud = { navController.navigate(Rutas.formulario()) },
                onEditarSolicitud = { id -> navController.navigate(Rutas.formulario(id)) },
                onEscanearQr = { navController.navigate(Rutas.QR) },
                onVolver = { navController.popBackStack() }
            )
        }

        composable(
            route = Rutas.FORMULARIO,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getLong("id") ?: 0L
            SolicitudFormScreen(
                id = id,
                viewModel = solicitudViewModel,
                hasCameraPermission = hasCameraPermission,
                onRequestCameraPermission = onRequestCameraPermission,
                onGuardado = { navController.popBackStack() },
                onVolver = { navController.popBackStack() }
            )
        }

        composable(Rutas.QR) {
            QrScannerScreen(
                viewModel = qrViewModel,
                hasCameraPermission = hasCameraPermission,
                onRequestPermission = onRequestCameraPermission,
                buscarSolicitud = solicitudViewModel::buscarPorCodigo,
                onAbrirSolicitud = { id ->
                    qrViewModel.clearResult()
                    navController.navigate(Rutas.formulario(id)) {
                        popUpTo(Rutas.QR) { inclusive = true }
                    }
                },
                onVolver = {
                    qrViewModel.clearResult()
                    navController.popBackStack()
                }
            )
        }

        composable(Rutas.INDICADORES) {
            IndicadoresScreen(
                viewModel = indicadoresViewModel,
                onVolver = { navController.popBackStack() }
            )
        }
    }
}
