package cl.duoc.gestionsolicitudes.data.remote.dto

/** JSON enviado a POST api/usuarios/registro */
data class RegistroRequest(val nombre: String, val correo: String, val clave: String)

/** JSON enviado a PUT api/usuarios/{id}. claveNueva = null mantiene la contraseña. */
data class PerfilRequest(val nombre: String, val claveActual: String, val claveNueva: String?)

/** JSON enviado a POST api/usuarios/recuperar */
data class RecuperarRequest(val correo: String)

/** JSON enviado a POST api/usuarios/restablecer */
data class RestablecerRequest(val correo: String, val codigo: String, val claveNueva: String)
