package utnopina.dto;

/**
 * Materia que un alumno se encuentra cursando en una carrera (hoja 3; CU09 y CU32 a CU33).
 *
 * @param id        identificador de la materia en curso
 * @param legajo    legajo del alumno
 * @param idCarrera carrera
 * @param carrera   nombre de la carrera
 * @param idMateria materia
 * @param materia   nombre de la materia
 */
public record MateriaEnCursoDTO(Long id, Integer legajo, Long idCarrera, String carrera, Long idMateria,
                                String materia) {
}
