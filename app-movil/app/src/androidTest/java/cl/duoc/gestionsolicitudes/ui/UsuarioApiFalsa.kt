package cl.duoc.gestionsolicitudes.ui

import cl.duoc.gestionsolicitudes.data.local.SesionLocal
import cl.duoc.gestionsolicitudes.data.remote.api.UsuarioApi
import cl.duoc.gestionsolicitudes.data.remote.dto.LoginRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.PerfilRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.RecuperarRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.RegistroRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.RestablecerRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.UsuarioDto
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response

/**
 * Reemplazo de ms-usuarios para las pruebas de interfaz:
 * responde como el microservicio, pero sin red ni Spring Boot encendido.
 */
class UsuarioApiFalsa : UsuarioApi {

    private val usuarios = listOf(
        UsuarioDto(1, "Cliente Demo", "cliente@demo.cl", "CLIENTE"),
        UsuarioDto(2, "Administrador Demo", "admin@demo.cl", "ADMINISTRADOR"),
        UsuarioDto(3, "Técnico Demo", "tecnico@demo.cl", "TECNICO")
    )

    override suspend fun login(request: LoginRequest): Response<UsuarioDto> {
        val usuario = usuarios.firstOrNull { it.correo == request.correo }
        return if (usuario != null && request.clave == "demo123") {
            Response.success(usuario)
        } else {
            Response.error(401, """{"mensaje":"Correo o contraseña incorrectos"}""".toResponseBody())
        }
    }

    override suspend fun listarPorRol(rol: String): Response<List<UsuarioDto>> =
        Response.success(usuarios.filter { it.rol == rol })

    override suspend fun registrar(request: RegistroRequest): Response<UsuarioDto> =
        Response.success(UsuarioDto(9, request.nombre, request.correo, "CLIENTE"))

    override suspend fun actualizarPerfil(id: Long, request: PerfilRequest): Response<UsuarioDto> =
        Response.success(usuarios.first { it.id == id }.copy(nombre = request.nombre))

    override suspend fun solicitarCodigo(request: RecuperarRequest): Response<Unit> = Response.success(Unit)
    override suspend fun restablecerClave(request: RestablecerRequest): Response<Unit> = Response.success(Unit)
}

/** Reemplazo de DataStore: la prueba siempre parte sin sesión iniciada. */
class SesionEnMemoria : SesionLocal {
    private var usuario: UsuarioDto? = null
    override suspend fun leer() = usuario
    override suspend fun guardar(usuario: UsuarioDto) { this.usuario = usuario }
    override suspend fun borrar() { usuario = null }
}
