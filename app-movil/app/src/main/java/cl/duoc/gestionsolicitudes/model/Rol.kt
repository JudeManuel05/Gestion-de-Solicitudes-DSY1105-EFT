package cl.duoc.gestionsolicitudes.model

/**
 * Roles que entrega ms-usuarios al iniciar sesión (mismos valores que Rol.java).
 *  - CLIENTE:        crea solicitudes y ve solo las suyas.
 *  - ADMINISTRADOR:  ve todas las solicitudes y asigna cada caso a un técnico.
 *  - TECNICO:        ve los casos que le asignaron y actualiza su estado.
 */
object Rol {
    const val CLIENTE = "CLIENTE"
    const val ADMINISTRADOR = "ADMINISTRADOR"
    const val TECNICO = "TECNICO"

    /** Texto amigable para mostrar en pantalla. */
    fun nombreVisible(rol: String): String = when (rol) {
        ADMINISTRADOR -> "Administrador"
        TECNICO -> "Técnico"
        else -> "Cliente"
    }
}
