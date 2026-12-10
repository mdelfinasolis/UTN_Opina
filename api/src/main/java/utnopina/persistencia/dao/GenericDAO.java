package utnopina.persistencia.dao;

import java.util.List;
import java.util.Optional;

/**
 * Operaciones CRUD comunes a todas las entidades (patrón DAO, hoja 4).
 *
 * @param <T>  tipo de la entidad
 * @param <ID> tipo de su clave primaria
 */
public interface GenericDAO<T, ID> {

    /**
     * Persiste una entidad nueva.
     *
     * @param entidad entidad a guardar
     * @return la entidad guardada (con su clave generada)
     */
    T guardar(T entidad);

    /**
     * Actualiza una entidad existente.
     *
     * @param entidad entidad modificada
     * @return la entidad administrada
     */
    T actualizar(T entidad);

    /**
     * Busca una entidad por su clave primaria.
     *
     * @param id clave primaria
     * @return la entidad, o vacío si no existe
     */
    Optional<T> buscarPorId(ID id);

    /**
     * Lista todas las entidades.
     *
     * @return todas las entidades
     */
    List<T> listar();
}
