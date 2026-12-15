package utnopina.servicios;

import java.util.List;
import utnopina.dto.CarreraDTO;
import utnopina.dto.DocenteMateriaDTO;
import utnopina.dto.PlanCarreraDTO;
import utnopina.dto.ValoracionDTO;

/**
 * Consulta de materias, docentes y valoraciones por parte del alumno (CU07 y CU08).
 * Ninguna respuesta identifica a los alumnos que opinaron (RNF01).
 */
public interface IGestorConsulta {

    /**
     * CU07, paso 2: todas las carreras registradas, en orden alfabético, incluidas las inactivas.
     *
     * @return las carreras
     */
    List<CarreraDTO> listarCarreras();

    /**
     * CU07, paso 4: materias de la carrera agrupadas por año del plan, en orden alfabético, incluidas las inactivas.
     *
     * @param idCarrera carrera seleccionada
     * @return el plan de estudios
     * @throws NoEncontradoException si la carrera no existe
     * @throws ReglaNegocioException (422) si la carrera no posee materias (CU07, alt. 4)
     */
    PlanCarreraDTO consultarPlan(Long idCarrera);

    /**
     * CU07, paso 6: docentes asociados a la materia dentro de la carrera, con su scoring general.
     * Incluye a los docentes con asignación inactiva, para la consulta histórica (decisión 27).
     *
     * @param idCarrera carrera seleccionada
     * @param idMateria materia seleccionada
     * @return los docentes por apellido y nombre (vacía si no hay ninguno)
     * @throws NoEncontradoException si la carrera no existe o la materia no está asociada a ella
     */
    List<DocenteMateriaDTO> listarDocentes(Long idCarrera, Long idMateria);

    /**
     * CU08: valoración del docente en la materia y carrera.
     *
     * @param dniDocente docente seleccionado
     * @param idCarrera  carrera seleccionada
     * @param idMateria  materia seleccionada
     * @return la valoración
     * @throws NoEncontradoException si la combinación no existe o el docente no está asociado a ella
     * @throws ReglaNegocioException (422) si hay menos de 3 opiniones (RNF15)
     */
    ValoracionDTO consultarValoracion(String dniDocente, Long idCarrera, Long idMateria);
}
