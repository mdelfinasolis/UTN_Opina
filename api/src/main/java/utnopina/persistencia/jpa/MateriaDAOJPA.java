package utnopina.persistencia.jpa;

import jakarta.persistence.EntityManager;
import utnopina.dominio.EstadoRegistro;
import utnopina.dominio.Materia;
import utnopina.dto.FiltroCatalogoDTO;
import utnopina.persistencia.dao.MateriaDAO;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Implementación JPA de {@link MateriaDAO}.
 */
public class MateriaDAOJPA extends GenericDAOJPA<Materia, Long> implements MateriaDAO {

    /**
     * Crea el DAO.
     *
     * @param em administrador de entidades
     */
    public MateriaDAOJPA(EntityManager em) {
        super(em, Materia.class);
    }

    @Override
    public Optional<Materia> buscarActivaPorNombre(String nombre) {
        return primero(em.createQuery("select m from Materia m where m.estado = :activo"
                        + " and lower(trim(m.nombre)) = lower(trim(:nombre))", Materia.class)
                .setParameter("activo", EstadoRegistro.ACTIVO)
                .setParameter("nombre", nombre));
    }

    @Override
    public List<Materia> buscar(FiltroCatalogoDTO f) {
        Map<String, Object> parametros = new HashMap<>();
        StringBuilder jpql = new StringBuilder("select m from Materia m where 1 = 1");
        if (tieneTexto(f.getTexto())) {
            jpql.append(" and lower(m.nombre) like :texto escape '\\'");
            parametros.put("texto", contiene(f.getTexto()));
        }
        if (f.getIdCarrera() != null) {
            jpql.append(" and exists (select cm.id from CarreraMateria cm"
                    + " where cm.materia = m and cm.carrera.id = :idCarrera)");
            parametros.put("idCarrera", f.getIdCarrera());
        }
        estadoFiltro(f.getEstado()).ifPresent(estado -> {
            jpql.append(" and m.estado = :estado");
            parametros.put("estado", estado);
        });
        jpql.append(" order by m.nombre, m.id");
        return conParametros(em.createQuery(jpql.toString(), Materia.class), parametros).getResultList();
    }

    @Override
    public List<Materia> listarActivas() {
        return em.createQuery("select m from Materia m where m.estado = :activo order by m.nombre, m.id",
                        Materia.class)
                .setParameter("activo", EstadoRegistro.ACTIVO)
                .getResultList();
    }
}
