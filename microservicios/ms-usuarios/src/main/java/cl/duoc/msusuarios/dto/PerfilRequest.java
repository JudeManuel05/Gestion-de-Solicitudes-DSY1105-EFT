package cl.duoc.msusuarios.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos del perfil que el usuario puede modificar.
 * claveActual siempre es obligatoria: confirma que quien edita es el dueño de la cuenta.
 * claveNueva es opcional: null = se mantiene la contraseña.
 */
public record PerfilRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 80, message = "El nombre admite hasta 80 caracteres")
        String nombre,

        @NotBlank(message = "Ingresa tu contraseña actual")
        String claveActual,

        @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres")
        String claveNueva
) {
}
