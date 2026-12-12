package cl.duoc.gestionsolicitudes.util

import cl.duoc.gestionsolicitudes.data.local.SesionLocal
import cl.duoc.gestionsolicitudes.data.local.SolicitudDao
import cl.duoc.gestionsolicitudes.data.local.SolicitudEntity
import cl.duoc.gestionsolicitudes.data.remote.dto.UsuarioDto

/** Reemplaza a DataStore en las pruebas: guarda la sesión en memoria. */
class SesionFalsa(var usuario: UsuarioDto? = null) : SesionLocal {
    override suspend fun leer() = usuario
    override suspend fun guardar(usuario: UsuarioDto) { this.usuario = usuario }
    override suspend fun borrar() { usuario = null }
}

/** Reemplaza a Room en las pruebas: una "tabla" en memoria con los mismos filtros. */
class SolicitudDaoFalso : SolicitudDao {
    val filas = mutableMapOf<Long, SolicitudEntity>()

    override suspend fun listar(correo: String?, tecnico: String?) = filas.values
        .filter { correo == null || it.correoCliente.equals(correo, ignoreCase = true) }
        .filter { tecnico == null || it.tecnicoCorreo.equals(tecnico, ignoreCase = true) }
        .sortedByDescending { it.fechaCreacion }

    override suspend fun buscarPorId(id: Long) = filas[id]
    override suspend fun insertar(solicitudes: List<SolicitudEntity>) = solicitudes.forEach { filas[it.id] = it }
    override suspend fun borrarTodo() = filas.clear()
}
