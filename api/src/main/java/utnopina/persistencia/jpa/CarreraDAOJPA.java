package utnopina.persistencia.jpa;

import jakarta.persistence.EntityManager;
import utnopina.dominio.Carrera;
import utnopina.dominio.EstadoRegistro;
import utnopina.dto.FiltroCatalogoDTO;
import utnopina.persistencia.dao.CarreraDAO;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Implementación JPA de {@link CarreraDAO}. El orden alfabético lo resuelve la collation ICU {@code es-AR}.
 */
public class CarreraDAOJPA extends GenericDAOJPA<Carrera, Long> implements CarreraDAO {

    /**
     * Crea el DAO.
     *
     * @param em administrador de entidades
     */
    public CarreraDAOJPA(EntityManager em) {
        super(em, Carrera.class);
    }

    @Override
    public Optional<Carrera> buscarActivaPorNombre(String nombre) {
        return primero(em.createQuery("select c from Carrera c where c.estado = :activo"
                        + " and lower(trim(c.nombre)) = lower(trim(:nombre))", Carrera.class)
                .setParameter("activo", EstadoRegistro.ACTIVO)
                .setParameter("nombre", nombre));
    }

    @Override
    public List<Carrera> listarActivas() {
        return em.createQuery("select c from Carrera c where c.estado = :activo order by c.nombre, c.id",
                        Carrera.class)
                .setParameter("activo", EstadoRegistro.ACTIVO)
                .getResultList();
    }

    /**
     * Lista todas las carreras en orden alfabético.
     *
     * @return todas las carreras
     */
    @Override
    public List<Carrera> listar() {
        return em.createQuery("select c from Carrera c order by c.nombre, c.id", Carrera.class).getResultList();
    }

    @Override
    public List<Carrera> buscar(FiltroCatalogoDTO f) {
        Map<String, Object> parametros = new HashMap<>();
        StringBuilder jpql = new StringBuilder("select c from Carrera c where 1 = 1");
        if (tieneTexto(f.getTexto())) {
            jpql.append(" and lower(c.nombre) like :texto escape '\\'");
            parametros.put("texto", contiene(f.getTexto()));
        }
        estadoFiltro(f.getEstado()).ifPresent(estado -> {
            jpql.append(" and c.estado = :estado");
            parametros.put("estado", estado);
        });
        jpql.append(" order by c.nombre, c.id");
        return conParametros(em.createQuery(jpql.toString(), Carrera.class), parametros).getResultList();
    }
}
