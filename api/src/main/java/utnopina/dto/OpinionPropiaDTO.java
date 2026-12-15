package utnopina.dto;

import java.util.List;

/**
 * Opinión del propio alumno con su contexto (hoja 3; CU11).
 *
 * @param idOpinion   identificador
 * @param docente     "Apellido, Nombre" del docente
 * @param materia     nombre de la materia
 * @param carrera     nombre de la carrera
 * @param anioPlan    año del plan de estudios de la materia en esa carrera
 * @param respuestas  respuestas registradas, en el orden del cuestionario
 * @param modificable {@code true} si la carrera, la materia y el docente están activos y el docente tiene
 *                    una asignación activa en esa materia y carrera (se muestra "Modificar")
 */
public record OpinionPropiaDTO(Long idOpinion, String docente, String materia, String carrera, int anioPlan,
                               List<RespuestaDTO> respuestas, boolean modificable) {
}
