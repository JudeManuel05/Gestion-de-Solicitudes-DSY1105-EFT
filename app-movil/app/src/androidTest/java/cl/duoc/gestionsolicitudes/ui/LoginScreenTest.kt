package cl.duoc.gestionsolicitudes.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.duoc.gestionsolicitudes.data.repository.UsuarioRepository
import cl.duoc.gestionsolicitudes.ui.screen.LoginScreen
import cl.duoc.gestionsolicitudes.viewmodel.LoginViewModel
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * PRUEBAS DE INTERFAZ (instrumentadas): se ejecutan en el emulador y
 * "tocan" la pantalla como lo haría el usuario: escriben y presionan botones.
 */
@RunWith(AndroidJUnit4::class)
class LoginScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var viewModel: LoginViewModel
    private var navego = false

    @Before
    fun setUp() {
        viewModel = LoginViewModel(UsuarioRepository(UsuarioApiFalsa()), SesionEnMemoria())
        composeRule.setContent {
            MaterialTheme {
                LoginScreen(viewModel = viewModel, onLoginExitoso = { navego = true })
            }
        }
    }

    @Test
    fun ingresarConCamposVaciosMuestraLosErrores() {
        composeRule.onNodeWithText("Ingresar").performClick()

        composeRule.onNodeWithText("El correo es obligatorio").assertIsDisplayed()
        composeRule.onNodeWithText("La contraseña es obligatoria").assertIsDisplayed()
        assertEquals(false, navego)
    }

    @Test
    fun claveIncorrectaMuestraElMensajeDelServidor() {
        composeRule.onNodeWithText("Correo electrónico").performTextInput("cliente@demo.cl")
        composeRule.onNodeWithText("Contraseña").performTextInput("otraclave")
        composeRule.onNodeWithText("Ingresar").performClick()

        composeRule.waitUntil(3_000) { viewModel.uiState.value.mensajeError != null }
        composeRule.onNodeWithText("Correo o contraseña incorrectos").assertIsDisplayed()
        assertEquals(false, navego)
    }

    @Test
    fun loginDelTecnicoNavegaYGuardaSuRol() {
        composeRule.onNodeWithText("Correo electrónico").performTextInput("tecnico@demo.cl")
        composeRule.onNodeWithText("Contraseña").performTextInput("demo123")
        composeRule.onNodeWithText("Ingresar").performClick()

        composeRule.waitUntil(3_000) { navego }
        assertEquals("TECNICO", viewModel.uiState.value.usuarioRol)
    }
}
