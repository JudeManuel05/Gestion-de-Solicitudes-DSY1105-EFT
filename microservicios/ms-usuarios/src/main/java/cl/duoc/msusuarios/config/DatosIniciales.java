package cl.duoc.msusuarios.config;

import cl.duoc.msusuarios.model.Rol;
import cl.duoc.msusuarios.model.Usuario;
import cl.duoc.msusuarios.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Crea las cuentas ficticias de prueba al levantar el servicio (clave de todas: demo123).
 * Si una cuenta ya existe no se duplica: solo se corrige su rol si cambió.
 */
@Configuration
public class DatosIniciales {

    private static final String CLAVE_DEMO = "demo123";

    @Bean
    CommandLineRunner cargarUsuarios(UsuarioRepository repository, PasswordEncoder encoder) {
        return args -> {
            crearSiNoExiste(repository, encoder, "Cliente Demo", "cliente@demo.cl", Rol.CLIENTE);
            crearSiNoExiste(repository, encoder, "Administrador Demo", "admin@demo.cl", Rol.ADMINISTRADOR);
            crearSiNoExiste(repository, encoder, "Técnico Demo", "tecnico@demo.cl", Rol.TECNICO);
            crearSiNoExiste(repository, encoder, "Técnico Soporte", "tecnico2@demo.cl", Rol.TECNICO);
        };
    }

    private void crearSiNoExiste(UsuarioRepository repository, PasswordEncoder encoder,
                                 String nombre, String correo, String rol) {
        repository.findByCorreoIgnoreCase(correo).ifPresentOrElse(
                existente -> {
                    if (!rol.equals(existente.getRol())) {   // ej: el antiguo "COORDINADOR" pasa a ADMINISTRADOR
                        existente.setRol(rol);
                        existente.setNombre(nombre);
                        repository.save(existente);
                    }
                },
                () -> repository.save(new Usuario(null, nombre, correo, encoder.encode(CLAVE_DEMO), rol))
        );
    }
}
