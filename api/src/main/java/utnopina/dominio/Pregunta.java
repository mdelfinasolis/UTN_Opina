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

/**
 * Pregunta del cuestionario de opinión (tabla {@code pregunta}). Se precargan las 7 preguntas de RF10.
 */
@Entity
@Table(name = "pregunta")
public class Pregunta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JdbcTypeCode(SqlTypes.INTEGER)
    @Column(name = "id")
    private Long id;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "orden", nullable = false, unique = true)
    private int orden;

    @Column(name = "texto", length = 255, nullable = false)
    private String texto;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", length = 10, nullable = false)
    private TipoPregunta tipo;

    @Column(name = "caracteristica", length = 60)
    private String caracteristica;

    /** Constructor requerido por JPA. */
    protected Pregunta() {
    }

    /**
     * Crea una pregunta del cuestionario.
     *
     * @param orden          posición (1 a 7)
     * @param texto          texto de la pregunta
     * @param tipo           tipo de respuesta
     * @param caracteristica característica evaluada (solo preguntas puntuadas)
     */
    public Pregunta(int orden, String texto, TipoPregunta tipo, String caracteristica) {
        this.orden = orden;
        this.texto = texto;
        this.tipo = tipo;
        this.caracteristica = caracteristica;
    }

    /** @return identificador */
    public Long getId() {
        return id;
    }

    /** @return posición en el cuestionario */
    public int getOrden() {
        return orden;
    }

    /** @return texto de la pregunta */
    public String getTexto() {
        return texto;
    }

    /** @return tipo de respuesta */
    public TipoPregunta getTipo() {
        return tipo;
    }

    /** @return característica evaluada, o {@code null} en las preguntas Sí/No */
    public String getCaracteristica() {
        return caracteristica;
    }
}
