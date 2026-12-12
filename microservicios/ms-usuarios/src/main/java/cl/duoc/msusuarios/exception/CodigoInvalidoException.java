package cl.duoc.msusuarios.exception;

/** El código de recuperación no existe, venció, ya se usó o no coincide. */
public class CodigoInvalidoException extends RuntimeException {
    public CodigoInvalidoException() {
        super("El código es incorrecto o venció. Solicita uno nuevo");
    }
}
