package cl.duoc.msusuarios.service;

import cl.duoc.msusuarios.dto.LoginRequest;
import cl.duoc.msusuarios.dto.PerfilRequest;
import cl.duoc.msusuarios.dto.RecuperarRequest;
import cl.duoc.msusuarios.dto.RegistroRequest;
import cl.duoc.msusuarios.dto.RestablecerRequest;
import cl.duoc.msusuarios.dto.UsuarioResponse;
import cl.duoc.msusuarios.exception.ClaveActualIncorrectaException;
import cl.duoc.msusuarios.exception.CodigoInvalidoException;
import cl.duoc.msusuarios.exception.CorreoDuplicadoException;
import cl.duoc.msusuarios.exception.CredencialesInvalidasException;
import cl.duoc.msusuarios.exception.RecursoNoEncontradoException;
import cl.duoc.msusuarios.model.Rol;
import cl.duoc.msusuarios.model.Usuario;
import cl.duoc.msusuarios.notificacion.EnviadorCodigo;
import cl.duoc.msusuarios.repository.UsuarioRepository;
import java.security.SecureRandom;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Capa de servicio: aquí viven las REGLAS DEL NEGOCIO.
 * El controlador solo recibe la petición; el repositorio solo guarda/lee.
 */
@Service
public class UsuarioService {

    public static final String ROL_CLIENTE = Rol.CLIENTE;
    static final long VIGENCIA_CODIGO_MS = 10 * 60 * 1000;   // 10 minutos
    static final int MAX_INTENTOS = 5;

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final EnviadorCodigo enviadorCodigo;
    private final SecureRandom azar = new SecureRandom();

    // Inyección de dependencias por constructor (facilita las pruebas con Mockito)
    public UsuarioService(UsuarioRepository repository, PasswordEncoder passwordEncoder,
                          EnviadorCodigo enviadorCodigo) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.enviadorCodigo = enviadorCodigo;
    }

    public UsuarioResponse login(LoginRequest request) {
        Usuario usuario = repository.findByCorreoIgnoreCase(request.correo().trim())
                .orElseThrow(CredencialesInvalidasException::new);
        // matches() compara la clave escrita con el hash guardado
        if (!passwordEncoder.matches(request.clave(), usuario.getClave())) {
            throw new CredencialesInvalidasException();
        }
        return UsuarioResponse.desde(usuario);
    }

    /** El registro público siempre crea CLIENTES: administradores y técnicos ya vienen creados. */
    public UsuarioResponse registrar(RegistroRequest request) {
        String correo = request.correo().trim().toLowerCase();
        if (repository.existsByCorreoIgnoreCase(correo)) {
            throw new CorreoDuplicadoException(correo);
        }
        Usuario nuevo = new Usuario(null, request.nombre().trim(), correo,
                passwordEncoder.encode(request.clave()), ROL_CLIENTE);
        return UsuarioResponse.desde(repository.save(nuevo));
    }

    /** Sin rol: todos los usuarios. Con rol (ej. TECNICO): solo los de ese rol. */
    public List<UsuarioResponse> listar(String rol) {
        List<Usuario> usuarios = (rol == null || rol.isBlank())
                ? repository.findAll()
                : repository.findByRolOrderByNombreAsc(rol.trim().toUpperCase());
        return usuarios.stream().map(UsuarioResponse::desde).toList();
    }

    public UsuarioResponse buscarPorId(Long id) {
        return repository.findById(id)
                .map(UsuarioResponse::desde)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario " + id));
    }

    /** Cambia el nombre y, si viene, la contraseña. El correo no se edita: identifica las solicitudes. */
    public UsuarioResponse actualizarPerfil(Long id, PerfilRequest request) {
        Usuario usuario = repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario " + id));
        if (!passwordEncoder.matches(request.claveActual(), usuario.getClave())) {
            throw new ClaveActualIncorrectaException();
        }
        usuario.setNombre(request.nombre().trim());
        if (request.claveNueva() != null) {
            usuario.setClave(passwordEncoder.encode(request.claveNueva()));
        }
        return UsuarioResponse.desde(repository.save(usuario));
    }

    /** Genera un código de 6 dígitos y lo envía. Si el correo no existe no hace nada ni avisa. */
    public void solicitarCodigo(RecuperarRequest request) {
        repository.findByCorreoIgnoreCase(request.correo().trim()).ifPresent(usuario -> {
            String codigo = String.format("%06d", azar.nextInt(1_000_000));
            usuario.setCodigoRecuperacion(passwordEncoder.encode(codigo));   // en la BD queda solo el hash
            usuario.setCodigoVence(System.currentTimeMillis() + VIGENCIA_CODIGO_MS);
            usuario.setCodigoIntentos(0);
            repository.save(usuario);
            enviadorCodigo.enviar(usuario.getCorreo(), codigo);
        });
    }

    /** Cambia la contraseña si el código es correcto, sigue vigente y no superó los intentos. */
    public void restablecerClave(RestablecerRequest request) {
        Usuario usuario = repository.findByCorreoIgnoreCase(request.correo().trim())
                .orElseThrow(CodigoInvalidoException::new);
        boolean vigente = usuario.getCodigoRecuperacion() != null
                && usuario.getCodigoVence() > System.currentTimeMillis()
                && usuario.getCodigoIntentos() < MAX_INTENTOS;
        if (!vigente) {
            throw new CodigoInvalidoException();
        }
        if (!passwordEncoder.matches(request.codigo(), usuario.getCodigoRecuperacion())) {
            usuario.setCodigoIntentos(usuario.getCodigoIntentos() + 1);
            repository.save(usuario);
            throw new CodigoInvalidoException();
        }
        usuario.setClave(passwordEncoder.encode(request.claveNueva()));
        usuario.setCodigoRecuperacion(null);   // el código sirve una sola vez
        usuario.setCodigoVence(null);
        usuario.setCodigoIntentos(null);
        repository.save(usuario);
    }
}
