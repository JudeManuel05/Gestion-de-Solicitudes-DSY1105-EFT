package cl.duoc.gestionsolicitudes.utils

/**
 * Reglas de los campos de cuenta, compartidas por login, registro, recuperación y perfil.
 * Cada función devuelve el mensaje de error, o null si el campo es válido.
 */
object Validador {

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun nombre(valor: String): String? = when {
        valor.isBlank() -> "El nombre es obligatorio"
        valor.trim().length < 3 -> "Debe tener al menos 3 caracteres"
        valor.trim().length > 80 -> "Debe tener hasta 80 caracteres"
        else -> null
    }

    fun correo(valor: String): String? = when {
        valor.isBlank() -> "El correo es obligatorio"
        !EMAIL_REGEX.matches(valor.trim()) -> "Formato de correo inválido"
        else -> null
    }

    fun clave(valor: String): String? = when {
        valor.isBlank() -> "La contraseña es obligatoria"
        valor.length < 6 -> "Debe tener al menos 6 caracteres"
        else -> null
    }

    fun repetirClave(clave: String, repetida: String): String? =
        if (clave != repetida) "Las contraseñas no coinciden" else null

    fun codigo(valor: String): String? =
        if (!Regex("\\d{6}").matches(valor.trim())) "El código tiene 6 dígitos" else null
}
