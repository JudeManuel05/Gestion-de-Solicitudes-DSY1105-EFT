package cl.duoc.gestionsolicitudes.viewmodel

import cl.duoc.gestionsolicitudes.data.remote.ApiException
import cl.duoc.gestionsolicitudes.data.remote.dto.UsuarioDto
import cl.duoc.gestionsolicitudes.data.repository.UsuarioRepository
import cl.duoc.gestionsolicitudes.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import cl.duoc.gestionsolicitudes.data.remote.dto.PerfilRequest

/** Registro, recuperación de contraseña y edición de perfil. */
class CuentaViewModelsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = mockk<UsuarioRepository>()
    private val cliente = UsuarioDto(1, "Cliente Demo", "cliente@demo.cl", "CLIENTE")

    // ---------------- Registro ----------------

    private fun registroLleno(repetida: String = "secreto1") = RegistroViewModel(repository).apply {
        onNombreChange("Ana Soto")
        onCorreoChange("ana@demo.cl")
        onClaveChange("secreto1")
        onClaveRepetidaChange(repetida)
    }

    @Test
    fun registroVacioMarcaLosErroresYNoLlamaAlServidor() {
        val vm = RegistroViewModel(repository)

        vm.registrar()

        assertEquals("El nombre es obligatorio", vm.uiState.value.nombreError)
        assertEquals("El correo es obligatorio", vm.uiState.value.correoError)
        assertEquals("La contraseña es obligatoria", vm.uiState.value.claveError)
        coVerify(exactly = 0) { repository.registrar(any(), any(), any()) }
    }

    @Test
    fun registroConClavesDistintasMuestraError() {
        val vm = registroLleno(repetida = "otra1234")

        assertFalse(vm.validarFormulario())
        assertEquals("Las contraseñas no coinciden", vm.uiState.value.claveRepetidaError)
    }

    @Test
    fun registroCorrectoMarcaRegistrado() {
        coEvery { repository.registrar("Ana Soto", "ana@demo.cl", "secreto1") } returns Result.success(cliente)
        val vm = registroLleno()

        vm.registrar()

        assertTrue(vm.uiState.value.registrado)
    }

    @Test
    fun registroConCorreoExistenteMuestraElMensajeDelServidor() {
        coEvery { repository.registrar(any(), any(), any()) } returns
                Result.failure(ApiException(409, "Ya existe un usuario con el correo ana@demo.cl"))
        val vm = registroLleno()

        vm.registrar()

        assertEquals("Ya existe un usuario con el correo ana@demo.cl", vm.uiState.value.mensajeError)
        assertFalse(vm.uiState.value.registrado)
    }

    // ---------------- Recuperación ----------------

    private fun recuperarEnPaso2() = RecuperarViewModel(repository).apply {
        coEvery { repository.solicitarCodigo("cliente@demo.cl") } returns Result.success(Unit)
        onCorreoChange("cliente@demo.cl")
        solicitarCodigo()
    }

    @Test
    fun pedirCodigoConCorreoInvalidoNoLlamaAlServidor() {
        val vm = RecuperarViewModel(repository)
        vm.onCorreoChange("cliente")

        vm.solicitarCodigo()

        assertEquals("Formato de correo inválido", vm.uiState.value.correoError)
        assertFalse(vm.uiState.value.codigoEnviado)
    }

    @Test
    fun pedirCodigoMuestraElPaso2() {
        assertTrue(recuperarEnPaso2().uiState.value.codigoEnviado)
    }

    @Test
    fun pedirCodigoSinConexionMuestraElError() {
        coEvery { repository.solicitarCodigo(any()) } returns Result.failure(ApiException(0, "Sin conexión"))
        val vm = RecuperarViewModel(repository)
        vm.onCorreoChange("cliente@demo.cl")

        vm.solicitarCodigo()

        assertEquals("Sin conexión", vm.uiState.value.mensajeError)
    }

    @Test
    fun codigoConFormatoInvalidoNoLlamaAlServidor() {
        val vm = recuperarEnPaso2()
        vm.onCodigoChange("12a")
        vm.onClaveNuevaChange("nueva123")

        vm.restablecer()

        assertEquals("El código tiene 6 dígitos", vm.uiState.value.codigoError)
        coVerify(exactly = 0) { repository.restablecerClave(any(), any(), any()) }
    }

    @Test
    fun codigoCorrectoRestableceLaClave() {
        coEvery { repository.restablecerClave("cliente@demo.cl", "123456", "nueva123") } returns Result.success(Unit)
        val vm = recuperarEnPaso2()
        vm.onCodigoChange("123456")
        vm.onClaveNuevaChange("nueva123")

        vm.restablecer()

        assertTrue(vm.uiState.value.restablecida)
    }

    @Test
    fun codigoRechazadoMuestraElMensajeDelServidor() {
        coEvery { repository.restablecerClave(any(), any(), any()) } returns
                Result.failure(ApiException(400, "El código es incorrecto o venció"))
        val vm = recuperarEnPaso2()
        vm.onCodigoChange("000000")
        vm.onClaveNuevaChange("nueva123")

        vm.restablecer()

        assertEquals("El código es incorrecto o venció", vm.uiState.value.mensajeError)
        assertFalse(vm.uiState.value.restablecida)
    }

    // ---------------- Perfil ----------------

    private fun perfil() = PerfilViewModel(repository).apply { iniciar(cliente) }

    @Test
    fun perfilExigeLaClaveActual() {
        val vm = perfil()

        vm.guardar()

        assertEquals("Ingresa tu contraseña actual", vm.uiState.value.claveActualError)
        coVerify(exactly = 0) { repository.actualizarPerfil(any(), any()) }
    }

    @Test
    fun perfilSinClaveNuevaSoloCambiaElNombre() {
        val actualizado = cliente.copy(nombre = "Ana Soto")
        coEvery { repository.actualizarPerfil(1, PerfilRequest("Ana Soto", "demo123", null)) } returns
                Result.success(actualizado)
        val vm = perfil()
        vm.onNombreChange("Ana Soto")
        vm.onClaveActualChange("demo123")

        vm.guardar()

        assertEquals(actualizado, vm.guardado.value)
    }

    @Test
    fun perfilValidaLaClaveNueva() {
        val vm = perfil()
        vm.onClaveActualChange("demo123")
        vm.onClaveNuevaChange("123")
        vm.onClaveRepetidaChange("1234")

        assertFalse(vm.validarFormulario())
        assertEquals("Debe tener al menos 6 caracteres", vm.uiState.value.claveNuevaError)
        assertEquals("Las contraseñas no coinciden", vm.uiState.value.claveRepetidaError)
    }

    @Test
    fun perfilConClaveActualIncorrectaMuestraError() {
        coEvery { repository.actualizarPerfil(any(), any()) } returns
                Result.failure(ApiException(400, "La contraseña actual no es correcta"))
        val vm = perfil()
        vm.onClaveActualChange("malaclave")

        vm.guardar()

        assertEquals("La contraseña actual no es correcta", vm.uiState.value.mensajeError)
        assertNull(vm.guardado.value)
    }

    @Test
    fun iniciarDosVecesNoPisaLoEscrito() {
        val vm = perfil()
        vm.onNombreChange("Ana")

        vm.iniciar(cliente)   // ej: se rotó la pantalla

        assertEquals("Ana", vm.uiState.value.nombre)
    }
}
