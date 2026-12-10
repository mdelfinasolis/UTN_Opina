package utnopina.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/**
 * Contraseña nueva y su confirmación (CU01, CU03, CU06 y CU13). La contraseña actual solo se usa en CU06.
 * El formato de RF02 lo controla el gestor con {@code ValidadorContrasena}.
 *
 * @param contrasenaActual contraseña actual (solo CU06), máximo 64 caracteres
 * @param nuevaContrasena  contraseña nueva
 * @param confirmacion     confirmación de la contraseña nueva
 */
public record CambioContrasenaDTO(
        @NotEmpty(groups = CambioContrasenaDTO.ConContrasenaActual.class, message = "Este campo es obligatorio.")
        @Size(max = 64, message = "Máximo 64 caracteres.")
        String contrasenaActual,

        @NotEmpty(message = "Este campo es obligatorio.")
        String nuevaContrasena,

        @NotEmpty(message = "Este campo es obligatorio.")
        String confirmacion) {

    /** Grupo de validación de CU06: la contraseña actual es obligatoria. */
    public interface ConContrasenaActual {
    }
}
