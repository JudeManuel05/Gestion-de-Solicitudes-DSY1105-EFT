package cl.duoc.mssolicitudes.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * JSON que envía el ADMINISTRADOR para asignar un caso a un técnico:
 * {"tecnicoCorreo": "tecnico@demo.cl", "tecnicoNombre": "Técnico Demo", "asignadoPor": "admin@demo.cl"}
 */
public record AsignacionRequest(
        @NotBlank(message = "Selecciona un técnico")
        @Email(message = "Correo del técnico inválido")
        String tecnicoCorreo,

        @NotBlank(message = "El nombre del técnico es obligatorio")
        String tecnicoNombre,

        String asignadoPor
) {
}
