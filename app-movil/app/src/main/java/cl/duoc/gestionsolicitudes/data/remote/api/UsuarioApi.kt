package cl.duoc.gestionsolicitudes.data.remote.api

import cl.duoc.gestionsolicitudes.data.remote.dto.LoginRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.PerfilRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.RecuperarRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.RegistroRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.RestablecerRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.UsuarioDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Endpoints del microservicio ms-usuarios (http://10.0.2.2:8081/). */
interface UsuarioApi {

    @POST("api/usuarios/login")
    suspend fun login(@Body request: LoginRequest): Response<UsuarioDto>

    @POST("api/usuarios/registro")
    suspend fun registrar(@Body request: RegistroRequest): Response<UsuarioDto>

    @PUT("api/usuarios/{id}")
    suspend fun actualizarPerfil(@Path("id") id: Long, @Body request: PerfilRequest): Response<UsuarioDto>

    // Recuperación de contraseña: primero se pide el código y luego se usa
    @POST("api/usuarios/recuperar")
    suspend fun solicitarCodigo(@Body request: RecuperarRequest): Response<Unit>

    @POST("api/usuarios/restablecer")
    suspend fun restablecerClave(@Body request: RestablecerRequest): Response<Unit>

    // GET api/usuarios?rol=TECNICO -> técnicos a los que el administrador puede asignar casos
    @GET("api/usuarios")
    suspend fun listarPorRol(@Query("rol") rol: String): Response<List<UsuarioDto>>
}
