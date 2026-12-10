package utnopina.persistencia.dao;

import utnopina.dominio.Docente;
import utnopina.dto.FiltroCatalogoDTO;

import java.util.List;

/**
 * Acceso a datos de docentes ({@code T = Docente, ID = String (dni)}).
 */
public interface DocenteDAO extends GenericDAO<Docente, String> {

    /**
     * Lista los docentes activos ordenados por apellido y nombre.
     *
     * @return docentes activos
     */
    List<Docente> listarActivos();

    /**
     * Busca todos los docentes que cumplen los criterios, ordenados por apellido y nombre
     * (la paginación la arma el gestor).
     *
     * @param f criterios: DNI, texto en el apellido y estado
     * @return docentes encontrados
     */
    List<Docente> buscar(FiltroCatalogoDTO f);
}
