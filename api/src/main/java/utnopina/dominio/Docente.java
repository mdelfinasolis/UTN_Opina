package utnopina.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Objects;

/**
 * Docente de la facultad (tabla {@code docente}, PK {@code dni}). No es usuario del sistema.
 */
@Entity
@Table(name = "docente")
public class Docente {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "dni", length = 8)
    private String dni;

    @Column(name = "nombre", length = 100, nullable = false)
    private String nombre;

    @Column(name = "apellido", length = 100, nullable = false)
    private String apellido;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", length = 8, nullable = false)
    private EstadoRegistro estado;

    /** Constructor requerido por JPA. */
    protected Docente() {
    }

    /**
     * Crea un docente en estado activo (RF28).
     *
     * @param dni      DNI de 8 dígitos
     * @param nombre   nombre
     * @param apellido apellido
     */
    public Docente(String dni, String nombre, String apellido) {
        this.dni = dni;
        this.nombre = nombre;
        this.apellido = apellido;
        this.estado = EstadoRegistro.ACTIVO;
    }

    /**
     * Indica si el docente está activo.
     *
     * @return {@code true} si su estado es {@link EstadoRegistro#ACTIVO}
     */
    public boolean estaActivo() {
        return estado == EstadoRegistro.ACTIVO;
    }

    /** Baja lógica del docente (CU29). */
    public void desactivar() {
        this.estado = EstadoRegistro.INACTIVO;
    }

    /** Reactivación del docente (CU37). Sus asignaciones anteriores siguen inactivas. */
    public void reactivar() {
        this.estado = EstadoRegistro.ACTIVO;
    }

    /**
     * Modifica nombre y apellido (CU28).
     *
     * @param nombre   nuevo nombre
     * @param apellido nuevo apellido
     */
    public void modificar(String nombre, String apellido) {
        this.nombre = nombre;
        this.apellido = apellido;
    }

    /**
     * Apellido y nombre con el formato de los listados ("Gómez, Laura").
     *
     * @return apellido y nombre
     */
    public String getApellidoYNombre() {
        return apellido + ", " + nombre;
    }

    /** @return DNI */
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

    /** @return estado */
    public EstadoRegistro getEstado() {
        return estado;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Docente d && dni != null && dni.equals(d.getDni()));
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(dni);
    }
}
