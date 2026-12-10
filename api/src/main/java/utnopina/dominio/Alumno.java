package utnopina.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Alumno regular de la facultad, precargado por el administrador (tabla {@code alumno}, PK {@code legajo}).
 */
@Entity
@Table(name = "alumno")
public class Alumno extends Usuario {

    /** Rol del alumno en la sesión. */
    public static final String ROL = "ALUMNO";

    @Id
    @Column(name = "legajo")
    private Integer legajo;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "dni", length = 8, nullable = false, unique = true)
    private String dni;

    @Column(name = "nombre", length = 100, nullable = false)
    private String nombre;

    @Column(name = "apellido", length = 100, nullable = false)
    private String apellido;

    @Column(name = "correo_institucional", length = 100, nullable = false, unique = true)
    private String correoInstitucional;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", length = 8, nullable = false)
    private EstadoRegistro estado;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_cuenta", length = 20, nullable = false)
    private EstadoCuenta estadoCuenta;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "alumno_carrera",
            joinColumns = @JoinColumn(name = "legajo_alumno"),
            inverseJoinColumns = @JoinColumn(name = "id_carrera"))
    private Set<Carrera> carreras = new LinkedHashSet<>();

    /** Constructor requerido por JPA. */
    protected Alumno() {
    }

    /**
     * Crea un alumno activo con su cuenta pendiente de activación (RF16).
     *
     * @param legajo              legajo (1 a 99999)
     * @param dni                 DNI de 8 dígitos
     * @param nombre              nombre
     * @param apellido            apellido
     * @param correoInstitucional correo del dominio {@code @frsf.utn.edu.ar}
     */
    public Alumno(Integer legajo, String dni, String nombre, String apellido, String correoInstitucional) {
        super(null);
        this.legajo = legajo;
        this.dni = dni;
        this.nombre = nombre;
        this.apellido = apellido;
        this.correoInstitucional = correoInstitucional;
        this.estado = EstadoRegistro.ACTIVO;
        this.estadoCuenta = EstadoCuenta.PENDIENTE_ACTIVACION;
    }

    /**
     * Activa la cuenta registrando la contraseña definida por el alumno (CU01).
     *
     * @param contrasenaHash hash con salt de la contraseña
     */
    public void activarCuenta(String contrasenaHash) {
        cambiarContrasena(contrasenaHash);
        this.estadoCuenta = EstadoCuenta.ACTIVA;
    }

    /**
     * Indica si el alumno puede ingresar al sistema: debe estar activo y con cuenta activa (RF02).
     *
     * @return {@code true} si está habilitado
     */
    public boolean estaHabilitadoParaIngresar() {
        return estaActivo() && estadoCuenta == EstadoCuenta.ACTIVA;
    }

    /**
     * Indica si el alumno está activo.
     *
     * @return {@code true} si su estado es {@link EstadoRegistro#ACTIVO}
     */
    public boolean estaActivo() {
        return estado == EstadoRegistro.ACTIVO;
    }

    /** Baja lógica del alumno (CU17). Sus materias en curso las quita el gestor. */
    public void desactivar() {
        this.estado = EstadoRegistro.INACTIVO;
    }

    /** Reactivación del alumno (CU38). Conserva cuenta, carreras y opiniones. */
    public void reactivar() {
        this.estado = EstadoRegistro.ACTIVO;
    }

    /**
     * Asocia una carrera al alumno.
     *
     * @param c carrera a asociar
     */
    public void agregarCarrera(Carrera c) {
        carreras.add(c);
    }

    /**
     * Quita una carrera del alumno.
     *
     * @param c carrera a quitar
     */
    public void quitarCarrera(Carrera c) {
        carreras.remove(c);
    }

    /**
     * Actualiza los datos personales modificables (CU16).
     *
     * @param nombre              nuevo nombre
     * @param apellido            nuevo apellido
     * @param correoInstitucional nuevo correo institucional
     */
    public void modificarDatos(String nombre, String apellido, String correoInstitucional) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.correoInstitucional = correoInstitucional;
    }

    @Override
    public String getIdentificador() {
        return String.valueOf(legajo);
    }

    @Override
    public String getRol() {
        return ROL;
    }

    /** @return legajo del alumno */
    public Integer getLegajo() {
        return legajo;
    }

    /** @return DNI de 8 dígitos */
    public String getDni() {
        return dni;
    }

    /** @return nombre */
    public String getNombre() {
        return nombre;
    }

    /** @return apellido */
    public String getApellido() {
        return apellido;
    }

    /** @return correo institucional */
    public String getCorreoInstitucional() {
        return correoInstitucional;
    }

    /** @return estado del alumno */
    public EstadoRegistro getEstado() {
        return estado;
    }

    /** @return estado de la cuenta */
    public EstadoCuenta getEstadoCuenta() {
        return estadoCuenta;
    }

    /** @return carreras asociadas (vista de solo lectura) */
    public Set<Carrera> getCarreras() {
        return Collections.unmodifiableSet(carreras);
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Alumno a && legajo != null && legajo.equals(a.getLegajo()));
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(legajo);
    }
}
