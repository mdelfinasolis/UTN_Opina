package utnopina.servicios;

import java.util.List;
import utnopina.dto.AsociacionCarreraMateriaDTO;

/** Plan de estudios: CU30 y CU31. */
public interface IGestorPlanEstudio {

    /**
     * CU30: asocia una materia activa a una carrera activa en un año del plan.
     *
     * @param a carrera, materia y año (1 a 5)
     * @throws NoEncontradoException si la carrera o la materia no existen
     * @throws ReglaNegocioException 400 si falta un campo o el año está fuera de rango; 409 si ya están asociadas;
     *                               422 si la carrera o la materia están inactivas
     */
    void asociar(AsociacionCarreraMateriaDTO a);

    /**
     * CU31, paso 4: materias asociadas a una carrera activa, activas o no, por año y nombre.
     *
     * @param idCarrera id de la carrera
     * @return las asociaciones de la carrera
     * @throws NoEncontradoException si la carrera no existe
     * @throws ReglaNegocioException 422 si la carrera está inactiva o no tiene materias asociadas (alt. 4.1)
     */
    List<AsociacionCarreraMateriaDTO> listarAsociaciones(Long idCarrera);

    /**
     * CU31: modifica el año del plan de una asociación de una carrera activa.
     *
     * @param a carrera, materia y año nuevo
     * @throws NoEncontradoException si la carrera no existe o la materia no está asociada
     * @throws ReglaNegocioException 400 si el año está fuera de rango; 422 si la carrera está inactiva
     */
    void modificarAnio(AsociacionCarreraMateriaDTO a);

    /**
     * CU32 (paso 8), CU34 (paso 4) y CU35 (paso 4): materias activas de una carrera activa, por nombre (D9).
     *
     * @param idCarrera id de la carrera
     * @return las asociaciones con materia activa
     * @throws NoEncontradoException si la carrera no existe
     * @throws ReglaNegocioException 422 si la carrera está inactiva o no tiene materias activas
     */
    List<AsociacionCarreraMateriaDTO> listarMateriasActivas(Long idCarrera);
}
