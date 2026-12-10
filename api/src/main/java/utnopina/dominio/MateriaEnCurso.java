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

import java.time.LocalDate;

/**
 * Materia que un alumno cursa actualmente dentro de una de sus carreras (tabla {@code materia_en_curso}).
 * Es la única entidad con borrado físico.
 */
@Entity
@Table(name = "materia_en_curso")
public class MateriaEnCurso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JdbcTypeCode(SqlTypes.INTEGER)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "legajo_alumno", nullable = false)
    private Alumno alumno;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_carrera_materia", nullable = false)
    private CarreraMateria carreraMateria;

    @Column(name = "fecha_registro", nullable = false)
    private LocalDate fechaRegistro;

    /** Constructor requerido por JPA. */
    protected MateriaEnCurso() {
    }

    /**
     * Registra una materia en curso (RF33).
     *
     * @param alumno         alumno que la cursa
     * @param carreraMateria materia dentro de una carrera del alumno
     * @param fechaRegistro  fecha de registro
     */
    public MateriaEnCurso(Alumno alumno, CarreraMateria carreraMateria, LocalDate fechaRegistro) {
        this.alumno = alumno;
        this.carreraMateria = carreraMateria;
        this.fechaRegistro = fechaRegistro;
    }

    /** @return identificador */
    public Long getId() {
        return id;
    }

    /** @return alumno */
    public Alumno getAlumno() {
        return alumno;
    }

    /** @return materia dentro de la carrera */
    public CarreraMateria getCarreraMateria() {
        return carreraMateria;
    }

    /** @return fecha de registro */
    public LocalDate getFechaRegistro() {
        return fechaRegistro;
    }
}
