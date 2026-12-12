package cl.duoc.gestionsolicitudes.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.gestionsolicitudes.data.remote.dto.AsignacionRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.SolicitudRequest
import cl.duoc.gestionsolicitudes.data.remote.dto.UsuarioDto
import cl.duoc.gestionsolicitudes.data.remote.esSinConexion
import cl.duoc.gestionsolicitudes.data.repository.SolicitudRepository
import cl.duoc.gestionsolicitudes.data.repository.UsuarioRepository
import cl.duoc.gestionsolicitudes.model.ListaUiState
import cl.duoc.gestionsolicitudes.model.Rol
import cl.duoc.gestionsolicitudes.model.Solicitud
import cl.duoc.gestionsolicitudes.model.SolicitudUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel del módulo de solicitudes (lista + formulario).
 * View -> ViewModel -> Repository -> Retrofit -> ms-solicitudes -> Base de datos
 *
 * Lo que ve y puede hacer cada usuario depende de su ROL:
 *  - CLIENTE:        crea y edita SUS solicitudes.
 *  - ADMINISTRADOR:  ve TODAS y asigna cada caso a un técnico.
 *  - TECNICO:        ve los casos que le asignaron y actualiza el estado.
 *
 * @param usuarioRepository se usa para traer la lista de técnicos (ms-usuarios).
 * @param notificar función que muestra una notificación local. Se recibe por
 * constructor para no depender de Android y poder probar el ViewModel con JUnit.
 */
class SolicitudViewModel(
    private val repository: SolicitudRepository,
    private val usuarioRepository: UsuarioRepository,
    private val notificar: (titulo: String, mensaje: String) -> Unit = { _, _ -> }
) : ViewModel() {

    // Usuario que inició sesión
    private var correoUsuario: String? = null
    private var rolUsuario: String = Rol.CLIENTE

    private val _lista = MutableStateFlow(ListaUiState())
    val lista: StateFlow<ListaUiState> = _lista.asStateFlow()

    private val _uiState = MutableStateFlow(SolicitudUiState())
    val uiState: StateFlow<SolicitudUiState> = _uiState.asStateFlow()

    // Técnicos disponibles (solo los necesita el administrador para asignar)
    private val _tecnicos = MutableStateFlow<List<UsuarioDto>>(emptyList())
    val tecnicos: StateFlow<List<UsuarioDto>> = _tecnicos.asStateFlow()

    /** Se llama al iniciar o cerrar sesión: guarda quién es y limpia lo del usuario anterior. */
    fun configurarUsuario(correo: String, rol: String = Rol.CLIENTE) {
        val nuevoCorreo = correo.ifBlank { null }
        val nuevoRol = rol.ifBlank { Rol.CLIENTE }
        // Mismo usuario (ej: se rotó la pantalla): no se borra lo que está escribiendo
        if (nuevoCorreo == correoUsuario && nuevoRol == rolUsuario) return
        correoUsuario = nuevoCorreo
        rolUsuario = nuevoRol
        _lista.value = ListaUiState(rol = rolUsuario)
        _uiState.value = SolicitudUiState(rol = rolUsuario)
    }

    /** Al cerrar sesión se elimina la copia local de las solicitudes. */
    fun borrarDatosLocales() {
        viewModelScope.launch { repository.borrarGuardadas() }
    }

    // ---------- LISTA (GET /api/solicitudes) ----------
    fun cargarSolicitudes() {
        viewModelScope.launch {
            _lista.update { it.copy(cargando = true, error = null) }
            // Cada rol pide al microservicio solo lo que le corresponde
            val correo = correoUsuario.takeIf { rolUsuario == Rol.CLIENTE }     // ?correo=
            val tecnico = correoUsuario.takeIf { rolUsuario == Rol.TECNICO }    // ?tecnico=
            repository.listar(correo, tecnico)                                  // administrador: todas
                .onSuccess { datos -> _lista.value = ListaUiState(solicitudes = datos, rol = rolUsuario) }
                .onFailure { e ->
                    // Sin conexión se muestra la última copia guardada en Room
                    val guardadas = if (e.esSinConexion()) repository.listarGuardadas(correo, tecnico) else emptyList()
                    _lista.value = if (guardadas.isNotEmpty()) {
                        ListaUiState(solicitudes = guardadas, rol = rolUsuario, sinConexion = true)
                    } else {
                        _lista.value.copy(cargando = false, error = e.message)
                    }
                }
        }
    }

    /** GET /api/usuarios?rol=TECNICO en ms-usuarios (solo para el administrador). */
    fun cargarTecnicos() {
        if (rolUsuario != Rol.ADMINISTRADOR) return
        viewModelScope.launch {
            usuarioRepository.listarTecnicos()
                .onSuccess { _tecnicos.value = it }
                .onFailure { e -> _uiState.update { it.copy(mensajeError = e.message) } }
        }
    }

    // ---------- FORMULARIO ----------
    /** id = 0 prepara un formulario vacío; otro id trae la solicitud desde el microservicio. */
    fun cargarSolicitud(id: Long) {
        if (id == 0L) {
            _uiState.value = SolicitudUiState(rol = rolUsuario)
            return
        }
        viewModelScope.launch {
            _uiState.value = SolicitudUiState(id = id, cargando = true, rol = rolUsuario)
            repository.obtenerPorId(id)
                .onSuccess { s ->
                    _uiState.value = SolicitudUiState(
                        id = s.id,
                        codigo = s.codigo,
                        titulo = s.titulo,
                        descripcion = s.descripcion,
                        categoria = s.categoria,
                        servicio = s.servicio.orEmpty(),
                        evidenciaUri = s.evidenciaUri,
                        estado = s.estado,
                        estadoOriginal = s.estado,
                        fechaCreacion = s.fechaCreacion,
                        tecnicoCorreo = s.tecnicoCorreo,
                        tecnicoNombre = s.tecnicoNombre,
                        tecnicoOriginal = s.tecnicoCorreo,
                        rol = rolUsuario
                    )
                }
                .onFailure { e -> _uiState.update { it.copy(cargando = false, mensajeError = e.message) } }
        }
    }

    // Eventos de la View: actualizan el valor y limpian el error de ese campo
    fun onTituloChange(valor: String) {
        _uiState.update { it.copy(titulo = valor, tituloError = null) }
    }

    fun onDescripcionChange(valor: String) {
        _uiState.update { it.copy(descripcion = valor, descripcionError = null) }
    }

    fun onCategoriaChange(valor: String) {
        _uiState.update { it.copy(categoria = valor, categoriaError = null, servicioError = null) }
    }

    fun onServicioChange(valor: String) {
        _uiState.update { it.copy(servicio = valor, servicioError = null) }
    }

    fun onEstadoChange(valor: String) {
        _uiState.update { it.copy(estado = valor) }
    }

    /** El administrador elige un técnico de la lista desplegable. */
    fun onTecnicoChange(tecnico: UsuarioDto) {
        _uiState.update { it.copy(tecnicoCorreo = tecnico.correo, tecnicoNombre = tecnico.nombre) }
    }

    fun onEvidenciaCapturada(uri: String) {
        _uiState.update { it.copy(evidenciaUri = uri) }
    }

    fun quitarEvidencia() {
        _uiState.update { it.copy(evidenciaUri = null) }
    }

    fun limpiarError() {
        _uiState.update { it.copy(mensajeError = null) }
    }

    // REGLAS DEL NEGOCIO: validación centralizada, la pantalla solo muestra los errores
    fun validarFormulario(): Boolean {
        val estado = _uiState.value
        val tituloError = when {
            estado.titulo.isBlank() -> "El título es obligatorio"
            estado.titulo.trim().length < 5 -> "El título debe tener al menos 5 caracteres"
            else -> null
        }
        val descripcionError = when {
            estado.descripcion.isBlank() -> "La descripción es obligatoria"
            estado.descripcion.trim().length < 10 -> "Describe la necesidad (mínimo 10 caracteres)"
            else -> null
        }
        val categoriaError = if (estado.categoria.isBlank()) "Selecciona una categoría" else null
        val servicioError = if (estado.servicioObligatorio && estado.servicio.isBlank()) {
            "Indica el servicio o sitio relacionado"
        } else null

        _uiState.update {
            it.copy(
                tituloError = tituloError,
                descripcionError = descripcionError,
                categoriaError = categoriaError,
                servicioError = servicioError
            )
        }
        return listOf(tituloError, descripcionError, categoriaError, servicioError).all { it == null }
    }

    /**
     * INSERTAR (POST) o ACTUALIZAR en el microservicio:
     *  - Cliente/administrador: PUT con los datos.
     *  - Administrador: además PATCH /asignar si cambió el técnico.
     *  - Administrador/técnico: además PATCH /estado si cambió el estado.
     *  - Técnico: solo PATCH /estado (no toca los datos del cliente).
     */
    fun guardar() {
        val estado = _uiState.value
        if (estado.puedeEditarDatos && !validarFormulario()) return
        viewModelScope.launch {
            _uiState.update { it.copy(guardando = true, mensajeError = null) }

            val resultado = when {
                !estado.esEdicion -> repository.crear(armarRequest(estado))
                !estado.puedeEditarDatos -> repository.cambiarEstado(estado.id, estado.estado)
                else -> repository.actualizar(estado.id, armarRequest(estado)).mapCatching { actualizada ->
                    var ultima = actualizada
                    val tecnicoCambio = estado.tecnicoCorreo != null && estado.tecnicoCorreo != estado.tecnicoOriginal
                    if (estado.puedeAsignarTecnico && tecnicoCambio) {
                        ultima = repository.asignarTecnico(
                            estado.id,
                            AsignacionRequest(estado.tecnicoCorreo!!, estado.tecnicoNombre.orEmpty(), correoUsuario)
                        ).getOrThrow()
                        notificar("Solicitud ${ultima.codigo} asignada", "Técnico: ${ultima.tecnicoNombre}")
                    }
                    // El estado va después de asignar, para respetar lo que eligió el administrador
                    if (estado.puedeCambiarEstado && estado.estado != estado.estadoOriginal) {
                        ultima = repository.cambiarEstado(estado.id, estado.estado).getOrThrow()
                    }
                    ultima
                }
            }

            resultado
                .onSuccess { guardada ->
                    val accion = if (estado.esEdicion) "actualizada" else "recibida"
                    notificar("Solicitud ${guardada.codigo} $accion", guardada.titulo)
                    _uiState.update {
                        it.copy(codigo = guardada.codigo, guardando = false, guardadoExitosamente = true)
                    }
                    cargarSolicitudes()
                }
                .onFailure { e ->
                    _uiState.update { it.copy(guardando = false, mensajeError = e.message) }
                }
        }
    }

    private fun armarRequest(estado: SolicitudUiState) = SolicitudRequest(
        titulo = estado.titulo.trim(),
        descripcion = estado.descripcion.trim(),
        categoria = estado.categoria,
        servicio = estado.servicio.trim(),
        evidenciaUri = estado.evidenciaUri,
        correoCliente = correoUsuario        // al editar, el servidor conserva el cliente original
    )

    /** ELIMINAR (DELETE /api/solicitudes/{id}). */
    fun eliminar() {
        val estado = _uiState.value
        if (!estado.esEdicion || !estado.puedeEliminar) return
        viewModelScope.launch {
            _uiState.update { it.copy(guardando = true, mensajeError = null) }
            repository.eliminar(estado.id)
                .onSuccess {
                    notificar("Solicitud ${estado.codigo} eliminada", estado.titulo)
                    _uiState.update { it.copy(guardando = false, eliminadoExitosamente = true) }
                    cargarSolicitudes()
                }
                .onFailure { e -> _uiState.update { it.copy(guardando = false, mensajeError = e.message) } }
        }
    }

    /** La pantalla avisa que ya reaccionó al guardado/eliminado (navegó atrás). */
    fun onGuardadoConsumido() {
        _uiState.update { it.copy(guardadoExitosamente = false, eliminadoExitosamente = false) }
    }

    /** Usado por el lector QR: GET /api/solicitudes/codigo/{codigo}. null si no existe. */
    suspend fun buscarPorCodigo(codigo: String): Solicitud? =
        repository.obtenerPorCodigo(codigo).getOrNull()
}
