package cl.duoc.gestionsolicitudes.model

/** Estado de la pantalla de registro. null en un error = campo válido. */
data class RegistroUiState(
    val nombre: String = "",
    val correo: String = "",
    val clave: String = "",
    val claveRepetida: String = "",
    val nombreError: String? = null,
    val correoError: String? = null,
    val claveError: String? = null,
    val claveRepetidaError: String? = null,
    val mensajeError: String? = null,
    val cargando: Boolean = false,
    val registrado: Boolean = false
)

/** Estado de la recuperación: primero se pide el código y después se cambia la contraseña. */
data class RecuperarUiState(
    val correo: String = "",
    val codigo: String = "",
    val claveNueva: String = "",
    val correoError: String? = null,
    val codigoError: String? = null,
    val claveNuevaError: String? = null,
    val mensajeError: String? = null,
    val cargando: Boolean = false,
    val codigoEnviado: Boolean = false,   // true = se muestra el paso 2
    val restablecida: Boolean = false
)

/** Estado de la edición del perfil. La contraseña nueva es opcional. */
data class PerfilUiState(
    val id: Long = 0,
    val nombre: String = "",
    val correo: String = "",
    val rol: String = Rol.CLIENTE,
    val claveActual: String = "",
    val claveNueva: String = "",
    val claveRepetida: String = "",
    val nombreError: String? = null,
    val claveActualError: String? = null,
    val claveNuevaError: String? = null,
    val claveRepetidaError: String? = null,
    val mensajeError: String? = null,
    val cargando: Boolean = false
)
