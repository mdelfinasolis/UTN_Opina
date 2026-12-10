package utnopina.persistencia.jpa;

import jakarta.persistence.EntityManager;
import utnopina.dominio.CarreraMateria;
import utnopina.persistencia.dao.CarreraMateriaDAO;

import java.util.List;
import java.util.Optional;

/**
 * Implementación JPA de {@link CarreraMateriaDAO}.
 */
public class CarreraMateriaDAOJPA extends GenericDAOJPA<CarreraMateria, Long> implements CarreraMateriaDAO {

    /**
     * Crea el DAO.
     *
     * @param em administrador de entidades
     */
    public CarreraMateriaDAOJPA(EntityManager em) {
        super(em, CarreraMateria.class);
    }

    @Override
    public Optional<CarreraMateria> buscar(Long idCarrera, Long idMateria) {
        return primero(em.createQuery("select cm from CarreraMateria cm join fetch cm.carrera join fetch cm.materia"
                        + " where cm.carrera.id = :idCarrera and cm.materia.id = :idMateria", CarreraMateria.class)
                .setParameter("idCarrera", idCarrera)
                .setParameter("idMateria", idMateria));
    }

    @Override
    public List<CarreraMateria> listarPorCarrera(Long idCarrera) {
        return em.createQuery("select cm from CarreraMateria cm join fetch cm.carrera join fetch cm.materia m"
                        + " where cm.carrera.id = :idCarrera order by cm.anioPlan, m.nombre, m.id", CarreraMateria.class)
                .setParameter("idCarrera", idCarrera)
                .getResultList();
    }
}
