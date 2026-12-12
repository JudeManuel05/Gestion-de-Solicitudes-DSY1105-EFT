package cl.duoc.gestionsolicitudes.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cl.duoc.gestionsolicitudes.data.remote.dto.UsuarioDto
import kotlinx.coroutines.flow.first

/**
 * Recuerda quién inició sesión aunque se cierre la app. Nunca guarda la contraseña.
 * Es una interfaz para que las pruebas usen una versión en memoria.
 */
interface SesionLocal {
    suspend fun leer(): UsuarioDto?
    suspend fun guardar(usuario: UsuarioDto)
    suspend fun borrar()
}

private val Context.sesionDataStore by preferencesDataStore(name = "sesion")

/** Implementación real: DataStore Preferences. */
class SesionDataStore(private val context: Context) : SesionLocal {

    override suspend fun leer(): UsuarioDto? {
        val datos = context.sesionDataStore.data.first()
        return UsuarioDto(
            id = datos[ID] ?: return null,
            nombre = datos[NOMBRE] ?: return null,
            correo = datos[CORREO] ?: return null,
            rol = datos[ROL] ?: return null
        )
    }

    override suspend fun guardar(usuario: UsuarioDto) {
        context.sesionDataStore.edit {
            it[ID] = usuario.id
            it[NOMBRE] = usuario.nombre
            it[CORREO] = usuario.correo
            it[ROL] = usuario.rol
        }
    }

    override suspend fun borrar() {
        context.sesionDataStore.edit { it.clear() }
    }

    private companion object {
        val ID = longPreferencesKey("id")
        val NOMBRE = stringPreferencesKey("nombre")
        val CORREO = stringPreferencesKey("correo")
        val ROL = stringPreferencesKey("rol")
    }
}
