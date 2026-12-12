package cl.duoc.msusuarios.notificacion;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** SIMULA el envío de un correo: el código aparece en la consola de ms-usuarios. */
@Component
public class EnviadorCodigoConsola implements EnviadorCodigo {

    private static final Logger log = LoggerFactory.getLogger(EnviadorCodigoConsola.class);

    @Override
    public void enviar(String correo, String codigo) {
        log.info("==== CORREO SIMULADO para {} ==== Código de recuperación: {} (vence en 10 minutos)", correo, codigo);
    }
}
