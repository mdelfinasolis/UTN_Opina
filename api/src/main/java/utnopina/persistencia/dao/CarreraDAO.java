package utnopina.persistencia.dao;

import utnopina.dominio.Carrera;
import utnopina.dto.FiltroCatalogoDTO;

import java.util.List;
import java.util.Optional;

/**
 * Acceso a datos de carreras ({@code T = Carrera, ID = Long}).
 */
public interface CarreraDAO extends GenericDAO<Carrera, Long> {

    /**
     * Busca una carrera activa por nombre (sin distinguir mayúsculas ni espacios sobrantes).
     *
     * @param nombre nombre de la carrera
     * @return la carrera activa, o vacío
     */
    Optional<Carrera> buscarActivaPorNombre(String nombre);

    /**
     * Lista las carreras activas en orden alfabético.
     *
     * @return carreras activas
     */
    List<Carrera> listarActivas();

    /**
     * Busca todas las carreras que cumplen los criterios, en orden alfabético
     * (la paginación la arma el gestor).
     *
     * @param f criterios: texto en el nombre y estado
     * @return carreras encontradas
     */
    List<Carrera> buscar(FiltroCatalogoDTO f);
}
