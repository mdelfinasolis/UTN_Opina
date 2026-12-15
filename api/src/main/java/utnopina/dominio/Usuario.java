package utnopina.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import utnopina.infraestructura.seguridad.HasherContrasena;

/**
 * Actor abstracto que generaliza a {@link Alumno} y {@link Administrador} (hoja 2 del diagrama de clases).
 *
 * <p>El DER no tiene una tabla {@code usuario}: cada subclase guarda su propio {@code contrasena_hash},
 * por eso se mapea como {@link MappedSuperclass}.</p>
 */
@MappedSuperclass
public abstract class Usuario {

    @Column(name = "contrasena_hash", length = 255)
    private String contrasenaHash;

    /** Constructor requerido por JPA. */
    protected Usuario() {
    }

    /**
     * Crea un usuario con un hash de contraseña inicial.
     *
     * @param contrasenaHash hash con salt de la contraseña, o {@code null} si todavía no tiene
     */
    protected Usuario(String contrasenaHash) {
        this.contrasenaHash = contrasenaHash;
    }

    /**
     * Verifica si la contraseña ingresada coincide con la registrada.
     *
     * @param contrasena contraseña en texto plano
     * @param hasher     estrategia de hash con la que se generó el hash
     * @return {@code true} si tiene contraseña registrada y coincide
     */
    public boolean verificarContrasena(String contrasena, HasherContrasena hasher) {
        return contrasenaHash != null && contrasena != null && hasher.verificar(contrasena, contrasenaHash);
    }

    /**
     * Reemplaza la contraseña por una nueva, ya hasheada.
     *
     * @param nuevoHash hash con salt de la nueva contraseña
     */
    public void cambiarContrasena(String nuevoHash) {
        this.contrasenaHash = nuevoHash;
    }

    /**
     * Devuelve el hash de la contraseña.
     *
     * @return hash con salt, o {@code null} si no tiene contraseña
     */
    public String getContrasenaHash() {
        return contrasenaHash;
    }

    /**
     * Identificador del usuario para la sesión.
     *
     * @return legajo del alumno o nombre de usuario del administrador
     */
    public abstract String getIdentificador();

    /**
     * Rol del usuario para el control de acceso.
     *
     * @return {@code "ALUMNO"} o {@code "ADMINISTRADOR"}
     */
    public abstract String getRol();
}
