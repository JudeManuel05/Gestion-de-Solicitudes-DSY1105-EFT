package cl.duoc.msusuarios.model;

import java.util.List;

/**
 * Roles de la aplicación:
 *  - CLIENTE:        crea solicitudes y ve solo las suyas.
 *  - ADMINISTRADOR:  ve todas las solicitudes y asigna cada caso a un técnico.
 *  - TECNICO:        ve los casos que le asignaron y actualiza su estado.
 */
public final class Rol {

    public static final String CLIENTE = "CLIENTE";
    public static final String ADMINISTRADOR = "ADMINISTRADOR";
    public static final String TECNICO = "TECNICO";

    public static final List<String> TODOS = List.of(CLIENTE, ADMINISTRADOR, TECNICO);

    private Rol() {
    }
}
