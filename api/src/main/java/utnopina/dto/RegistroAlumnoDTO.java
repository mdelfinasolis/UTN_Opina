package utnopina.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos con los que el alumno pide registrarse (CU01, paso 2).
 *
 * @param legajo              legajo, entero de 1 a 99999
 * @param dni                 DNI, 8 dígitos
 * @param correoInstitucional correo del dominio @frsf.utn.edu.ar, máximo 100 caracteres
 */
public record RegistroAlumnoDTO(
        @NotNull(message = "Este campo es obligatorio.")
        @Min(value = 1, message = "Ingresá un número entero de 1 a 99999.")
        @Max(value = 99999, message = "Ingresá un número entero de 1 a 99999.")
        Integer legajo,

        @NotBlank(message = "Este campo es obligatorio.")
        @Pattern(regexp = Formatos.DNI, message = "Ingresá 8 dígitos, sin puntos.")
        String dni,

        @NotBlank(message = "Este campo es obligatorio.")
        @Size(max = 100, message = "Ingresá un correo del dominio @frsf.utn.edu.ar (máximo 100 caracteres).")
        @Pattern(regexp = Formatos.CORREO_INSTITUCIONAL, flags = Pattern.Flag.CASE_INSENSITIVE,
                message = "Ingresá un correo del dominio @frsf.utn.edu.ar (máximo 100 caracteres).")
        String correoInstitucional) {
}
