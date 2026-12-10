package utnopina.persistencia.dao;

import utnopina.dominio.MateriaEnCurso;

import java.util.List;

/**
 * Acceso a datos de materias en curso ({@code T = MateriaEnCurso, ID = Long}).
 * Es la única entidad con borrado físico.
 */
public interface MateriaEnCursoDAO extends GenericDAO<MateriaEnCurso, Long> {

    /**
     * Lista las materias en curso de un alumno, por carrera y materia.
     *
     * @param legajo alumno
     * @return materias en curso
     */
    List<MateriaEnCurso> listarPorAlumno(Integer legajo);

    /**
     * Indica si una materia de una carrera ya figura en curso para el alumno.
     *
     * @param legajo           alumno
     * @param idCarreraMateria asociación carrera-materia
     * @return {@code true} si ya está en curso
     */
    boolean existe(Integer legajo, Long idCarreraMateria);

    /**
     * Elimina físicamente una materia en curso (CU33).
     *
     * @param m materia en curso
     */
    void eliminar(MateriaEnCurso m);

    /**
     * Elimina las materias en curso del alumno en una carrera (CU16, al quitar la carrera).
     *
     * @param legajo    alumno
     * @param idCarrera carrera quitada
     */
    void eliminarPorAlumnoYCarrera(Integer legajo, Long idCarrera);

    /**
     * Elimina todas las materias en curso del alumno (CU17, al desactivarlo).
     *
     * @param legajo alumno
     */
    void eliminarPorAlumno(Integer legajo);
}
