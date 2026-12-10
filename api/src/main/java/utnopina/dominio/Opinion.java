package utnopina.dominio;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Opinión de un alumno sobre un docente en una materia y carrera (tabla {@code opinion}).
 *
 * <p>Queda asociada internamente a su autor (RNF01), pero las vistas públicas nunca lo exponen.
 * Hay una sola opinión por alumno + docente + carrera-materia (RF11).</p>
 */
@Entity
@Table(name = "opinion")
public class Opinion {

    /** Cantidad de preguntas del cuestionario (RF10). */
    public static final int CANTIDAD_PREGUNTAS = 7;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JdbcTypeCode(SqlTypes.INTEGER)
    @Column(name = "id")
    private Long id;

    /** Autor de la opinión: uso interno, nunca se expone en las vistas públicas. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "legajo_alumno", nullable = false)
    private Alumno alumno;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dni_docente", nullable = false)
    private Docente docente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_carrera_materia", nullable = false)
    private CarreraMateria carreraMateria;

    @Column(name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro;

    @Column(name = "fecha_modificacion")
    private LocalDateTime fechaModificacion;

    @OneToMany(mappedBy = "opinion", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Respuesta> respuestas = new ArrayList<>();

    /** Constructor requerido por JPA. */
    protected Opinion() {
    }

    /**
     * Registra una opinión con sus respuestas (CU09).
     *
     * @param alumno         autor
     * @param docente        docente evaluado
     * @param carreraMateria materia dentro de la carrera
     * @param fechaRegistro  fecha y hora de registro
     * @param respuestas     respuestas del cuestionario
     */
    public Opinion(Alumno alumno, Docente docente, CarreraMateria carreraMateria,
                   LocalDateTime fechaRegistro, List<Respuesta> respuestas) {
        this.alumno = alumno;
        this.docente = docente;
        this.carreraMateria = carreraMateria;
        this.fechaRegistro = fechaRegistro;
        respuestas.forEach(this::agregarRespuesta);
    }

    private void agregarRespuesta(Respuesta r) {
        r.asignarOpinion(this);
        respuestas.add(r);
    }

    /**
     * Reemplaza los valores de las respuestas por los nuevos (CU12). Se actualiza cada respuesta en su
     * lugar, buscándola por pregunta, para respetar {@code UNIQUE(id_opinion, id_pregunta)}.
     *
     * @param nuevas respuestas con los nuevos valores, una por pregunta
     * @throws IllegalArgumentException si alguna pregunta no pertenece a la opinión o cambia de tipo
     */
    public void actualizarRespuestas(List<Respuesta> nuevas) {
        Map<Long, Respuesta> porPregunta = respuestas.stream()
                .collect(Collectors.toMap(r -> r.getPregunta().getId(), Function.identity()));
        for (Respuesta nueva : nuevas) {
            Respuesta existente = porPregunta.get(nueva.getPregunta().getId());
            if (existente == null) {
                agregarRespuesta(nueva);
            } else {
                existente.copiarValorDe(nueva);
            }
        }
        this.fechaModificacion = LocalDateTime.now();
    }

    /**
     * Puntuaciones de las preguntas de 1 a 5 arañas: son las que intervienen en el scoring (RF09).
     *
     * @return lista de puntuaciones
     */
    public List<Integer> getPuntuaciones() {
        return respuestas.stream()
                .filter(RespuestaPuntuada.class::isInstance)
                .map(r -> ((RespuestaPuntuada) r).getAranias())
                .toList();
    }

    /**
     * Indica si la opinión tiene respondidas las 7 preguntas, sin repetir ninguna.
     *
     * @return {@code true} si está completa
     */
    public boolean estaCompleta() {
        long distintas = respuestas.stream().map(r -> r.getPregunta().getId()).distinct().count();
        return respuestas.size() == CANTIDAD_PREGUNTAS && distintas == CANTIDAD_PREGUNTAS;
    }

    /** @return identificador */
    public Long getId() {
        return id;
    }

    /** @return autor (solo uso interno) */
    public Alumno getAlumno() {
        return alumno;
    }

    /** @return docente evaluado */
    public Docente getDocente() {
        return docente;
    }

    /** @return materia dentro de la carrera */
    public CarreraMateria getCarreraMateria() {
        return carreraMateria;
    }

    /** @return fecha y hora de registro */
    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    /** @return fecha y hora de la última modificación, o {@code null} */
    public LocalDateTime getFechaModificacion() {
        return fechaModificacion;
    }

    /** @return respuestas (vista de solo lectura) */
    public List<Respuesta> getRespuestas() {
        return Collections.unmodifiableList(respuestas);
    }
}
