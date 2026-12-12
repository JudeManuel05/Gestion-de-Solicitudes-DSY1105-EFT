package cl.duoc.gestionsolicitudes.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.gestionsolicitudes.data.repository.UsuarioRepository
import cl.duoc.gestionsolicitudes.model.RegistroUiState
import cl.duoc.gestionsolicitudes.utils.Validador
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Crea cuentas nuevas con rol CLIENTE (POST /api/usuarios/registro). */
class RegistroViewModel(private val repository: UsuarioRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(RegistroUiState())
    val uiState: StateFlow<RegistroUiState> = _uiState.asStateFlow()

    fun onNombreChange(valor: String) =
        _uiState.update { it.copy(nombre = valor, nombreError = null, mensajeError = null) }

    fun onCorreoChange(valor: String) =
        _uiState.update { it.copy(correo = valor, correoError = null, mensajeError = null) }

    fun onClaveChange(valor: String) =
        _uiState.update { it.copy(clave = valor, claveError = null, mensajeError = null) }

    fun onClaveRepetidaChange(valor: String) =
        _uiState.update { it.copy(claveRepetida = valor, claveRepetidaError = null, mensajeError = null) }

    fun validarFormulario(): Boolean {
        _uiState.update {
            it.copy(
                nombreError = Validador.nombre(it.nombre),
                correoError = Validador.correo(it.correo),
                claveError = Validador.clave(it.clave),
                claveRepetidaError = Validador.repetirClave(it.clave, it.claveRepetida)
            )
        }
        return with(_uiState.value) {
            listOf(nombreError, correoError, claveError, claveRepetidaError).all { it == null }
        }
    }

    fun registrar() {
        if (!validarFormulario()) return
        val estado = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, mensajeError = null) }
            repository.registrar(estado.nombre, estado.correo, estado.clave)
                .onSuccess { _uiState.update { it.copy(cargando = false, registrado = true) } }
                .onFailure { e -> _uiState.update { it.copy(cargando = false, mensajeError = e.message) } }
        }
    }
}
