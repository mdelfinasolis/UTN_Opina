package utnopina.dominio;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.time.LocalDateTime;

/**
 * Token seguro del enlace para restablecer la contraseña (CU03).
 */
@Entity
@DiscriminatorValue(EnlaceRecuperacion.TIPO)
public class EnlaceRecuperacion extends TokenUnSoloUso {

    /** Valor de la columna {@code tipo}. */
    public static final String TIPO = "ENLACE_RECUPERACION";

    /** Constructor requerido por JPA. */
    protected EnlaceRecuperacion() {
    }

    /**
     * Emite un enlace de recuperación.
     *
     * @param alumno       alumno que solicita restablecer la contraseña
     * @param token        token seguro (64 caracteres hexadecimales)
     * @param fechaEmision fecha y hora de emisión
     */
    public EnlaceRecuperacion(Alumno alumno, String token, LocalDateTime fechaEmision) {
        super(alumno, token, fechaEmision);
    }
}
