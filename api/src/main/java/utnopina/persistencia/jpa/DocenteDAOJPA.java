package utnopina.persistencia.jpa;

import jakarta.persistence.EntityManager;
import utnopina.dominio.Docente;
import utnopina.dominio.EstadoRegistro;
import utnopina.dto.FiltroCatalogoDTO;
import utnopina.persistencia.dao.DocenteDAO;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Implementación JPA de {@link DocenteDAO}.
 */
public class DocenteDAOJPA extends GenericDAOJPA<Docente, String> implements DocenteDAO {

    /**
     * Crea el DAO.
     *
     * @param em administrador de entidades
     */
    public DocenteDAOJPA(EntityManager em) {
        super(em, Docente.class);
    }

    @Override
    public List<Docente> listarActivos() {
        return em.createQuery("select d from Docente d where d.estado = :activo"
                        + " order by d.apellido, d.nombre, d.dni", Docente.class)
                .setParameter("activo", EstadoRegistro.ACTIVO)
                .getResultList();
    }

    @Override
    public List<Docente> buscar(FiltroCatalogoDTO f) {
        Map<String, Object> parametros = new HashMap<>();
        StringBuilder jpql = new StringBuilder("select d from Docente d where 1 = 1");
        if (tieneTexto(f.getDni())) {
            jpql.append(" and d.dni = :dni");
            parametros.put("dni", f.getDni().trim());
        }
        if (tieneTexto(f.getTexto())) {
            jpql.append(" and lower(d.apellido) like :texto escape '\\'");
            parametros.put("texto", contiene(f.getTexto()));
        }
        estadoFiltro(f.getEstado()).ifPresent(estado -> {
            jpql.append(" and d.estado = :estado");
            parametros.put("estado", estado);
        });
        jpql.append(" order by d.apellido, d.nombre, d.dni");
        return conParametros(em.createQuery(jpql.toString(), Docente.class), parametros).getResultList();
    }
}
