package cl.duoc.msusuarios.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.matches;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import cl.duoc.msusuarios.model.Usuario;
import cl.duoc.msusuarios.notificacion.EnviadorCodigo;
import cl.duoc.msusuarios.repository.UsuarioRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Prueba la lógica del servicio SIN base de datos:
 * el repositorio y el cifrador se reemplazan por mocks de Mockito.
 */
@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository repository;      // mock: no toca la BD

    @Mock
    private PasswordEncoder passwordEncoder;   // mock: controlamos si la clave coincide

    @Mock
    private EnviadorCodigo enviadorCodigo;     // mock: no se envía nada

    @InjectMocks
    private UsuarioService service;            // clase real que se prueba

    private final Usuario cliente =
            new Usuario(1L, "Cliente Demo", "cliente@demo.cl", "HASH", "CLIENTE");

    @Test
    void loginCorrectoDevuelveElUsuarioSinClave() {
        // Arrange (preparar): el repositorio encuentra al usuario y la clave coincide
        when(repository.findByCorreoIgnoreCase("cliente@demo.cl")).thenReturn(Optional.of(cliente));
        when(passwordEncoder.matches("demo123", "HASH")).thenReturn(true);

        // Act (ejecutar)
        UsuarioResponse respuesta = service.login(new LoginRequest("cliente@demo.cl", "demo123"));

        // Assert (verificar)
        assertEquals("Cliente Demo", respuesta.nombre());
        assertEquals("CLIENTE", respuesta.rol());
    }

    @Test
    void loginConClaveIncorrectaLanzaExcepcion() {
        when(repository.findByCorreoIgnoreCase("cliente@demo.cl")).thenReturn(Optional.of(cliente));
        when(passwordEncoder.matches("malaclave", "HASH")).thenReturn(false);

        assertThrows(CredencialesInvalidasException.class,
                () -> service.login(new LoginRequest("cliente@demo.cl", "malaclave")));
    }

    @Test
    void loginConCorreoInexistenteLanzaExcepcion() {
        when(repository.findByCorreoIgnoreCase("nadie@demo.cl")).thenReturn(Optional.empty());

        assertThrows(CredencialesInvalidasException.class,
                () -> service.login(new LoginRequest("nadie@demo.cl", "demo123")));
    }

    @Test
    void registrarCifraLaClaveYAsignaRolCliente() {
        when(repository.existsByCorreoIgnoreCase("nuevo@demo.cl")).thenReturn(false);
        when(passwordEncoder.encode("secreto1")).thenReturn("HASH-NUEVO");
        when(repository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });

        UsuarioResponse creado = service.registrar(new RegistroRequest("Nuevo", "Nuevo@Demo.cl", "secreto1"));

        assertEquals(10L, creado.id());
        assertEquals("nuevo@demo.cl", creado.correo()); // se normaliza a minúsculas
        assertEquals("CLIENTE", creado.rol());
        verify(passwordEncoder).encode("secreto1");     // la clave SIEMPRE se cifra
    }

    @Test
    void listarPorRolDevuelveSoloLosTecnicos() {
        when(repository.findByRolOrderByNombreAsc("TECNICO")).thenReturn(List.of(
                new Usuario(3L, "Técnico Demo", "tecnico@demo.cl", "HASH", "TECNICO"),
                new Usuario(4L, "Técnico Soporte", "tecnico2@demo.cl", "HASH", "TECNICO")));

        List<UsuarioResponse> tecnicos = service.listar("tecnico");   // se acepta en minúsculas

        assertEquals(2, tecnicos.size());
        assertEquals("TECNICO", tecnicos.get(0).rol());
        verify(repository, never()).findAll();
    }

    @Test
    void listarSinRolDevuelveTodos() {
        when(repository.findAll()).thenReturn(List.of(cliente));

        assertEquals(1, service.listar(null).size());
    }

    @Test
    void registrarCorreoDuplicadoNoGuarda() {
        when(repository.existsByCorreoIgnoreCase("cliente@demo.cl")).thenReturn(true);

        assertThrows(CorreoDuplicadoException.class,
                () -> service.registrar(new RegistroRequest("Otro", "cliente@demo.cl", "demo123")));
        verify(repository, never()).save(any());
    }

    // ---------------- Perfil ----------------

    @Test
    void actualizarPerfilCambiaNombreYClave() {
        when(repository.findById(1L)).thenReturn(Optional.of(cliente));
        when(passwordEncoder.matches("demo123", "HASH")).thenReturn(true);
        when(passwordEncoder.encode("nueva123")).thenReturn("HASH-NUEVO");
        when(repository.save(cliente)).thenReturn(cliente);

        UsuarioResponse r = service.actualizarPerfil(1L, new PerfilRequest(" Ana Soto ", "demo123", "nueva123"));

        assertEquals("Ana Soto", r.nombre());
        assertEquals("HASH-NUEVO", cliente.getClave());
    }

    @Test
    void actualizarPerfilSinClaveNuevaConservaLaActual() {
        when(repository.findById(1L)).thenReturn(Optional.of(cliente));
        when(passwordEncoder.matches("demo123", "HASH")).thenReturn(true);
        when(repository.save(cliente)).thenReturn(cliente);

        service.actualizarPerfil(1L, new PerfilRequest("Ana Soto", "demo123", null));

        assertEquals("HASH", cliente.getClave());
    }

    @Test
    void actualizarPerfilConClaveActualIncorrectaNoGuarda() {
        when(repository.findById(1L)).thenReturn(Optional.of(cliente));
        when(passwordEncoder.matches("mala", "HASH")).thenReturn(false);

        assertThrows(ClaveActualIncorrectaException.class,
                () -> service.actualizarPerfil(1L, new PerfilRequest("Ana", "mala", null)));
        verify(repository, never()).save(any());
    }

    // ---------------- Recuperación de contraseña ----------------

    private void conCodigo(long vence, int intentos) {
        cliente.setCodigoRecuperacion("HASH-CODIGO");
        cliente.setCodigoVence(vence);
        cliente.setCodigoIntentos(intentos);
        when(repository.findByCorreoIgnoreCase("cliente@demo.cl")).thenReturn(Optional.of(cliente));
    }

    private static long enUnMinuto() {
        return System.currentTimeMillis() + 60_000;
    }

    @Test
    void solicitarCodigoGuardaElHashYEnviaSeisDigitos() {
        when(repository.findByCorreoIgnoreCase("cliente@demo.cl")).thenReturn(Optional.of(cliente));
        when(passwordEncoder.encode(anyString())).thenReturn("HASH-CODIGO");

        service.solicitarCodigo(new RecuperarRequest("cliente@demo.cl"));

        assertEquals("HASH-CODIGO", cliente.getCodigoRecuperacion());
        verify(enviadorCodigo).enviar(eq("cliente@demo.cl"), matches("\\d{6}"));
    }

    @Test
    void solicitarCodigoDeCorreoInexistenteNoEnviaNada() {
        when(repository.findByCorreoIgnoreCase("nadie@demo.cl")).thenReturn(Optional.empty());

        service.solicitarCodigo(new RecuperarRequest("nadie@demo.cl"));

        verify(enviadorCodigo, never()).enviar(any(), any());
    }

    @Test
    void restablecerConCodigoCorrectoCambiaLaClaveYAnulaElCodigo() {
        conCodigo(enUnMinuto(), 0);
        when(passwordEncoder.matches("123456", "HASH-CODIGO")).thenReturn(true);
        when(passwordEncoder.encode("nueva123")).thenReturn("HASH-NUEVO");

        service.restablecerClave(new RestablecerRequest("cliente@demo.cl", "123456", "nueva123"));

        assertEquals("HASH-NUEVO", cliente.getClave());
        assertNull(cliente.getCodigoRecuperacion());
    }

    @Test
    void codigoIncorrectoSumaUnIntentoYNoCambiaLaClave() {
        conCodigo(enUnMinuto(), 0);
        when(passwordEncoder.matches("000000", "HASH-CODIGO")).thenReturn(false);

        assertThrows(CodigoInvalidoException.class, () -> service.restablecerClave(
                new RestablecerRequest("cliente@demo.cl", "000000", "nueva123")));
        assertEquals(1, cliente.getCodigoIntentos());
        assertEquals("HASH", cliente.getClave());
    }

    @Test
    void codigoVencidoSeRechaza() {
        conCodigo(System.currentTimeMillis() - 1, 0);

        assertThrows(CodigoInvalidoException.class, () -> service.restablecerClave(
                new RestablecerRequest("cliente@demo.cl", "123456", "nueva123")));
    }

    @Test
    void codigoSeBloqueaTrasCincoIntentos() {
        conCodigo(enUnMinuto(), UsuarioService.MAX_INTENTOS);

        assertThrows(CodigoInvalidoException.class, () -> service.restablecerClave(
                new RestablecerRequest("cliente@demo.cl", "123456", "nueva123")));
    }
}
