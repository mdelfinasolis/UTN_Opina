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
 * Materia, que puede compartirse entre varias carreras (tabla {@code materia}).
 * Una materia desactivada no puede reactivarse (RF26).
 */
@Entity
@Table(name = "materia")
public class Materia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JdbcTypeCode(SqlTypes.INTEGER)
    @Column(name = "id")
    private Long id;

    @Column(name = "nombre", length = 150, nullable = false)
    private String nombre;

    @Column(name = "descripcion", length = 500)
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", length = 8, nullable = false)
    private EstadoRegistro estado;

    /** Constructor requerido por JPA. */
    protected Materia() {
    }

    /**
     * Crea una materia en estado activo (RF24).
     *
     * @param nombre      nombre de la materia
     * @param descripcion descripción opcional (puede ser {@code null})
     */
    public Materia(String nombre, String descripcion) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.estado = EstadoRegistro.ACTIVO;
    }

    /**
     * Indica si la materia está activa.
     *
     * @return {@code true} si su estado es {@link EstadoRegistro#ACTIVO}
     */
    public boolean estaActiva() {
        return estado == EstadoRegistro.ACTIVO;
    }

    /** Baja lógica de la materia (CU25). */
    public void desactivar() {
        this.estado = EstadoRegistro.INACTIVO;
    }

    /**
     * Modifica el nombre y la descripción (CU24).
     *
     * @param nombre      nuevo nombre
     * @param descripcion nueva descripción (puede ser {@code null})
     */
    public void modificar(String nombre, String descripcion) {
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    /** @return identificador */
    public Long getId() {
        return id;
    }

    /** @return nombre */
    public String getNombre() {
        return nombre;
    }

    /** @return descripción, o {@code null} si no tiene */
    public String getDescripcion() {
        return descripcion;
    }

    /** @return estado */
    public EstadoRegistro getEstado() {
        return estado;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Materia m && id != null && id.equals(m.getId()));
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
