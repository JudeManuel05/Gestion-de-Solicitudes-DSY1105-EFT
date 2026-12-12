package cl.duoc.gestionsolicitudes.model

/** Todo lo que la pantalla de login necesita mostrar. null en un error = campo válido. */
data class LoginUiState(
    val correo: String = "",
    val clave: String = "",
    val correoError: String? = null,
    val claveError: String? = null,
    val mensajeError: String? = null,
    val cargando: Boolean = false,
    val loginExitoso: Boolean = false,
    val verificandoSesion: Boolean = false,   // true mientras se lee la sesión guardada
    val usuarioId: Long = 0,
    val usuarioNombre: String = "",
    val usuarioCorreo: String = "",
    val usuarioRol: String = ""
)
