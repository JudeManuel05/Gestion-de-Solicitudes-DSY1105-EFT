package cl.duoc.gestionsolicitudes.repository

import cl.duoc.gestionsolicitudes.data.remote.RetrofitService
import cl.duoc.gestionsolicitudes.data.remote.api.UsuarioApi
import cl.duoc.gestionsolicitudes.data.repository.UsuarioRepository
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import cl.duoc.gestionsolicitudes.data.remote.dto.PerfilRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** Integración Retrofit <-> ms-usuarios usando un servidor HTTP falso (MockWebServer). */
class UsuarioRepositoryTest {

    private lateinit var servidor: MockWebServer
    private lateinit var repository: UsuarioRepository

    @Before
    fun setUp() {
        servidor = MockWebServer()
        servidor.start()
        val api = RetrofitService.crearRetrofit(servidor.url("/").toString(), OkHttpClient())
            .create(UsuarioApi::class.java)
        repository = UsuarioRepository(api)
    }

    @After
    fun tearDown() {
        servidor.shutdown()
    }

    @Test
    fun listarTecnicosPideSoloElRolTecnico() = runTest {
        servidor.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """[{"id":3,"nombre":"Técnico Demo","correo":"tecnico@demo.cl","rol":"TECNICO"},
                    {"id":4,"nombre":"Técnico Soporte","correo":"tecnico2@demo.cl","rol":"TECNICO"}]"""
            )
        )

        val tecnicos = repository.listarTecnicos().getOrThrow()

        assertEquals(2, tecnicos.size)
        assertEquals("Técnico Demo", tecnicos[0].nombre)
        val peticion = servidor.takeRequest()
        assertEquals("GET", peticion.method)
        assertEquals("/api/usuarios?rol=TECNICO", peticion.path)
    }

    @Test
    fun loginEnviaPostAlEndpointDeLogin() = runTest {
        servidor.enqueue(
            MockResponse().setResponseCode(200)
                .setBody("""{"id":2,"nombre":"Administrador Demo","correo":"admin@demo.cl","rol":"ADMINISTRADOR"}""")
        )

        val usuario = repository.autenticar("admin@demo.cl", "demo123").getOrThrow()

        assertEquals("ADMINISTRADOR", usuario.rol)
        assertEquals("POST", servidor.takeRequest().method)
    }

    @Test
    fun registrarEnviaLosDatosSinEspacios() = runTest {
        servidor.enqueue(
            MockResponse().setResponseCode(201)
                .setBody("""{"id":9,"nombre":"Ana Soto","correo":"ana@demo.cl","rol":"CLIENTE"}""")
        )

        assertEquals(9L, repository.registrar(" Ana Soto ", " ana@demo.cl ", "secreto1").getOrThrow().id)
        val peticion = servidor.takeRequest()
        assertEquals("/api/usuarios/registro", peticion.path)
        assertEquals("""{"nombre":"Ana Soto","correo":"ana@demo.cl","clave":"secreto1"}""", peticion.body.readUtf8())
    }

    @Test
    fun actualizarPerfilSinClaveNuevaNoLaEnvia() = runTest {
        servidor.enqueue(
            MockResponse().setResponseCode(200)
                .setBody("""{"id":1,"nombre":"Ana Soto","correo":"cliente@demo.cl","rol":"CLIENTE"}""")
        )

        repository.actualizarPerfil(1, PerfilRequest("Ana Soto", "demo123", null)).getOrThrow()

        val peticion = servidor.takeRequest()
        assertEquals("PUT /api/usuarios/1", "${peticion.method} ${peticion.path}")
        assertEquals("""{"nombre":"Ana Soto","claveActual":"demo123"}""", peticion.body.readUtf8())
    }

    @Test
    fun recuperacionUsaLosDosEndpoints() = runTest {
        repeat(2) { servidor.enqueue(MockResponse().setResponseCode(204)) }

        repository.solicitarCodigo("cliente@demo.cl").getOrThrow()
        repository.restablecerClave("cliente@demo.cl", "123456", "nueva123").getOrThrow()

        assertEquals("/api/usuarios/recuperar", servidor.takeRequest().path)
        assertEquals("/api/usuarios/restablecer", servidor.takeRequest().path)
    }
}
