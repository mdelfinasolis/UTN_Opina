package utnopina.persistencia.dao;

import utnopina.dominio.CarreraMateria;

import java.util.List;
import java.util.Optional;

/**
 * Acceso a datos de las asociaciones carrera-materia ({@code T = CarreraMateria, ID = Long}).
 */
public interface CarreraMateriaDAO extends GenericDAO<CarreraMateria, Long> {

    /**
     * Busca la asociación de una materia con una carrera.
     *
     * @param idCarrera carrera
     * @param idMateria materia
     * @return la asociación, o vacío
     */
    Optional<CarreraMateria> buscar(Long idCarrera, Long idMateria);

    /**
     * Lista las materias asociadas a una carrera, por año del plan y nombre de la materia.
     *
     * @param idCarrera carrera
     * @return asociaciones de la carrera
     */
    List<CarreraMateria> listarPorCarrera(Long idCarrera);
}
