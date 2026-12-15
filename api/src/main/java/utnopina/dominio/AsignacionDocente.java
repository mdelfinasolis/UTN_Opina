package utnopina.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;

/**
 * Asignación de un docente a una materia dentro de una carrera (tabla {@code asignacion_docente}).
 * Una asignación desactivada no puede reactivarse: si el docente vuelve a dictar la materia
 * se registra una nueva (RF36).
 */
@Entity
@Table(name = "asignacion_docente")
public class AsignacionDocente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JdbcTypeCode(SqlTypes.INTEGER)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dni_docente", nullable = false)
    private Docente docente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_carrera_materia", nullable = false)
    private CarreraMateria carreraMateria;

    @Column(name = "fecha_alta", nullable = false)
    private LocalDate fechaAlta;

    @Column(name = "fecha_baja")
    private LocalDate fechaBaja;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", length = 8, nullable = false)
    private EstadoRegistro estado;

    /** Constructor requerido por JPA. */
    protected AsignacionDocente() {
    }

    /**
     * Registra una asignación activa (RF35).
     *
     * @param docente        docente asignado
     * @param carreraMateria materia dentro de la carrera
     * @param fechaAlta      fecha de alta
     */
    public AsignacionDocente(Docente docente, CarreraMateria carreraMateria, LocalDate fechaAlta) {
        this.docente = docente;
        this.carreraMateria = carreraMateria;
        this.fechaAlta = fechaAlta;
        this.estado = EstadoRegistro.ACTIVO;
    }

    /**
     * Indica si la asignación está activa.
     *
     * @return {@code true} si su estado es {@link EstadoRegistro#ACTIVO}
     */
    public boolean estaActiva() {
        return estado == EstadoRegistro.ACTIVO;
    }

    /** Desactiva la asignación registrando la fecha de baja de hoy (RF36). */
    public void desactivar() {
        desactivar(LocalDate.now());
    }

    /**
     * Desactiva la asignación con una fecha de baja dada (RF36). Los gestores pasan la fecha del reloj de la
     * aplicación, así las pruebas no dependen del día en que corren.
     *
     * @param fecha fecha de baja
     */
    public void desactivar(LocalDate fecha) {
        this.estado = EstadoRegistro.INACTIVO;
        this.fechaBaja = fecha;
    }

    /** @return identificador */
    public Long getId() {
        return id;
    }

    /** @return docente */
    public Docente getDocente() {
        return docente;
    }

    /** @return materia dentro de la carrera */
    public CarreraMateria getCarreraMateria() {
        return carreraMateria;
    }

    /** @return fecha de alta */
    public LocalDate getFechaAlta() {
        return fechaAlta;
    }

    /** @return fecha de baja, o {@code null} si está activa */
    public LocalDate getFechaBaja() {
        return fechaBaja;
    }

    /** @return estado */
    public EstadoRegistro getEstado() {
        return estado;
    }
}
