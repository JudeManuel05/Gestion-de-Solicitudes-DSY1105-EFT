package cl.duoc.gestionsolicitudes.data.repository

import cl.duoc.gestionsolicitudes.data.remote.api.UsuarioApi
import cl.duoc.gestionsolicitudes.data.remote.dto.LoginRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.PerfilRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.RecuperarRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.RegistroRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.RestablecerRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.UsuarioDto
import cl.duoc.gestionsolicitudes.data.remote.llamarApi
import cl.duoc.gestionsolicitudes.model.Rol

/**
 * Repository de usuarios: el ViewModel no sabe que existe Retrofit,
 * solo pide "autenticar" y recibe un Result (éxito o error).
 */
class UsuarioRepository(private val api: UsuarioApi) {

    suspend fun autenticar(correo: String, clave: String): Result<UsuarioDto> =
        llamarApi { api.login(LoginRequest(correo.trim(), clave)) }

    /** Crea una cuenta nueva (el servidor siempre le asigna el rol CLIENTE). */
    suspend fun registrar(nombre: String, correo: String, clave: String): Result<UsuarioDto> =
        llamarApi { api.registrar(RegistroRequest(nombre.trim(), correo.trim(), clave)) }

    suspend fun actualizarPerfil(id: Long, request: PerfilRequest): Result<UsuarioDto> =
        llamarApi { api.actualizarPerfil(id, request) }

    suspend fun solicitarCodigo(correo: String): Result<Unit> =
        llamarApi { api.solicitarCodigo(RecuperarRequest(correo.trim())) }

    suspend fun restablecerClave(correo: String, codigo: String, claveNueva: String): Result<Unit> =
        llamarApi { api.restablecerClave(RestablecerRequest(correo.trim(), codigo.trim(), claveNueva)) }

    /** Técnicos disponibles para que el administrador les asigne un caso. */
    suspend fun listarTecnicos(): Result<List<UsuarioDto>> =
        llamarApi { api.listarPorRol(Rol.TECNICO) }
}
