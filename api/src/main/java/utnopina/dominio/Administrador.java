package utnopina.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Administrador del sistema (tabla {@code administrador}). Se crea con una contraseña inicial
 * que debe cambiar en su primer ingreso (RF14).
 */
@Entity
@Table(name = "administrador")
public class Administrador extends Usuario {

    /** Rol del administrador en la sesión. */
    public static final String ROL = "ADMINISTRADOR";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JdbcTypeCode(SqlTypes.INTEGER)
    @Column(name = "id")
    private Long id;

    @Column(name = "nombre_usuario", length = 50, nullable = false, unique = true)
    private String nombreUsuario;

    @Column(name = "primer_ingreso", nullable = false)
    private boolean primerIngreso;

    /** Constructor requerido por JPA. */
    protected Administrador() {
    }

    /**
     * Crea un administrador con su contraseña inicial y el primer ingreso pendiente.
     *
     * @param nombreUsuario       usuario (único)
     * @param contrasenaInicialHash hash de la contraseña inicial
     */
    public Administrador(String nombreUsuario, String contrasenaInicialHash) {
        super(contrasenaInicialHash);
        this.nombreUsuario = nombreUsuario;
        this.primerIngreso = true;
    }

    /**
     * Indica si el administrador debe cambiar la contraseña inicial (CU13, alternativa 6).
     *
     * @return {@code true} si todavía no realizó el primer ingreso
     */
    public boolean requiereCambioContrasena() {
        return primerIngreso;
    }

    /**
     * Registra el cambio de la contraseña inicial y marca el primer ingreso como realizado.
     *
     * @param nuevoHash hash de la nueva contraseña
     */
    public void registrarCambioInicial(String nuevoHash) {
        cambiarContrasena(nuevoHash);
        this.primerIngreso = false;
    }

    @Override
    public String getIdentificador() {
        return nombreUsuario;
    }

    @Override
    public String getRol() {
        return ROL;
    }

    /** @return identificador interno */
    public Long getId() {
        return id;
    }

    /** @return nombre de usuario */
    public String getNombreUsuario() {
        return nombreUsuario;
    }

    /** @return {@code true} si el primer ingreso está pendiente */
    public boolean isPrimerIngreso() {
        return primerIngreso;
    }
}
