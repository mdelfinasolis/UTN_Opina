package utnopina.persistencia.jpa;

import jakarta.persistence.EntityManager;
import utnopina.dominio.Opinion;
import utnopina.persistencia.dao.OpinionDAO;

import java.util.List;

/**
 * Implementación JPA de {@link OpinionDAO}.
 */
public class OpinionDAOJPA extends GenericDAOJPA<Opinion, Long> implements OpinionDAO {

    private static final String COMBINACION = " o.docente.dni = :dni and o.carreraMateria.carrera.id = :idCarrera"
            + " and o.carreraMateria.materia.id = :idMateria";

    /**
     * Crea el DAO.
     *
     * @param em administrador de entidades
     */
    public OpinionDAOJPA(EntityManager em) {
        super(em, Opinion.class);
    }

    @Override
    public boolean existe(Integer legajo, String dniDocente, Long idCarrera, Long idMateria) {
        return em.createQuery("select count(o) from Opinion o where o.alumno.legajo = :legajo and" + COMBINACION,
                        Long.class)
                .setParameter("legajo", legajo)
                .setParameter("dni", dniDocente)
                .setParameter("idCarrera", idCarrera)
                .setParameter("idMateria", idMateria)
                .getSingleResult() > 0;
    }

    @Override
    public List<Opinion> listarPorCombinacion(String dniDocente, Long idCarrera, Long idMateria) {
        return em.createQuery("select distinct o from Opinion o join fetch o.docente"
                        + " join fetch o.carreraMateria cmf join fetch cmf.carrera join fetch cmf.materia"
                        + " left join fetch o.respuestas r left join fetch r.pregunta where" + COMBINACION
                        + " order by o.id", Opinion.class)
                .setParameter("dni", dniDocente)
                .setParameter("idCarrera", idCarrera)
                .setParameter("idMateria", idMateria)
                .getResultList();
    }

    @Override
    public long contarPorCombinacion(String dniDocente, Long idCarrera, Long idMateria) {
        return em.createQuery("select count(o) from Opinion o where" + COMBINACION, Long.class)
                .setParameter("dni", dniDocente)
                .setParameter("idCarrera", idCarrera)
                .setParameter("idMateria", idMateria)
                .getSingleResult();
    }

    @Override
    public List<Opinion> listarPorAlumno(Integer legajo) {
        return em.createQuery("select distinct o from Opinion o join fetch o.docente"
                        + " join fetch o.carreraMateria cm join fetch cm.carrera join fetch cm.materia"
                        + " left join fetch o.respuestas r left join fetch r.pregunta"
                        + " where o.alumno.legajo = :legajo", Opinion.class)
                .setParameter("legajo", legajo)
                .getResultList();
    }
}
