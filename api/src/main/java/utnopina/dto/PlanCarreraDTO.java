package utnopina.dto;

import java.util.List;

/**
 * Plan de estudios de una carrera: sus materias agrupadas por año (CU07, paso 4). Solo incluye
 * los años que tienen materias.
 *
 * @param carrera carrera consultada
 * @param anios   años del plan, de menor a mayor
 */
public record PlanCarreraDTO(CarreraDTO carrera, List<AnioPlanDTO> anios) {
}
