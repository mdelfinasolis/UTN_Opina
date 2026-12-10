package utnopina.persistencia.dao;

import utnopina.dominio.AsignacionDocente;

import java.util.List;
import java.util.Optional;

/**
 * Acceso a datos de asignaciones docente-materia-carrera ({@code T = AsignacionDocente, ID = Long}).
 */
public interface AsignacionDocenteDAO extends GenericDAO<AsignacionDocente, Long> {

    /**
     * Busca la asignación activa de un docente en una materia y carrera.
     *
     * @param dniDocente docente
     * @param idCarrera  carrera
     * @param idMateria  materia
     * @return la asignación activa, o vacío
     */
    Optional<AsignacionDocente> buscarActiva(String dniDocente, Long idCarrera, Long idMateria);

    /**
     * Lista las asignaciones activas de una materia en una carrera, por apellido y nombre del docente.
     *
     * @param idCarrera carrera
     * @param idMateria materia
     * @return asignaciones activas
     */
    List<AsignacionDocente> listarActivas(Long idCarrera, Long idMateria);

    /**
     * Lista las asignaciones activas de un docente (cambio al diseño D19, para CU29).
     *
     * @param dniDocente docente
     * @return asignaciones activas del docente
     */
    List<AsignacionDocente> listarActivasPorDocente(String dniDocente);

    /**
     * Lista todas las asignaciones, activas o inactivas, de una materia en una carrera, por apellido y
     * nombre del docente (cambio al diseño D20, para la consulta histórica de CU07).
     *
     * @param idCarrera carrera
     * @param idMateria materia
     * @return asignaciones de la combinación
     */
    List<AsignacionDocente> listarPorCarreraMateria(Long idCarrera, Long idMateria);
}
