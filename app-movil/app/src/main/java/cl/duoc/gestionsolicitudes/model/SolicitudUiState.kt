package cl.duoc.gestionsolicitudes.model

/**
 * Estado del formulario de solicitud (lo que se está escribiendo + errores).
 * No es lo que guarda el servidor: eso es el modelo Solicitud (JSON del microservicio).
 */
data class SolicitudUiState(
    val id: Long = 0,                 // 0 = solicitud nueva
    val codigo: String = "",
    val titulo: String = "",
    val descripcion: String = "",
    val categoria: String = "",
    val servicio: String = "",
    val evidenciaUri: String? = null,
    val estado: String = Catalogo.ESTADO_INICIAL,
    val fechaCreacion: Long? = null,

    // Técnico asignado al caso (lo elige el administrador)
    val tecnicoCorreo: String? = null,
    val tecnicoNombre: String? = null,

    val tituloError: String? = null,
    val descripcionError: String? = null,
    val categoriaError: String? = null,
    val servicioError: String? = null,

    val estadoOriginal: String = Catalogo.ESTADO_INICIAL, // para saber si el estado cambió
    val tecnicoOriginal: String? = null,                  // para saber si se cambió el técnico

    val rol: String = Rol.CLIENTE,    // rol de quien tiene la sesión abierta

    val cargando: Boolean = false,
    val guardando: Boolean = false,
    val guardadoExitosamente: Boolean = false,
    val eliminadoExitosamente: Boolean = false,
    val mensajeError: String? = null             // error que responde el microservicio
) {
    val esEdicion: Boolean get() = id != 0L

    // El servicio relacionado es obligatorio "cuando corresponda" según la categoría
    val servicioObligatorio: Boolean get() = categoria !in Catalogo.categoriasSinServicio

    // ---- Permisos según el rol ----
    /** El técnico solo actualiza el estado: no cambia los datos que escribió el cliente. */
    val puedeEditarDatos: Boolean get() = rol != Rol.TECNICO

    /** El cliente no cambia el estado: lo hacen el administrador y el técnico. */
    val puedeCambiarEstado: Boolean get() = rol != Rol.CLIENTE

    /** Solo el administrador asigna el caso a un técnico. */
    val puedeAsignarTecnico: Boolean get() = rol == Rol.ADMINISTRADOR

    /** El técnico no elimina solicitudes. */
    val puedeEliminar: Boolean get() = rol != Rol.TECNICO
}
