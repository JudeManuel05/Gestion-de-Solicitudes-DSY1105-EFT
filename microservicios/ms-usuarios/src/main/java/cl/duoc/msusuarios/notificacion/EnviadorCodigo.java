package cl.duoc.msusuarios.notificacion;

/**
 * Cómo se le hace llegar el código de recuperación al usuario.
 * El servicio solo conoce esta interfaz: para enviar correos reales basta
 * con crear otra clase que la implemente, sin tocar las reglas del negocio.
 */
public interface EnviadorCodigo {
    void enviar(String correo, String codigo);
}
