package utnopina.dto;

/**
 * Docente (hoja 3). En CU09 se usa para el select de docentes con asignación activa.
 *
 * @param dni      DNI de 8 dígitos
 * @param nombre   nombre
 * @param apellido apellido
 * @param estado   {@code ACTIVO} o {@code INACTIVO}
 */
public record DocenteDTO(String dni, String nombre, String apellido, String estado) {
}
