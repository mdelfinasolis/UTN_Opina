package utnopina.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.DiscriminatorFormula;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Respuesta a una pregunta del cuestionario (tabla {@code respuesta}).
 *
 * <p>Las dos subclases comparten la tabla. Como el DER no tiene columna discriminadora, el tipo se
 * deduce de qué valor está cargado: la restricción del DER garantiza que exactamente uno de
 * {@code valor_aranias} y {@code valor_si_no} es no nulo.</p>
 */
@Entity
@Table(name = "respuesta")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorFormula(value = "CASE WHEN valor_si_no IS NULL THEN 'PUNTUACION' ELSE 'SI_NO' END",
        discriminatorType = DiscriminatorType.STRING)
public abstract class Respuesta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JdbcTypeCode(SqlTypes.INTEGER)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_opinion", nullable = false)
    private Opinion opinion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_pregunta", nullable = false)
    private Pregunta pregunta;

    /** Constructor requerido por JPA. */
    protected Respuesta() {
    }

    /**
     * Crea una respuesta para una pregunta.
     *
     * @param pregunta pregunta respondida
     */
    protected Respuesta(Pregunta pregunta) {
        this.pregunta = pregunta;
    }

    /**
     * Valor de la respuesta como texto ("Sí", "No" o "4").
     *
     * @return valor legible
     */
    public abstract String getValorTexto();

    /**
     * Copia el valor de otra respuesta del mismo tipo (usado al modificar una opinión, CU12).
     *
     * @param otra respuesta con el nuevo valor
     */
    abstract void copiarValorDe(Respuesta otra);

    /**
     * Vincula la respuesta con su opinión.
     *
     * @param opinion opinión a la que pertenece
     */
    void asignarOpinion(Opinion opinion) {
        this.opinion = opinion;
    }

    /** @return identificador */
    public Long getId() {
        return id;
    }

    /** @return opinión a la que pertenece */
    public Opinion getOpinion() {
        return opinion;
    }

    /** @return pregunta respondida */
    public Pregunta getPregunta() {
        return pregunta;
    }
}
