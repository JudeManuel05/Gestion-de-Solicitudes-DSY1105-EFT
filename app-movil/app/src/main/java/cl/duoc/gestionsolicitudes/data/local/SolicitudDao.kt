package cl.duoc.gestionsolicitudes.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

/**
 * Consultas a la copia local. Los filtros son los mismos del microservicio:
 * correo -> las del cliente; tecnico -> los casos del técnico; ambos null -> todas.
 */
@Dao
interface SolicitudDao {

    @Query(
        """SELECT * FROM solicitudes
           WHERE (:correo IS NULL OR correoCliente = :correo COLLATE NOCASE)
             AND (:tecnico IS NULL OR tecnicoCorreo = :tecnico COLLATE NOCASE)
           ORDER BY fechaCreacion DESC"""
    )
    suspend fun listar(correo: String?, tecnico: String?): List<SolicitudEntity>

    @Query("SELECT * FROM solicitudes WHERE id = :id")
    suspend fun buscarPorId(id: Long): SolicitudEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(solicitudes: List<SolicitudEntity>)

    @Query("DELETE FROM solicitudes")
    suspend fun borrarTodo()

    /** Deja en el teléfono exactamente lo último que respondió el servidor. */
    @Transaction
    suspend fun reemplazar(solicitudes: List<SolicitudEntity>) {
        borrarTodo()
        insertar(solicitudes)
    }
}
