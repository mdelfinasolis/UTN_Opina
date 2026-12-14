package utnopina.dto;

/**
 * Asociación de una materia a una carrera con su año del plan de estudios (CU30 y CU31).
 *
 * <p>{@code materia} y {@code materiaActiva} son de solo lectura (D8).</p>
 *
 * @param idCarrera     id de la carrera
 * @param idMateria     id de la materia
 * @param anioPlan      año del plan de estudios, de 1 a 5
 * @param materia       nombre de la materia
 * @param materiaActiva si la materia está activa
 */
public record AsociacionCarreraMateriaDTO(Long idCarrera, Long idMateria, int anioPlan, String materia,
                                          boolean materiaActiva) {
}
