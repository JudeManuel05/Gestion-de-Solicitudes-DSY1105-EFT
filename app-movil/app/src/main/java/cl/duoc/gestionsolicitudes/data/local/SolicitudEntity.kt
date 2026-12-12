package cl.duoc.gestionsolicitudes.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import cl.duoc.gestionsolicitudes.model.Solicitud

/** Copia local (Room) de una solicitud. La versión oficial es la del microservicio. */
@Entity(tableName = "solicitudes")
data class SolicitudEntity(
    @PrimaryKey val id: Long,   // el mismo id que asignó el servidor
    val codigo: String,
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val servicio: String?,
    val evidenciaUri: String?,
    val estado: String,
    val correoCliente: String?,
    val fechaCreacion: Long,
    val fechaActualizacion: Long,
    val tecnicoCorreo: String?,
    val tecnicoNombre: String?,
    val asignadoPor: String?
)

fun Solicitud.aEntidad() = SolicitudEntity(
    id, codigo, titulo, descripcion, categoria, servicio, evidenciaUri, estado, correoCliente,
    fechaCreacion, fechaActualizacion, tecnicoCorreo, tecnicoNombre, asignadoPor
)

fun SolicitudEntity.aModelo() = Solicitud(
    id, codigo, titulo, descripcion, categoria, servicio, evidenciaUri, estado, correoCliente,
    fechaCreacion, fechaActualizacion, tecnicoCorreo, tecnicoNombre, asignadoPor
)
