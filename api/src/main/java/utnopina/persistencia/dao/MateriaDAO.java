package utnopina.persistencia.dao;

import utnopina.dominio.Materia;
import utnopina.dto.FiltroCatalogoDTO;

import java.util.List;
import java.util.Optional;

/**
 * Acceso a datos de materias ({@code T = Materia, ID = Long}).
 */
public interface MateriaDAO extends GenericDAO<Materia, Long> {

    /**
     * Busca una materia activa por nombre (sin distinguir mayúsculas ni espacios sobrantes).
     *
     * @param nombre nombre de la materia
     * @return la materia activa, o vacío
     */
    Optional<Materia> buscarActivaPorNombre(String nombre);

    /**
     * Busca todas las materias que cumplen los criterios, en orden alfabético
     * (la paginación la arma el gestor).
     *
     * @param f criterios: texto en el nombre, carrera asociada y estado
     * @return materias encontradas
     */
    List<Materia> buscar(FiltroCatalogoDTO f);

    /**
     * Lista las materias activas en orden alfabético (cambio al diseño D15, para CU30).
     *
     * @return materias activas
     */
    List<Materia> listarActivas();
}
