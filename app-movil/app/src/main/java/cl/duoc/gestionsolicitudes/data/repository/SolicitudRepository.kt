package cl.duoc.gestionsolicitudes.data.repository

import cl.duoc.gestionsolicitudes.data.local.SolicitudDao
import cl.duoc.gestionsolicitudes.data.local.aEntidad
import cl.duoc.gestionsolicitudes.data.local.aModelo
import cl.duoc.gestionsolicitudes.data.remote.api.SolicitudApi
import cl.duoc.gestionsolicitudes.data.remote.dto.AsignacionRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.EstadoRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.SolicitudRequest
import cl.duoc.gestionsolicitudes.data.remote.esSinConexion
import cl.duoc.gestionsolicitudes.data.remote.llamarApi
import cl.duoc.gestionsolicitudes.model.Solicitud

/**
 * Repository: única puerta de acceso a las solicitudes.
 * PERSISTENCIA REMOTA: cada operación viaja por HTTP al microservicio ms-solicitudes,
 * que la guarda en su base de datos con JPA.
 * ALMACENAMIENTO LOCAL: la última lista recibida queda copiada en Room para poder
 * consultarla sin conexión. Crear, editar y eliminar siempre requieren el servidor.
 */
class SolicitudRepository(private val api: SolicitudApi, private val dao: SolicitudDao) {

    /** correoCliente -> las del cliente; tecnicoCorreo -> los casos del técnico; ninguno -> todas. */
    suspend fun listar(correoCliente: String? = null, tecnicoCorreo: String? = null): Result<List<Solicitud>> =
        llamarApi { api.listar(correoCliente, tecnicoCorreo) }
            .onSuccess { lista -> dao.reemplazar(lista.map { it.aEntidad() }) }

    /** Última copia guardada en el teléfono, con los mismos filtros de [listar]. */
    suspend fun listarGuardadas(correoCliente: String? = null, tecnicoCorreo: String? = null): List<Solicitud> =
        dao.listar(correoCliente, tecnicoCorreo).map { it.aModelo() }

    /** Se usa al cerrar sesión: el siguiente usuario no debe encontrar datos del anterior. */
    suspend fun borrarGuardadas() = dao.borrarTodo()

    /** Del servidor; si no hay conexión, la copia local (si existe). */
    suspend fun obtenerPorId(id: Long): Result<Solicitud> {
        val remoto = llamarApi { api.obtenerPorId(id) }
        val local = if (remoto.exceptionOrNull().esSinConexion()) dao.buscarPorId(id) else null
        return local?.let { Result.success(it.aModelo()) } ?: remoto
    }

    suspend fun obtenerPorCodigo(codigo: String): Result<Solicitud> =
        llamarApi { api.obtenerPorCodigo(codigo.trim()) }

    suspend fun crear(request: SolicitudRequest): Result<Solicitud> = llamarApi { api.crear(request) }

    suspend fun actualizar(id: Long, request: SolicitudRequest): Result<Solicitud> =
        llamarApi { api.actualizar(id, request) }

    suspend fun cambiarEstado(id: Long, estado: String): Result<Solicitud> =
        llamarApi { api.cambiarEstado(id, EstadoRequest(estado)) }

    /** El administrador asigna el caso a un técnico: PATCH /api/solicitudes/{id}/asignar */
    suspend fun asignarTecnico(id: Long, request: AsignacionRequest): Result<Solicitud> =
        llamarApi { api.asignarTecnico(id, request) }

    suspend fun eliminar(id: Long): Result<Unit> = llamarApi { api.eliminar(id) }
}
