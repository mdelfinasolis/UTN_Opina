package utnopina.servicios;

import java.util.List;
import utnopina.dto.FiltroCatalogoDTO;
import utnopina.dto.MateriaDTO;
import utnopina.dto.PaginaDTO;

/** Administración de materias: CU22, CU23, CU24 y CU25. */
public interface IGestorMateria {

    /**
     * CU22: busca materias por nombre (parcial), carrera y estado, de a 10 por página.
     *
     * @param f criterios de búsqueda ({@code texto}, {@code idCarrera} y {@code estado})
     * @return la página pedida, ordenada por nombre, con las carreras asociadas a cada materia
     */
    PaginaDTO<MateriaDTO> buscar(FiltroCatalogoDTO f);

    /**
     * CU23: registra una materia activa.
     *
     * @param m nombre y descripción opcional
     * @throws ReglaNegocioException 400 por formato; 409 si ya hay una materia activa con ese nombre
     */
    void darDeAlta(MateriaDTO m);

    /**
     * CU24: modifica nombre y descripción de una materia activa.
     *
     * @param m id, nombre y descripción nuevos
     * @throws NoEncontradoException si la materia no existe
     * @throws ReglaNegocioException 400 por formato; 409 si otra materia activa tiene ese nombre; 422 si está inactiva
     */
    void modificar(MateriaDTO m);

    /**
     * CU25: desactiva una materia. No puede reactivarse; sus opiniones se conservan.
     *
     * @param idMateria id de la materia
     * @throws NoEncontradoException si la materia no existe
     * @throws ReglaNegocioException 422 si ya está inactiva
     */
    void desactivar(Long idMateria);

    /** @return las materias activas, por nombre (D14) */
    List<MateriaDTO> listarActivas();
}
