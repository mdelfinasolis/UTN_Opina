package utnopina.dto;

/**
 * Asignación de un docente a una materia dentro de una carrera (CU34 y CU35).
 *
 * @param id         id de la asignación; nulo en el alta
 * @param dniDocente DNI del docente
 * @param docente    "Apellido, Nombre" del docente (solo lectura)
 * @param idCarrera  id de la carrera
 * @param idMateria  id de la materia
 */
public record AsignacionDTO(Long id, String dniDocente, String docente, Long idCarrera, Long idMateria) {
}
