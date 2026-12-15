package utnopina.persistencia.jpa;

import jakarta.persistence.EntityManager;
import utnopina.dominio.AsignacionDocente;
import utnopina.dominio.EstadoRegistro;
import utnopina.persistencia.dao.AsignacionDocenteDAO;

import java.util.List;
import java.util.Optional;

/**
 * Implementación JPA de {@link AsignacionDocenteDAO}.
 */
public class AsignacionDocenteDAOJPA extends GenericDAOJPA<AsignacionDocente, Long> implements AsignacionDocenteDAO {

    private static final String DE_COMBINACION = "select a from AsignacionDocente a join fetch a.docente d"
            + " join fetch a.carreraMateria cm join fetch cm.carrera join fetch cm.materia"
            + " where cm.carrera.id = :idCarrera and cm.materia.id = :idMateria";

    /**
     * Crea el DAO.
     *
     * @param em administrador de entidades
     */
    public AsignacionDocenteDAOJPA(EntityManager em) {
        super(em, AsignacionDocente.class);
    }

    @Override
    public Optional<AsignacionDocente> buscarActiva(String dniDocente, Long idCarrera, Long idMateria) {
        return primero(em.createQuery(DE_COMBINACION + " and d.dni = :dni and a.estado = :activo",
                        AsignacionDocente.class)
                .setParameter("idCarrera", idCarrera)
                .setParameter("idMateria", idMateria)
                .setParameter("dni", dniDocente)
                .setParameter("activo", EstadoRegistro.ACTIVO));
    }

    @Override
    public List<AsignacionDocente> listarActivas(Long idCarrera, Long idMateria) {
        return em.createQuery(DE_COMBINACION + " and a.estado = :activo order by d.apellido, d.nombre, d.dni",
                        AsignacionDocente.class)
                .setParameter("idCarrera", idCarrera)
                .setParameter("idMateria", idMateria)
                .setParameter("activo", EstadoRegistro.ACTIVO)
                .getResultList();
    }

    @Override
    public List<AsignacionDocente> listarActivasPorDocente(String dniDocente) {
        return em.createQuery("select a from AsignacionDocente a"
                        + " where a.docente.dni = :dni and a.estado = :activo", AsignacionDocente.class)
                .setParameter("dni", dniDocente)
                .setParameter("activo", EstadoRegistro.ACTIVO)
                .getResultList();
    }

    @Override
    public List<AsignacionDocente> listarPorCarreraMateria(Long idCarrera, Long idMateria) {
        return em.createQuery(DE_COMBINACION + " order by d.apellido, d.nombre, d.dni, a.fechaAlta",
                        AsignacionDocente.class)
                .setParameter("idCarrera", idCarrera)
                .setParameter("idMateria", idMateria)
                .getResultList();
    }
}
