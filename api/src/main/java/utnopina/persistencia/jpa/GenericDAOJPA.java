package utnopina.persistencia.jpa;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import utnopina.dominio.EstadoRegistro;
import utnopina.persistencia.dao.GenericDAO;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Implementación JPA de las operaciones CRUD comunes, sobre un {@link EntityManager} (hoja 4).
 *
 * <p>El {@code EntityManager} que recibe es el compartido de Spring: participa de la transacción
 * activa del gestor que invoca al DAO.</p>
 *
 * @param <T>  tipo de la entidad
 * @param <ID> tipo de su clave primaria
 */
public abstract class GenericDAOJPA<T, ID> implements GenericDAO<T, ID> {

    /** Administrador de entidades JPA. */
    protected final EntityManager em;

    private final Class<T> claseEntidad;

    /**
     * Crea el DAO para una entidad.
     *
     * @param em           administrador de entidades
     * @param claseEntidad clase de la entidad
     */
    protected GenericDAOJPA(EntityManager em, Class<T> claseEntidad) {
        this.em = em;
        this.claseEntidad = claseEntidad;
    }

    @Override
    public T guardar(T entidad) {
        em.persist(entidad);
        return entidad;
    }

    @Override
    public T actualizar(T entidad) {
        return em.merge(entidad);
    }

    @Override
    public Optional<T> buscarPorId(ID id) {
        return id == null ? Optional.empty() : Optional.ofNullable(em.find(claseEntidad, id));
    }

    @Override
    public List<T> listar() {
        return em.createQuery("select e from " + claseEntidad.getSimpleName() + " e", claseEntidad)
                .getResultList();
    }

    /**
     * Devuelve el primer resultado de una consulta, si existe.
     *
     * <p>Lee la lista (de a lo sumo una fila) y no un stream: fuera de una transacción el EntityManager compartido
     * se cierra al volver de la llamada, y un stream perezoso quedaría leyendo un ResultSet cerrado.</p>
     *
     * @param consulta consulta tipada
     * @param <R>      tipo de resultado
     * @return primer resultado, o vacío
     */
    protected static <R> Optional<R> primero(TypedQuery<R> consulta) {
        return consulta.setMaxResults(1).getResultList().stream().findFirst();
    }

    /**
     * Asigna a una consulta los parámetros acumulados al armarla.
     *
     * @param consulta   consulta
     * @param parametros parámetros por nombre
     * @param <R>        tipo de resultado
     * @return la misma consulta
     */
    protected static <R> TypedQuery<R> conParametros(TypedQuery<R> consulta, Map<String, Object> parametros) {
        parametros.forEach(consulta::setParameter);
        return consulta;
    }

    /**
     * Convierte el estado de un filtro en un {@link EstadoRegistro}.
     *
     * @param estado {@code ACTIVO}, {@code INACTIVO}, {@code TODOS} o vacío
     * @return el estado a filtrar, o vacío si no se filtra por estado
     */
    protected static Optional<EstadoRegistro> estadoFiltro(String estado) {
        if (estado == null || estado.isBlank() || "TODOS".equalsIgnoreCase(estado.trim())) {
            return Optional.empty();
        }
        return Optional.of(EstadoRegistro.valueOf(estado.trim().toUpperCase(Locale.ROOT)));
    }

    /**
     * Arma el patrón {@code LIKE} para buscar un texto contenido, sin distinguir mayúsculas.
     * Escapa los comodines que pudiera traer el texto ingresado.
     *
     * @param texto texto ingresado
     * @return patrón en minúsculas, entre {@code %}
     */
    protected static String contiene(String texto) {
        String escapado = texto.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escapado + "%";
    }

    /**
     * Indica si un texto de filtro tiene contenido.
     *
     * @param texto texto ingresado
     * @return {@code true} si no es nulo ni está en blanco
     */
    protected static boolean tieneTexto(String texto) {
        return texto != null && !texto.isBlank();
    }
}
