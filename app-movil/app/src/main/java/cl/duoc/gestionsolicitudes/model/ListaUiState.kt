package cl.duoc.gestionsolicitudes.model

/** Estado de la lista de solicitudes que viene del microservicio. */
data class ListaUiState(
    val cargando: Boolean = false,
    val solicitudes: List<Solicitud> = emptyList(),
    val error: String? = null,
    val rol: String = Rol.CLIENTE,     // cambia el título y las acciones de la pantalla
    val sinConexion: Boolean = false   // true = se muestra la copia guardada en el teléfono
) {
    val titulo: String
        get() = when (rol) {
            Rol.ADMINISTRADOR -> "Todas las solicitudes"
            Rol.TECNICO -> "Mis casos asignados"
            else -> "Mis solicitudes"
        }

    /** Solo el cliente crea solicitudes nuevas. */
    val puedeCrear: Boolean get() = rol == Rol.CLIENTE
}
