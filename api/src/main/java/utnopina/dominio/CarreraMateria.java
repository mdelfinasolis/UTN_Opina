package utnopina.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Objects;

/**
 * Clase de asociación carrera–materia: el año del plan de estudios pertenece a la relación
 * (tabla {@code carrera_materia}).
 */
@Entity
@Table(name = "carrera_materia")
public class CarreraMateria {

    /** Año mínimo del plan de estudios. */
    public static final int ANIO_MINIMO = 1;
    /** Año máximo del plan de estudios. */
    public static final int ANIO_MAXIMO = 5;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JdbcTypeCode(SqlTypes.INTEGER)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_carrera", nullable = false)
    private Carrera carrera;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_materia", nullable = false)
    private Materia materia;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "anio_plan", nullable = false)
    private int anioPlan;

    /** Constructor requerido por JPA. */
    protected CarreraMateria() {
    }

    /**
     * Asocia una materia a una carrera en un año del plan (RF31).
     *
     * @param carrera  carrera
     * @param materia  materia
     * @param anioPlan año del plan, de 1 a 5
     */
    public CarreraMateria(Carrera carrera, Materia materia, int anioPlan) {
        this.carrera = carrera;
        this.materia = materia;
        modificarAnio(anioPlan);
    }

    /**
     * Modifica el año del plan de estudios (RF32).
     *
     * @param anio año de 1 a 5
     * @throws IllegalArgumentException si el año está fuera de rango
     */
    public void modificarAnio(int anio) {
        if (anio < ANIO_MINIMO || anio > ANIO_MAXIMO) {
            throw new IllegalArgumentException("El año del plan de estudios debe estar entre 1 y 5.");
        }
        this.anioPlan = anio;
    }

    /**
     * Indica si la asociación está vigente: la carrera y la materia están activas.
     *
     * @return {@code true} si ambas están activas
     */
    public boolean estaVigente() {
        return carrera.estaActiva() && materia.estaActiva();
    }

    /** @return identificador */
    public Long getId() {
        return id;
    }

    /** @return carrera */
    public Carrera getCarrera() {
        return carrera;
    }

    /** @return materia */
    public Materia getMateria() {
        return materia;
    }

    /** @return año del plan de estudios */
    public int getAnioPlan() {
        return anioPlan;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof CarreraMateria cm && id != null && id.equals(cm.getId()));
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
