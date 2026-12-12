package cl.duoc.gestionsolicitudes.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.gestionsolicitudes.data.local.SesionLocal
import cl.duoc.gestionsolicitudes.data.remote.dto.UsuarioDto
import cl.duoc.gestionsolicitudes.data.repository.UsuarioRepository
import cl.duoc.gestionsolicitudes.model.LoginUiState
import cl.duoc.gestionsolicitudes.utils.Validador
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** El repositorio y la sesión llegan por constructor: en las pruebas se reemplazan. */
class LoginViewModel(
    private val repository: UsuarioRepository,
    private val sesionLocal: SesionLocal
) : ViewModel() {

    // Privado y mutable dentro del ViewModel; público y de solo lectura para la View
    private val _uiState = MutableStateFlow(LoginUiState(verificandoSesion = true))
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    // Al abrir la app: si quedó una sesión guardada en el teléfono, se entra directo
    init {
        viewModelScope.launch {
            val usuario = sesionLocal.leer()
            _uiState.value = if (usuario != null) estadoConSesion(usuario) else LoginUiState()
        }
    }

    fun onCorreoChange(valor: String) {
        _uiState.update { it.copy(correo = valor, correoError = null, mensajeError = null) }
    }

    fun onClaveChange(valor: String) {
        _uiState.update { it.copy(clave = valor, claveError = null, mensajeError = null) }
    }

    // REGLAS DEL NEGOCIO: la validación vive aquí (y en Validador), no en la pantalla
    fun validarFormulario(): Boolean {
        _uiState.update {
            it.copy(correoError = Validador.correo(it.correo), claveError = Validador.clave(it.clave))
        }
        return _uiState.value.correoError == null && _uiState.value.claveError == null
    }

    /** Valida localmente y luego consulta al microservicio ms-usuarios (POST /api/usuarios/login). */
    fun iniciarSesion() {
        if (!validarFormulario()) return
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, mensajeError = null) }
            repository.autenticar(_uiState.value.correo, _uiState.value.clave)
                .onSuccess { usuario ->
                    sesionLocal.guardar(usuario)
                    _uiState.value = estadoConSesion(usuario)   // la contraseña no se conserva
                }
                .onFailure { error ->
                    _uiState.update { it.copy(cargando = false, mensajeError = error.message) }
                }
        }
    }

    /** Después de editar el perfil: refresca el nombre en pantalla y en la sesión guardada. */
    fun actualizarSesion(usuario: UsuarioDto) {
        _uiState.value = estadoConSesion(usuario)
        viewModelScope.launch { sesionLocal.guardar(usuario) }
    }

    fun cerrarSesion() {
        _uiState.value = LoginUiState()
        viewModelScope.launch { sesionLocal.borrar() }
    }

    private fun estadoConSesion(usuario: UsuarioDto) = LoginUiState(
        loginExitoso = true,
        usuarioId = usuario.id,
        usuarioNombre = usuario.nombre,
        usuarioCorreo = usuario.correo,
        usuarioRol = usuario.rol
    )
}
