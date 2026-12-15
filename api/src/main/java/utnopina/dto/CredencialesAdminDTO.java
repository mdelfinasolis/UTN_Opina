package utnopina.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/**
 * Datos de ingreso del administrador (CU13).
 *
 * @param usuario    nombre de usuario, máximo 50 caracteres
 * @param contrasena contraseña, máximo 64 caracteres
 */
public record CredencialesAdminDTO(
        @NotBlank(message = "Este campo es obligatorio.")
        @Size(max = 50, message = "Máximo 50 caracteres.")
        String usuario,

        @NotEmpty(message = "Este campo es obligatorio.")
        @Size(max = 64, message = "Máximo 64 caracteres.")
        String contrasena) {
}
