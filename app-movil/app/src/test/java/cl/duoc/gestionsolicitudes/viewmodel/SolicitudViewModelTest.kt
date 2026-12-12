package cl.duoc.gestionsolicitudes.viewmodel

import cl.duoc.gestionsolicitudes.data.remote.ApiException
import cl.duoc.gestionsolicitudes.data.remote.dto.AsignacionRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.SolicitudRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.UsuarioDto
import cl.duoc.gestionsolicitudes.data.repository.SolicitudRepository
import cl.duoc.gestionsolicitudes.data.repository.UsuarioRepository
import cl.duoc.gestionsolicitudes.model.Rol
import cl.duoc.gestionsolicitudes.model.Solicitud
import cl.duoc.gestionsolicitudes.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Pruebas del SolicitudViewModel: validaciones, persistencia remota y ROLES.
 * Se mockean los repositorios (MockK) y la función de notificación:
 * no se necesita ni el emulador ni los microservicios encendidos.
 */
class SolicitudViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: SolicitudRepository
    private lateinit var usuarioRepository: UsuarioRepository
    private lateinit var viewModel: SolicitudViewModel
    private val notificaciones = mutableListOf<String>()

    private fun solicitud(
        id: Long = 1,
        estado: String = "Recibida",
        tecnicoCorreo: String? = null,
        tecnicoNombre: String? = null
    ) = Solicitud(
        id = id, codigo = "SOL-1A2B3C4D", titulo = "Sitio web caído",
        descripcion = "El sitio no carga desde ayer", categoria = "Incidente técnico",
        servicio = "www.cliente.cl", evidenciaUri = null, estado = estado,
        correoCliente = "cliente@demo.cl", fechaCreacion = 0, fechaActualizacion = 0,
        tecnicoCorreo = tecnicoCorreo, tecnicoNombre = tecnicoNombre
    )

    private val tecnico = UsuarioDto(3, "Técnico Demo", "tecnico@demo.cl", Rol.TECNICO)

    @Before
    fun setUp() {
        repository = mockk(relaxed = true)
        usuarioRepository = mockk(relaxed = true)
        coEvery { repository.listar(any(), any()) } returns Result.success(emptyList())
        viewModel = SolicitudViewModel(repository, usuarioRepository) { titulo, _ -> notificaciones.add(titulo) }
        viewModel.configurarUsuario("cliente@demo.cl", Rol.CLIENTE)
    }

    private fun llenarFormularioValido() {
        viewModel.onTituloChange("Sitio web caído")
        viewModel.onDescripcionChange("El sitio no carga desde ayer")
        viewModel.onCategoriaChange("Incidente técnico")
        viewModel.onServicioChange("www.cliente.cl")
    }

    // ---------------- Validaciones ----------------

    @Test
    fun formularioVacioMarcaTodosLosErrores() {
        assertFalse(viewModel.validarFormulario())

        val estado = viewModel.uiState.value
        assertEquals("El título es obligatorio", estado.tituloError)
        assertEquals("La descripción es obligatoria", estado.descripcionError)
        assertEquals("Selecciona una categoría", estado.categoriaError)
    }

    @Test
    fun servicioNoEsObligatorioEnCategoriaConsulta() {
        viewModel.onTituloChange("Consulta de precios")
        viewModel.onDescripcionChange("Quiero saber cuánto cuesta un hosting")
        viewModel.onCategoriaChange("Consulta")

        assertTrue(viewModel.validarFormulario())
        assertNull(viewModel.uiState.value.servicioError)
    }

    @Test
    fun formularioInvalidoNoLlamaAlMicroservicio() = runTest {
        viewModel.onTituloChange("Hola")          // muy corto

        viewModel.guardar()

        coVerify(exactly = 0) { repository.crear(any()) }
    }

    // ---------------- CLIENTE ----------------

    @Test
    fun guardarNuevaEnviaPostConElCorreoDelUsuario() = runTest {
        val enviado = slot<SolicitudRequest>()   // captura lo que se envía al servidor
        coEvery { repository.crear(capture(enviado)) } returns Result.success(solicitud())
        llenarFormularioValido()

        viewModel.guardar()

        assertEquals("Sitio web caído", enviado.captured.titulo)
        assertEquals("cliente@demo.cl", enviado.captured.correoCliente)
        assertTrue(viewModel.uiState.value.guardadoExitosamente)
        assertEquals("Solicitud SOL-1A2B3C4D recibida", notificaciones.first())
        coVerify { repository.listar("cliente@demo.cl", null) }   // la lista se refresca
    }

    @Test
    fun errorDelServidorSeMuestraEnPantalla() = runTest {
        coEvery { repository.crear(any()) } returns
                Result.failure(ApiException(0, "No se pudo conectar con el servidor."))
        llenarFormularioValido()

        viewModel.guardar()

        assertEquals("No se pudo conectar con el servidor.", viewModel.uiState.value.mensajeError)
        assertFalse(viewModel.uiState.value.guardadoExitosamente)
    }

    @Test
    fun clienteSoloPideSusSolicitudes() = runTest {
        coEvery { repository.listar("cliente@demo.cl", null) } returns
                Result.success(listOf(solicitud(1), solicitud(2)))

        viewModel.cargarSolicitudes()

        assertEquals(2, viewModel.lista.value.solicitudes.size)
        assertFalse(viewModel.lista.value.cargando)
        assertEquals("Mis solicitudes", viewModel.lista.value.titulo)
        assertTrue(viewModel.lista.value.puedeCrear)
    }

    @Test
    fun clienteNoPuedeCambiarElEstado() = runTest {
        coEvery { repository.obtenerPorId(1) } returns Result.success(solicitud())

        viewModel.cargarSolicitud(1)

        assertFalse(viewModel.uiState.value.puedeCambiarEstado)
        assertFalse(viewModel.uiState.value.puedeAsignarTecnico)
    }

    @Test
    fun eliminarLlamaAlDeleteDelMicroservicio() = runTest {
        coEvery { repository.obtenerPorId(1) } returns Result.success(solicitud())
        coEvery { repository.eliminar(1) } returns Result.success(Unit)

        viewModel.cargarSolicitud(1)
        viewModel.eliminar()

        coVerify { repository.eliminar(1) }
        assertTrue(viewModel.uiState.value.eliminadoExitosamente)
    }

    // ---------------- ADMINISTRADOR ----------------

    @Test
    fun administradorVeTodasLasSolicitudes() = runTest {
        viewModel.configurarUsuario("admin@demo.cl", Rol.ADMINISTRADOR)

        viewModel.cargarSolicitudes()

        coVerify { repository.listar(null, null) }                 // sin filtros = todas
        assertEquals("Todas las solicitudes", viewModel.lista.value.titulo)
        assertFalse(viewModel.lista.value.puedeCrear)
    }

    @Test
    fun administradorCargaLaListaDeTecnicos() = runTest {
        coEvery { usuarioRepository.listarTecnicos() } returns Result.success(listOf(tecnico))
        viewModel.configurarUsuario("admin@demo.cl", Rol.ADMINISTRADOR)

        viewModel.cargarTecnicos()

        assertEquals(listOf(tecnico), viewModel.tecnicos.value)
    }

    @Test
    fun administradorAsignaTecnicoYLuegoCambiaEstado() = runTest {
        viewModel.configurarUsuario("admin@demo.cl", Rol.ADMINISTRADOR)
        val asignacion = slot<AsignacionRequest>()
        coEvery { repository.obtenerPorId(1) } returns Result.success(solicitud())
        coEvery { repository.actualizar(1, any()) } returns Result.success(solicitud())
        coEvery { repository.asignarTecnico(1, capture(asignacion)) } returns
                Result.success(solicitud(estado = "En revisión", tecnicoCorreo = "tecnico@demo.cl", tecnicoNombre = "Técnico Demo"))
        coEvery { repository.cambiarEstado(1, "En proceso") } returns
                Result.success(solicitud(estado = "En proceso", tecnicoCorreo = "tecnico@demo.cl", tecnicoNombre = "Técnico Demo"))

        viewModel.cargarSolicitud(1)
        viewModel.onTecnicoChange(tecnico)
        viewModel.onEstadoChange("En proceso")
        viewModel.guardar()

        // Se guarda quién asignó el caso (el administrador)
        assertEquals("tecnico@demo.cl", asignacion.captured.tecnicoCorreo)
        assertEquals("admin@demo.cl", asignacion.captured.asignadoPor)
        // Orden: PUT datos -> PATCH asignar -> PATCH estado
        coVerifyOrder {
            repository.actualizar(1, any())
            repository.asignarTecnico(1, any())
            repository.cambiarEstado(1, "En proceso")
        }
        assertTrue(viewModel.uiState.value.guardadoExitosamente)
        assertTrue(notificaciones.contains("Solicitud SOL-1A2B3C4D asignada"))
    }

    @Test
    fun administradorSinCambiarTecnicoNoLlamaAAsignar() = runTest {
        viewModel.configurarUsuario("admin@demo.cl", Rol.ADMINISTRADOR)
        coEvery { repository.obtenerPorId(1) } returns
                Result.success(solicitud(tecnicoCorreo = "tecnico@demo.cl", tecnicoNombre = "Técnico Demo"))
        coEvery { repository.actualizar(1, any()) } returns Result.success(solicitud())

        viewModel.cargarSolicitud(1)
        viewModel.guardar()

        coVerify(exactly = 0) { repository.asignarTecnico(any(), any()) }
    }

    // ---------------- TÉCNICO ----------------

    @Test
    fun tecnicoSoloPideLosCasosQueLeAsignaron() = runTest {
        viewModel.configurarUsuario("tecnico@demo.cl", Rol.TECNICO)
        coEvery { repository.listar(null, "tecnico@demo.cl") } returns
                Result.success(listOf(solicitud(tecnicoCorreo = "tecnico@demo.cl", tecnicoNombre = "Técnico Demo")))

        viewModel.cargarSolicitudes()

        assertEquals(1, viewModel.lista.value.solicitudes.size)
        assertEquals("Mis casos asignados", viewModel.lista.value.titulo)
        assertFalse(viewModel.lista.value.puedeCrear)
    }

    @Test
    fun tecnicoSoloActualizaElEstadoSinTocarLosDatos() = runTest {
        viewModel.configurarUsuario("tecnico@demo.cl", Rol.TECNICO)
        coEvery { repository.obtenerPorId(1) } returns
                Result.success(solicitud(estado = "En revisión", tecnicoCorreo = "tecnico@demo.cl"))
        coEvery { repository.cambiarEstado(1, "Resuelta") } returns Result.success(solicitud(estado = "Resuelta"))

        viewModel.cargarSolicitud(1)
        assertFalse(viewModel.uiState.value.puedeEditarDatos)
        assertFalse(viewModel.uiState.value.puedeEliminar)
        viewModel.onEstadoChange("Resuelta")
        viewModel.guardar()

        coVerify { repository.cambiarEstado(1, "Resuelta") }
        coVerify(exactly = 0) { repository.actualizar(any(), any()) }
        coVerify(exactly = 0) { repository.asignarTecnico(any(), any()) }
        assertTrue(viewModel.uiState.value.guardadoExitosamente)
    }

    @Test
    fun tecnicoNoPuedeEliminar() = runTest {
        viewModel.configurarUsuario("tecnico@demo.cl", Rol.TECNICO)
        coEvery { repository.obtenerPorId(1) } returns Result.success(solicitud())

        viewModel.cargarSolicitud(1)
        viewModel.eliminar()

        coVerify(exactly = 0) { repository.eliminar(any()) }
    }

    // ---------------- Sin conexión y sesión ----------------

    @Test
    fun sinConexionMuestraLaCopiaGuardada() = runTest {
        coEvery { repository.listar(any(), any()) } returns Result.failure(ApiException(0, "Sin conexión"))
        coEvery { repository.listarGuardadas("cliente@demo.cl", null) } returns listOf(solicitud())

        viewModel.cargarSolicitudes()

        assertTrue(viewModel.lista.value.sinConexion)
        assertEquals(1, viewModel.lista.value.solicitudes.size)
        assertNull(viewModel.lista.value.error)
    }

    @Test
    fun sinConexionYSinCopiaMuestraElError() = runTest {
        coEvery { repository.listar(any(), any()) } returns Result.failure(ApiException(0, "Sin conexión"))
        coEvery { repository.listarGuardadas(any(), any()) } returns emptyList()

        viewModel.cargarSolicitudes()

        assertEquals("Sin conexión", viewModel.lista.value.error)
        assertFalse(viewModel.lista.value.sinConexion)
    }

    @Test
    fun errorDelServidorNoUsaLaCopiaGuardada() = runTest {
        coEvery { repository.listar(any(), any()) } returns Result.failure(ApiException(500, "Error 500"))

        viewModel.cargarSolicitudes()

        coVerify(exactly = 0) { repository.listarGuardadas(any(), any()) }
        assertEquals("Error 500", viewModel.lista.value.error)
    }

    @Test
    fun configurarElMismoUsuarioNoBorraLoEscrito() {
        viewModel.onTituloChange("A medio escribir")

        viewModel.configurarUsuario("cliente@demo.cl", Rol.CLIENTE)     // rotación de pantalla
        assertEquals("A medio escribir", viewModel.uiState.value.titulo)

        viewModel.configurarUsuario("admin@demo.cl", Rol.ADMINISTRADOR) // otro usuario
        assertEquals("", viewModel.uiState.value.titulo)
    }

    @Test
    fun borrarDatosLocalesVaciaLaCopia() = runTest {
        viewModel.borrarDatosLocales()

        coVerify { repository.borrarGuardadas() }
    }

    @Test
    fun evidenciaSeAgregaYSeQuita() {
        viewModel.onEvidenciaCapturada("content://foto.jpg")
        assertEquals("content://foto.jpg", viewModel.uiState.value.evidenciaUri)

        viewModel.quitarEvidencia()
        assertNull(viewModel.uiState.value.evidenciaUri)
    }

    @Test
    fun codigoQrInexistenteDevuelveNull() = runTest {
        coEvery { repository.obtenerPorCodigo("SOL-X") } returns Result.failure(ApiException(404, "No existe"))

        assertNull(viewModel.buscarPorCodigo("SOL-X"))
    }
}
