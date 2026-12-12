package cl.duoc.gestionsolicitudes.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.duoc.gestionsolicitudes.model.Rol
import cl.duoc.gestionsolicitudes.ui.screen.MenuScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** El menú cambia según el ROL de quien inició sesión. */
@RunWith(AndroidJUnit4::class)
class MenuScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var abrioSolicitudes = false

    private fun mostrarMenu(nombre: String, rol: String) {
        composeRule.setContent {
            MaterialTheme {
                MenuScreen(
                    nombreUsuario = nombre,
                    rol = rol,
                    onVerSolicitudes = { abrioSolicitudes = true },
                    onEscanearQr = {},
                    onVerIndicadores = {},
                    onVerPerfil = {},
                    onCerrarSesion = {}
                )
            }
        }
    }

    @Test
    fun clienteVeMisSolicitudes() {
        mostrarMenu("Cliente Demo", Rol.CLIENTE)

        composeRule.onNodeWithText("Hola, Cliente Demo").assertIsDisplayed()
        composeRule.onNodeWithText("Rol: Cliente").assertIsDisplayed()
        composeRule.onNodeWithText("Mis solicitudes").assertIsDisplayed()
    }

    @Test
    fun administradorVeTodasLasSolicitudes() {
        mostrarMenu("Administrador Demo", Rol.ADMINISTRADOR)

        composeRule.onNodeWithText("Rol: Administrador").assertIsDisplayed()
        composeRule.onNodeWithText("Todas las solicitudes").assertIsDisplayed()
    }

    @Test
    fun tecnicoVeSusCasosAsignadosYPuedeAbrirlos() {
        mostrarMenu("Técnico Demo", Rol.TECNICO)

        composeRule.onNodeWithText("Rol: Técnico").assertIsDisplayed()
        composeRule.onNodeWithText("Mis casos asignados").performClick()

        assertTrue(abrioSolicitudes)
    }
}
