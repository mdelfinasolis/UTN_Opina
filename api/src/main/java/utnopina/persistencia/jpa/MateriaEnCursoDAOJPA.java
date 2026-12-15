package utnopina.persistencia.jpa;

import jakarta.persistence.EntityManager;
import utnopina.dominio.MateriaEnCurso;
import utnopina.persistencia.dao.MateriaEnCursoDAO;

import java.util.List;

/**
 * Implementación JPA de {@link MateriaEnCursoDAO}. Las bajas son físicas.
 */
public class MateriaEnCursoDAOJPA extends GenericDAOJPA<MateriaEnCurso, Long> implements MateriaEnCursoDAO {

    /**
     * Crea el DAO.
     *
     * @param em administrador de entidades
     */
    public MateriaEnCursoDAOJPA(EntityManager em) {
        super(em, MateriaEnCurso.class);
    }

    @Override
    public List<MateriaEnCurso> listarPorAlumno(Integer legajo) {
        return em.createQuery("select m from MateriaEnCurso m join fetch m.carreraMateria cm"
                        + " join fetch cm.carrera c join fetch cm.materia ma"
                        + " where m.alumno.legajo = :legajo order by c.nombre, ma.nombre, m.id", MateriaEnCurso.class)
                .setParameter("legajo", legajo)
                .getResultList();
    }

    @Override
    public boolean existe(Integer legajo, Long idCarreraMateria) {
        return em.createQuery("select count(m) from MateriaEnCurso m"
                        + " where m.alumno.legajo = :legajo and m.carreraMateria.id = :idCm", Long.class)
                .setParameter("legajo", legajo)
                .setParameter("idCm", idCarreraMateria)
                .getSingleResult() > 0;
    }

    @Override
    public void eliminar(MateriaEnCurso m) {
        em.remove(em.contains(m) ? m : em.merge(m));
    }

    @Override
    public void eliminarPorAlumnoYCarrera(Integer legajo, Long idCarrera) {
        em.createQuery("delete from MateriaEnCurso m where m.alumno.legajo = :legajo and m.carreraMateria.id in"
                        + " (select cm.id from CarreraMateria cm where cm.carrera.id = :idCarrera)")
                .setParameter("legajo", legajo)
                .setParameter("idCarrera", idCarrera)
                .executeUpdate();
    }

    @Override
    public void eliminarPorAlumno(Integer legajo) {
        em.createQuery("delete from MateriaEnCurso m where m.alumno.legajo = :legajo")
                .setParameter("legajo", legajo)
                .executeUpdate();
    }
}
