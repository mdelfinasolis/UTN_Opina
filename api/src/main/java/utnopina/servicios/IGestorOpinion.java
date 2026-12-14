package utnopina.servicios;

import java.util.List;
import utnopina.dto.CarreraDTO;
import utnopina.dto.DocenteDTO;
import utnopina.dto.MateriaEnCursoDTO;
import utnopina.dto.OpinionDTO;
import utnopina.dto.OpinionPropiaDTO;

/**
 * Opiniones del alumno: registrar (CU09), verificar una opinión existente (CU10),
 * consultar las propias (CU11) y modificarlas (CU12).
 */
public interface IGestorOpinion {

    /**
     * CU09, paso 2: materias que el alumno cursa, con carrera y materia activas, por carrera y por nombre.
     *
     * @param legajo alumno de la sesión
     * @return las materias en curso (vacía: "No tenés materias en curso para opinar")
     */
    List<MateriaEnCursoDTO> listarMateriasEnCurso(Integer legajo);

    /**
     * CU09, paso 5: docentes activos con asignación activa en la materia y carrera, por apellido.
     *
     * @param idCarrera carrera
     * @param idMateria materia
     * @return los docentes (vacía: "No hay docentes disponibles para opinar en esta materia")
     */
    List<DocenteDTO> listarDocentesParaOpinar(Long idCarrera, Long idMateria);

    /**
     * CU10: indica si el alumno ya opinó sobre el docente en la materia y carrera.
     *
     * @param legajo     alumno
     * @param dniDocente docente
     * @param idCarrera  carrera
     * @param idMateria  materia
     * @return {@code true} si la opinión ya existe
     */
    boolean verificarOpinionExistente(Integer legajo, String dniDocente, Long idCarrera, Long idMateria);

    /**
     * CU09: registra la opinión, asociada internamente al alumno.
     *
     * @param legajo alumno de la sesión
     * @param o      docente, materia, carrera y las 7 respuestas
     * @throws ReglaNegocioException 400 si falta alguna respuesta ("Esta pregunta es obligatoria"), 409 si ya
     *                               existe la opinión (CU10) o 422 si la materia no está en curso o el docente no
     *                               tiene una asignación activa
     */
    void registrarOpinion(Integer legajo, OpinionDTO o);

    /**
     * CU11: opiniones del alumno en una carrera, por año del plan, materia y docente.
     *
     * @param legajo    alumno de la sesión
     * @param idCarrera carrera seleccionada
     * @return las opiniones, cada una indicando si puede modificarse
     */
    List<OpinionPropiaDTO> consultarOpinionesPropias(Integer legajo, Long idCarrera);

    /**
     * CU12: reemplaza las respuestas de una opinión propia.
     *
     * @param legajo alumno de la sesión
     * @param o      {@code idOpinion} y las 7 respuestas nuevas
     * @throws NoEncontradoException si la opinión no existe o es de otro alumno
     * @throws ReglaNegocioException 400 si falta alguna respuesta o 422 si la opinión ya no puede modificarse
     */
    void modificarOpinion(Integer legajo, OpinionDTO o);

    /**
     * CU11, paso 2: carreras en las que el alumno tiene opiniones, en orden alfabético.
     *
     * @param legajo alumno de la sesión
     * @return las carreras (vacía: "Todavía no realizaste opiniones")
     */
    List<CarreraDTO> listarCarrerasConOpiniones(Integer legajo);
}
