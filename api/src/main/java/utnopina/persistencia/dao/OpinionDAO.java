package utnopina.persistencia.dao;

import utnopina.dominio.Opinion;

import java.util.List;

/**
 * Acceso a datos de opiniones ({@code T = Opinion, ID = Long}).
 */
public interface OpinionDAO extends GenericDAO<Opinion, Long> {

    /**
     * Indica si el alumno ya opinó sobre el docente en esa materia y carrera (CU10).
     *
     * @param legajo     alumno
     * @param dniDocente docente
     * @param idCarrera  carrera
     * @param idMateria  materia
     * @return {@code true} si la opinión existe
     */
    boolean existe(Integer legajo, String dniDocente, Long idCarrera, Long idMateria);

    /**
     * Lista las opiniones de un docente en una materia y carrera, con sus respuestas (CU08).
     *
     * @param dniDocente docente
     * @param idCarrera  carrera
     * @param idMateria  materia
     * @return opiniones de la combinación
     */
    List<Opinion> listarPorCombinacion(String dniDocente, Long idCarrera, Long idMateria);

    /**
     * Cuenta las opiniones de un docente en una materia y carrera (CU07).
     *
     * @param dniDocente docente
     * @param idCarrera  carrera
     * @param idMateria  materia
     * @return cantidad de opiniones
     */
    long contarPorCombinacion(String dniDocente, Long idCarrera, Long idMateria);

    /**
     * Lista las opiniones realizadas por un alumno (CU11).
     *
     * @param legajo alumno
     * @return opiniones del alumno
     */
    List<Opinion> listarPorAlumno(Integer legajo);
}
