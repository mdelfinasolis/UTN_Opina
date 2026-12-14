package utnopina.dto;

import java.util.List;

/**
 * Opinión enviada por el alumno (hoja 3): alta en CU09 o modificación en CU12.
 * No lleva el legajo: el autor es siempre el alumno de la sesión.
 *
 * @param idOpinion  opinión a modificar (solo en CU12)
 * @param dniDocente docente valorado
 * @param idMateria  materia
 * @param idCarrera  carrera
 * @param respuestas las 7 respuestas del cuestionario
 */
public record OpinionDTO(Long idOpinion, String dniDocente, Long idMateria, Long idCarrera,
                         List<RespuestaDTO> respuestas) {
}
