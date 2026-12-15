package utnopina.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Respuesta a una pregunta puntuada de 1 a 5 arañas (columna {@code valor_aranias}).
 */
@Entity
@DiscriminatorValue("PUNTUACION")
public class RespuestaPuntuada extends Respuesta {

    /** Puntuación mínima. */
    public static final int MINIMO = 1;
    /** Puntuación máxima. */
    public static final int MAXIMO = 5;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "valor_aranias")
    private Integer aranias;

    /** Constructor requerido por JPA. */
    protected RespuestaPuntuada() {
    }

    /**
     * Crea una respuesta puntuada.
     *
     * @param pregunta pregunta de tipo {@link TipoPregunta#PUNTUACION}
     * @param aranias  puntuación de 1 a 5
     * @throws IllegalArgumentException si la puntuación está fuera de rango
     */
    public RespuestaPuntuada(Pregunta pregunta, int aranias) {
        super(pregunta);
        this.aranias = validar(aranias);
    }

    private static int validar(int aranias) {
        if (aranias < MINIMO || aranias > MAXIMO) {
            throw new IllegalArgumentException("La puntuación debe estar entre 1 y 5 arañas.");
        }
        return aranias;
    }

    @Override
    public String getValorTexto() {
        return String.valueOf(aranias);
    }

    @Override
    void copiarValorDe(Respuesta otra) {
        if (!(otra instanceof RespuestaPuntuada p)) {
            throw new IllegalArgumentException("La respuesta debe ser una puntuación de 1 a 5 arañas.");
        }
        this.aranias = validar(p.getAranias());
    }

    /** @return puntuación de 1 a 5 */
    public int getAranias() {
        return aranias;
    }
}
