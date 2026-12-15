package utnopina.persistencia.jpa;

import jakarta.persistence.EntityManager;
import utnopina.dominio.CodigoVerificacion;
import utnopina.dominio.EnlaceRecuperacion;
import utnopina.dominio.TokenUnSoloUso;
import utnopina.persistencia.dao.TokenDAO;

import java.util.Map;
import java.util.Optional;

/**
 * Implementación JPA de {@link TokenDAO}.
 */
public class TokenDAOJPA extends GenericDAOJPA<TokenUnSoloUso, Long> implements TokenDAO {

    /** Subclase que corresponde a cada valor de la columna {@code tipo}. */
    private static final Map<String, Class<? extends TokenUnSoloUso>> SUBCLASES = Map.of(
            CodigoVerificacion.TIPO, CodigoVerificacion.class,
            EnlaceRecuperacion.TIPO, EnlaceRecuperacion.class);

    /**
     * Crea el DAO.
     *
     * @param em administrador de entidades
     */
    public TokenDAOJPA(EntityManager em) {
        super(em, TokenUnSoloUso.class);
    }

    @Override
    public Optional<TokenUnSoloUso> buscarPorValor(String valor) {
        return primero(em.createQuery("select t from TokenUnSoloUso t join fetch t.alumno where t.valor = :valor",
                        TokenUnSoloUso.class)
                .setParameter("valor", valor));
    }

    @Override
    public void invalidarVigentes(Integer legajo) {
        em.createQuery("update TokenUnSoloUso t set t.usado = true where t.alumno.legajo = :legajo and t.usado = false")
                .setParameter("legajo", legajo)
                .executeUpdate();
    }

    @Override
    public Optional<TokenUnSoloUso> buscarUltimoPorAlumno(Integer legajo, String tipo) {
        Class<? extends TokenUnSoloUso> subclase = SUBCLASES.get(tipo);
        if (subclase == null) {
            throw new IllegalArgumentException("Tipo de token desconocido: " + tipo);
        }
        return primero(em.createQuery("select t from TokenUnSoloUso t where t.alumno.legajo = :legajo"
                        + " and type(t) = :subclase order by t.fechaEmision desc, t.id desc", TokenUnSoloUso.class)
                .setParameter("legajo", legajo)
                .setParameter("subclase", subclase));
    }
}
