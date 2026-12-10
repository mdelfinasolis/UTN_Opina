package utnopina.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Objects;

/**
 * Carrera de la facultad (tabla {@code carrera}). Una carrera desactivada no puede reactivarse (RF22).
 */
@Entity
@Table(name = "carrera")
public class Carrera {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JdbcTypeCode(SqlTypes.INTEGER)
    @Column(name = "id")
    private Long id;

    @Column(name = "nombre", length = 150, nullable = false)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", length = 8, nullable = false)
    private EstadoRegistro estado;

    /** Constructor requerido por JPA. */
    protected Carrera() {
    }

    /**
     * Crea una carrera en estado activo (RF20).
     *
     * @param nombre nombre de la carrera
     */
    public Carrera(String nombre) {
        this.nombre = nombre;
        this.estado = EstadoRegistro.ACTIVO;
    }

    /**
     * Indica si la carrera está activa.
     *
     * @return {@code true} si su estado es {@link EstadoRegistro#ACTIVO}
     */
    public boolean estaActiva() {
        return estado == EstadoRegistro.ACTIVO;
    }

    /** Baja lógica de la carrera (CU21). */
    public void desactivar() {
        this.estado = EstadoRegistro.INACTIVO;
    }

    /**
     * Modifica el nombre de la carrera (CU20).
     *
     * @param nombre nuevo nombre
     */
    public void modificarNombre(String nombre) {
        this.nombre = nombre;
    }

    /** @return identificador */
    public Long getId() {
        return id;
    }

    /** @return nombre */
    public String getNombre() {
        return nombre;
    }

    /** @return estado */
    public EstadoRegistro getEstado() {
        return estado;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Carrera c && id != null && id.equals(c.getId()));
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
