package utnopina.dto;

import java.util.List;

/**
 * Datos de solo lectura del perfil del alumno (CU05).
 *
 * @param nombre              nombre
 * @param apellido            apellido
 * @param dni                 DNI
 * @param legajo              legajo
 * @param correoInstitucional correo institucional
 * @param carreras            carreras asociadas, en orden alfabético; las inactivas llevan "(Inactiva)"
 */
public record PerfilAlumnoDTO(String nombre, String apellido, String dni, Integer legajo,
                              String correoInstitucional, List<String> carreras) {
}
