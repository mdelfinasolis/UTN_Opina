package utnopina.servicios;

import java.util.List;
import utnopina.dto.CarreraDTO;
import utnopina.dto.FiltroCatalogoDTO;
import utnopina.dto.PaginaDTO;

/** Administración de carreras: CU18, CU19, CU20 y CU21. */
public interface IGestorCarrera {

    /**
     * CU18: busca carreras por nombre (parcial) y estado, de a 10 por página.
     *
     * @param f criterios de búsqueda ({@code texto} y {@code estado})
     * @return la página pedida, ordenada por nombre
     */
    PaginaDTO<CarreraDTO> buscar(FiltroCatalogoDTO f);

    /**
     * CU19: registra una carrera activa.
     *
     * @param c nombre de la carrera
     * @throws ReglaNegocioException 400 por formato; 409 si ya hay una carrera activa con ese nombre
     */
    void darDeAlta(CarreraDTO c);

    /**
     * CU20: modifica el nombre de una carrera activa.
     *
     * @param c id y nombre nuevo
     * @throws NoEncontradoException si la carrera no existe
     * @throws ReglaNegocioException 400 por formato; 409 si otra carrera activa tiene ese nombre; 422 si está inactiva
     */
    void modificar(CarreraDTO c);

    /**
     * CU21: desactiva una carrera. No puede reactivarse; sus opiniones se conservan.
     *
     * @param idCarrera id de la carrera
     * @throws NoEncontradoException si la carrera no existe
     * @throws ReglaNegocioException 422 si ya está inactiva
     */
    void desactivar(Long idCarrera);

    /** @return las carreras activas, por nombre (D13) */
    List<CarreraDTO> listarActivas();

    /** @return todas las carreras, por nombre (D13) */
    List<CarreraDTO> listarTodas();
}
