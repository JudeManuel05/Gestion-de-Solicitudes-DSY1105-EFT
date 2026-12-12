package cl.duoc.gestionsolicitudes.repository

import cl.duoc.gestionsolicitudes.data.remote.ApiException
import cl.duoc.gestionsolicitudes.data.remote.RetrofitService
import cl.duoc.gestionsolicitudes.data.remote.api.SolicitudApi
import cl.duoc.gestionsolicitudes.data.remote.dto.AsignacionRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.SolicitudRequest
import cl.duoc.gestionsolicitudes.data.repository.SolicitudRepository
import kotlinx.coroutines.test.runTest
import cl.duoc.gestionsolicitudes.util.SolicitudDaoFalso
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Prueba la integración Retrofit <-> microservicio SIN levantar Spring Boot:
 * MockWebServer es un servidor HTTP falso que devuelve el JSON que le indicamos.
 */
class SolicitudRepositoryTest {

    private lateinit var servidor: MockWebServer
    private lateinit var repository: SolicitudRepository
    private val dao = SolicitudDaoFalso()

    private val jsonSolicitud = """
        {"id":1,"codigo":"SOL-1A2B3C4D","titulo":"Sitio web caído",
         "descripcion":"El sitio no carga desde ayer","categoria":"Incidente técnico",
         "servicio":"www.cliente.cl","evidenciaUri":null,"estado":"Recibida",
         "correoCliente":"cliente@demo.cl","fechaCreacion":1700000000000,"fechaActualizacion":1700000000000,
         "tecnicoCorreo":"tecnico@demo.cl","tecnicoNombre":"Técnico Demo","asignadoPor":"admin@demo.cl"}
    """.trimIndent()

    @Before
    fun setUp() {
        servidor = MockWebServer()
        servidor.start()
        val api = RetrofitService.crearRetrofit(servidor.url("/").toString(), OkHttpClient())
            .create(SolicitudApi::class.java)
        repository = SolicitudRepository(api, dao)
    }

    @After
    fun tearDown() {
        servidor.shutdown()
    }

    @Test
    fun listarConvierteElJsonEnObjetos() = runTest {
        servidor.enqueue(MockResponse().setResponseCode(200).setBody("[$jsonSolicitud]"))

        val resultado = repository.listar()

        val lista = resultado.getOrThrow()
        assertEquals(1, lista.size)
        assertEquals("SOL-1A2B3C4D", lista[0].codigo)
        assertEquals("GET", servidor.takeRequest().method)
    }

    @Test
    fun crearEnviaPostAlEndpointCorrecto() = runTest {
        servidor.enqueue(MockResponse().setResponseCode(201).setBody(jsonSolicitud))
        val request = SolicitudRequest("Sitio web caído", "El sitio no carga desde ayer",
            "Incidente técnico", "www.cliente.cl", null, "cliente@demo.cl")

        val resultado = repository.crear(request)

        assertTrue(resultado.isSuccess)
        val peticion = servidor.takeRequest()
        assertEquals("POST", peticion.method)
        assertEquals("/api/solicitudes", peticion.path)
        assertTrue(peticion.body.readUtf8().contains("\"titulo\":\"Sitio web caído\""))
    }

    @Test
    fun errorDelMicroservicioSeConvierteEnMensaje() = runTest {
        servidor.enqueue(
            MockResponse().setResponseCode(400)
                .setBody("{\"mensaje\":\"Indica el servicio o sitio relacionado\"}")
        )

        val resultado = repository.crear(
            SolicitudRequest("Sitio web caído", "El sitio no carga desde ayer", "Hosting", "", null, null)
        )

        val error = resultado.exceptionOrNull() as ApiException
        assertEquals(400, error.codigo)
        assertEquals("Indica el servicio o sitio relacionado", error.message)
    }

    @Test
    fun eliminarUsaDeleteYAceptaRespuestaSinCuerpo() = runTest {
        servidor.enqueue(MockResponse().setResponseCode(204))

        val resultado = repository.eliminar(7)

        assertTrue(resultado.isSuccess)
        val peticion = servidor.takeRequest()
        assertEquals("DELETE", peticion.method)
        assertEquals("/api/solicitudes/7", peticion.path)
    }

    @Test
    fun listarDelTecnicoEnviaElParametroTecnico() = runTest {
        servidor.enqueue(MockResponse().setResponseCode(200).setBody("[$jsonSolicitud]"))

        val lista = repository.listar(tecnicoCorreo = "tecnico@demo.cl").getOrThrow()

        val peticion = servidor.takeRequest()
        assertEquals("tecnico@demo.cl", peticion.requestUrl?.queryParameter("tecnico"))
        assertEquals(null, peticion.requestUrl?.queryParameter("correo"))
        assertEquals("Técnico Demo", lista[0].tecnicoNombre)
    }

    @Test
    fun asignarTecnicoUsaPatchConElTecnicoYElAdministrador() = runTest {
        servidor.enqueue(MockResponse().setResponseCode(200).setBody(jsonSolicitud))

        val resultado = repository.asignarTecnico(
            1, AsignacionRequest("tecnico@demo.cl", "Técnico Demo", "admin@demo.cl")
        )

        assertEquals("tecnico@demo.cl", resultado.getOrThrow().tecnicoCorreo)
        val peticion = servidor.takeRequest()
        assertEquals("PATCH", peticion.method)
        assertEquals("/api/solicitudes/1/asignar", peticion.path)
        val cuerpo = peticion.body.readUtf8()
        assertTrue(cuerpo.contains("\"tecnicoCorreo\":\"tecnico@demo.cl\""))
        assertTrue(cuerpo.contains("\"asignadoPor\":\"admin@demo.cl\""))
    }

    @Test
    fun actualizarUsaPutYCambiarEstadoUsaPatch() = runTest {
        repeat(2) { servidor.enqueue(MockResponse().setResponseCode(200).setBody(jsonSolicitud)) }

        repository.actualizar(1, SolicitudRequest("Sitio web caído", "El sitio no carga", "Consulta", "", null, null))
        repository.cambiarEstado(1, "En proceso")

        val put = servidor.takeRequest()
        assertEquals("PUT /api/solicitudes/1", "${put.method} ${put.path}")
        val patch = servidor.takeRequest()
        assertEquals("PATCH /api/solicitudes/1/estado", "${patch.method} ${patch.path}")
        assertEquals("{\"estado\":\"En proceso\"}", patch.body.readUtf8())
    }

    @Test
    fun buscarPorCodigoQuitaLosEspaciosDelQr() = runTest {
        servidor.enqueue(MockResponse().setResponseCode(200).setBody(jsonSolicitud))

        assertEquals(1L, repository.obtenerPorCodigo(" SOL-1A2B3C4D ").getOrThrow().id)
        assertEquals("/api/solicitudes/codigo/SOL-1A2B3C4D", servidor.takeRequest().path)
    }

    // ---------------- Almacenamiento local (Room) ----------------

    private fun sinConexion() = servidor.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))

    @Test
    fun listarGuardaUnaCopiaLocalConLosMismosDatos() = runTest {
        servidor.enqueue(MockResponse().setResponseCode(200).setBody("[$jsonSolicitud]"))

        val remotas = repository.listar("cliente@demo.cl").getOrThrow()

        assertEquals(remotas, repository.listarGuardadas("cliente@demo.cl"))
        assertTrue(repository.listarGuardadas("otro@demo.cl").isEmpty())
        assertEquals(1, repository.listarGuardadas(tecnicoCorreo = "tecnico@demo.cl").size)
    }

    @Test
    fun sinConexionObtenerPorIdUsaLaCopiaLocal() = runTest {
        servidor.enqueue(MockResponse().setResponseCode(200).setBody("[$jsonSolicitud]"))
        repository.listar()
        sinConexion()

        assertEquals("SOL-1A2B3C4D", repository.obtenerPorId(1).getOrThrow().codigo)
    }

    @Test
    fun solicitudEliminadaEnElServidorNoSeMuestraDesdeLaCopiaLocal() = runTest {
        servidor.enqueue(MockResponse().setResponseCode(200).setBody("[$jsonSolicitud]"))
        repository.listar()
        servidor.enqueue(MockResponse().setResponseCode(404))   // el servidor sí respondió: manda él

        assertTrue(repository.obtenerPorId(1).isFailure)
    }

    @Test
    fun borrarGuardadasVaciaLaCopiaLocal() = runTest {
        servidor.enqueue(MockResponse().setResponseCode(200).setBody("[$jsonSolicitud]"))
        repository.listar()

        repository.borrarGuardadas()

        assertTrue(repository.listarGuardadas().isEmpty())
    }
}
