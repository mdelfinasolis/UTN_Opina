package utnopina.persistencia.jpa;

import jakarta.persistence.EntityManager;
import utnopina.dominio.Administrador;
import utnopina.persistencia.dao.AdministradorDAO;

import java.util.Optional;

/**
 * Implementación JPA de {@link AdministradorDAO}.
 */
public class AdministradorDAOJPA extends GenericDAOJPA<Administrador, Long> implements AdministradorDAO {

    /**
     * Crea el DAO.
     *
     * @param em administrador de entidades
     */
    public AdministradorDAOJPA(EntityManager em) {
        super(em, Administrador.class);
    }

    @Override
    public Optional<Administrador> buscarPorNombreUsuario(String usuario) {
        return primero(em.createQuery(
                        "select a from Administrador a where a.nombreUsuario = :usuario", Administrador.class)
                .setParameter("usuario", usuario));
    }
}
