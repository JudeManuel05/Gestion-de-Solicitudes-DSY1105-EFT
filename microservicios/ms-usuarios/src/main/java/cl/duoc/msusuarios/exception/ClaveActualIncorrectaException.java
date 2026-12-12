package cl.duoc.msusuarios.exception;

public class ClaveActualIncorrectaException extends RuntimeException {
    public ClaveActualIncorrectaException() {
        super("La contraseña actual no es correcta");
    }
}
