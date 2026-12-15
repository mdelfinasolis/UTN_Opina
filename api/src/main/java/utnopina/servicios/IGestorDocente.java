package utnopina.servicios;

import java.util.List;
import utnopina.dto.DocenteDTO;
import utnopina.dto.FiltroCatalogoDTO;
import utnopina.dto.PaginaDTO;

/** Administración de docentes: CU26, CU27, CU28, CU29 y CU37. */
public interface IGestorDocente {

    /**
     * CU26: busca docentes por DNI, apellido (parcial, en {@code texto}) y estado, de a 10 por página.
     *
     * @param f criterios de búsqueda
     * @return la página pedida, ordenada por apellido y nombre
     */
    PaginaDTO<DocenteDTO> buscar(FiltroCatalogoDTO f);

    /**
     * CU27: registra un docente activo.
     *
     * @param d DNI, nombre y apellido
     * @throws ReglaNegocioException 400 por formato; 409 si el DNI ya está registrado
     */
    void darDeAlta(DocenteDTO d);

    /**
     * CU28: modifica nombre y apellido de un docente activo.
     *
     * @param d DNI (no se modifica), nombre y apellido nuevos
     * @throws NoEncontradoException si el docente no existe
     * @throws ReglaNegocioException 400 por formato; 422 si está inactivo
     */
    void modificar(DocenteDTO d);

    /**
     * CU29: desactiva al docente y todas sus asignaciones activas (D18). Sus opiniones se conservan.
     *
     * @param dniDocente DNI del docente
     * @throws NoEncontradoException si el docente no existe
     * @throws ReglaNegocioException 422 si ya está inactivo
     */
    void desactivar(String dniDocente);

    /**
     * CU37: reactiva al docente. Sus asignaciones anteriores siguen inactivas.
     *
     * @param dniDocente DNI del docente
     * @throws NoEncontradoException si el docente no existe
     * @throws ReglaNegocioException 422 si ya está activo
     */
    void reactivar(String dniDocente);

    /** @return los docentes activos, por apellido y nombre (D16) */
    List<DocenteDTO> listarActivos();
}
