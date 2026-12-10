package utnopina.persistencia.dao;

import utnopina.dominio.Administrador;

import java.util.Optional;

/**
 * Acceso a datos de administradores ({@code T = Administrador, ID = Long}).
 */
public interface AdministradorDAO extends GenericDAO<Administrador, Long> {

    /**
     * Busca un administrador por su nombre de usuario.
     *
     * @param usuario nombre de usuario
     * @return el administrador, o vacío
     */
    Optional<Administrador> buscarPorNombreUsuario(String usuario);
}
