package utnopina.infraestructura.seguridad;

/**
 * Estrategia de hash de contraseñas (patrón Strategy, RNF02).
 * Las contraseñas nunca se guardan en texto plano: se guarda el hash con salt que produce esta estrategia.
 */
public interface HasherContrasena {

    /**
     * Calcula el hash con salt de una contraseña.
     *
     * @param contrasena contraseña en texto plano
     * @return hash a persistir
     */
    String hashear(String contrasena);

    /**
     * Verifica si una contraseña corresponde a un hash previamente calculado.
     *
     * @param contrasena contraseña en texto plano
     * @param hash       hash almacenado
     * @return {@code true} si la contraseña coincide con el hash
     */
    boolean verificar(String contrasena, String hash);
}
