package utnopina.dto;

import java.util.List;

/**
 * Un año del plan de estudios con sus materias en orden alfabético (CU07, paso 4).
 *
 * @param anio     año del plan, de 1 a 5
 * @param materias materias de ese año
 */
public record AnioPlanDTO(int anio, List<MateriaDTO> materias) {
}
