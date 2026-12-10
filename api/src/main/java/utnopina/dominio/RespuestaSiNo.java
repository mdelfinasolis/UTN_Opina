package utnopina.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/**
 * Respuesta a una pregunta de tipo Sí/No (columna {@code valor_si_no}).
 */
@Entity
@DiscriminatorValue("SI_NO")
public class RespuestaSiNo extends Respuesta {

    @Column(name = "valor_si_no")
    private Boolean valor;

    /** Constructor requerido por JPA. */
    protected RespuestaSiNo() {
    }

    /**
     * Crea una respuesta Sí/No.
     *
     * @param pregunta pregunta de tipo {@link TipoPregunta#SI_NO}
     * @param valor    {@code true} para "Sí", {@code false} para "No"
     */
    public RespuestaSiNo(Pregunta pregunta, boolean valor) {
        super(pregunta);
        this.valor = valor;
    }

    @Override
    public String getValorTexto() {
        return Boolean.TRUE.equals(valor) ? "Sí" : "No";
    }

    @Override
    void copiarValorDe(Respuesta otra) {
        if (!(otra instanceof RespuestaSiNo s)) {
            throw new IllegalArgumentException("La respuesta debe ser Sí o No.");
        }
        this.valor = s.isValor();
    }

    /** @return {@code true} si la respuesta es "Sí" */
    public boolean isValor() {
        return Boolean.TRUE.equals(valor);
    }
}
