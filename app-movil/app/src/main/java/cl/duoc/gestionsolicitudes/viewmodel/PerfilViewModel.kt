package cl.duoc.gestionsolicitudes.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.gestionsolicitudes.data.remote.dto.PerfilRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.UsuarioDto
import cl.duoc.gestionsolicitudes.data.repository.UsuarioRepository
import cl.duoc.gestionsolicitudes.model.PerfilUiState
import cl.duoc.gestionsolicitudes.utils.Validador
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Modificación del perfil propio (PUT /api/usuarios/{id}). */
class PerfilViewModel(private val repository: UsuarioRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(PerfilUiState())
    val uiState: StateFlow<PerfilUiState> = _uiState.asStateFlow()

    // Distinto de null cuando el servidor confirmó los cambios
    private val _guardado = MutableStateFlow<UsuarioDto?>(null)
    val guardado: StateFlow<UsuarioDto?> = _guardado.asStateFlow()

    /** Carga los datos de la sesión una sola vez (no pisa lo escrito si se rota la pantalla). */
    fun iniciar(usuario: UsuarioDto) {
        if (_uiState.value.id == usuario.id) return
        _uiState.value = PerfilUiState(usuario.id, usuario.nombre, usuario.correo, usuario.rol)
    }

    fun onNombreChange(valor: String) =
        _uiState.update { it.copy(nombre = valor, nombreError = null, mensajeError = null) }

    fun onClaveActualChange(valor: String) =
        _uiState.update { it.copy(claveActual = valor, claveActualError = null, mensajeError = null) }

    fun onClaveNuevaChange(valor: String) =
        _uiState.update { it.copy(claveNueva = valor, claveNuevaError = null, mensajeError = null) }

    fun onClaveRepetidaChange(valor: String) =
        _uiState.update { it.copy(claveRepetida = valor, claveRepetidaError = null, mensajeError = null) }

    fun validarFormulario(): Boolean {
        _uiState.update {
            it.copy(
                nombreError = Validador.nombre(it.nombre),
                claveActualError = if (it.claveActual.isBlank()) "Ingresa tu contraseña actual" else null,
                // Vacía = no se quiere cambiar la contraseña
                claveNuevaError = if (it.claveNueva.isEmpty()) null else Validador.clave(it.claveNueva),
                claveRepetidaError = Validador.repetirClave(it.claveNueva, it.claveRepetida)
            )
        }
        return with(_uiState.value) {
            listOf(nombreError, claveActualError, claveNuevaError, claveRepetidaError).all { it == null }
        }
    }

    fun guardar() {
        if (!validarFormulario()) return
        val estado = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, mensajeError = null) }
            val request = PerfilRequest(estado.nombre.trim(), estado.claveActual, estado.claveNueva.ifEmpty { null })
            repository.actualizarPerfil(estado.id, request)
                .onSuccess { usuario ->
                    _uiState.update { it.copy(cargando = false) }
                    _guardado.value = usuario
                }
                .onFailure { e -> _uiState.update { it.copy(cargando = false, mensajeError = e.message) } }
        }
    }
}
