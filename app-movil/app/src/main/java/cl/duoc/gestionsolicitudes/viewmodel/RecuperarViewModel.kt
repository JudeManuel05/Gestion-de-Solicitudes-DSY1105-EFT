package cl.duoc.gestionsolicitudes.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.gestionsolicitudes.data.repository.UsuarioRepository
import cl.duoc.gestionsolicitudes.model.RecuperarUiState
import cl.duoc.gestionsolicitudes.utils.Validador
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Recuperación de contraseña en dos pasos: pedir el código y usarlo. */
class RecuperarViewModel(private val repository: UsuarioRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(RecuperarUiState())
    val uiState: StateFlow<RecuperarUiState> = _uiState.asStateFlow()

    fun onCorreoChange(valor: String) =
        _uiState.update { it.copy(correo = valor, correoError = null, mensajeError = null) }

    fun onCodigoChange(valor: String) =
        _uiState.update { it.copy(codigo = valor, codigoError = null, mensajeError = null) }

    fun onClaveNuevaChange(valor: String) =
        _uiState.update { it.copy(claveNueva = valor, claveNuevaError = null, mensajeError = null) }

    /** Paso 1: POST /api/usuarios/recuperar. También sirve para pedir otro código. */
    fun solicitarCodigo() {
        val error = Validador.correo(_uiState.value.correo)
        _uiState.update { it.copy(correoError = error) }
        if (error != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, mensajeError = null) }
            repository.solicitarCodigo(_uiState.value.correo)
                .onSuccess {
                    _uiState.update {
                        it.copy(cargando = false, codigoEnviado = true, codigo = "", codigoError = null)
                    }
                }
                .onFailure { e -> _uiState.update { it.copy(cargando = false, mensajeError = e.message) } }
        }
    }

    /** Paso 2: POST /api/usuarios/restablecer. */
    fun restablecer() {
        _uiState.update {
            it.copy(
                codigoError = Validador.codigo(it.codigo),
                claveNuevaError = Validador.clave(it.claveNueva)
            )
        }
        val estado = _uiState.value
        if (estado.codigoError != null || estado.claveNuevaError != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, mensajeError = null) }
            repository.restablecerClave(estado.correo, estado.codigo, estado.claveNueva)
                .onSuccess { _uiState.update { it.copy(cargando = false, restablecida = true) } }
                .onFailure { e -> _uiState.update { it.copy(cargando = false, mensajeError = e.message) } }
        }
    }
}
