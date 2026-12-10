package utnopina.persistencia.jpa;

import jakarta.persistence.EntityManager;
import utnopina.dominio.Pregunta;
import utnopina.persistencia.dao.PreguntaDAO;

import java.util.List;

/**
 * Implementación JPA de {@link PreguntaDAO}.
 */
public class PreguntaDAOJPA extends GenericDAOJPA<Pregunta, Long> implements PreguntaDAO {

    /**
     * Crea el DAO.
     *
     * @param em administrador de entidades
     */
    public PreguntaDAOJPA(EntityManager em) {
        super(em, Pregunta.class);
    }

    @Override
    public List<Pregunta> listarOrdenadas() {
        return em.createQuery("select p from Pregunta p order by p.orden", Pregunta.class).getResultList();
    }
}
