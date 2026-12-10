package utnopina.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Datos de ingreso del alumno (CU02). El legajo se recibe como número, así "01000" equivale a 1000.
 *
 * @param legajo     legajo, entero de 1 a 99999
 * @param contrasena contraseña, máximo 64 caracteres
 */
public record CredencialesAlumnoDTO(
        @NotNull(message = "Este campo es obligatorio.")
        @Min(value = 1, message = "Ingresá un número entero de 1 a 99999.")
        @Max(value = 99999, message = "Ingresá un número entero de 1 a 99999.")
        Integer legajo,

        @NotEmpty(message = "Este campo es obligatorio.")
        @Size(max = 64, message = "Máximo 64 caracteres.")
        String contrasena) {
}
