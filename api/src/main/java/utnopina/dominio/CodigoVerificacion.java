package utnopina.dominio;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.time.LocalDateTime;

/**
 * Código numérico de 6 dígitos que se envía al correo institucional durante el registro (CU01).
 */
@Entity
@DiscriminatorValue(CodigoVerificacion.TIPO)
public class CodigoVerificacion extends TokenUnSoloUso {

    /** Valor de la columna {@code tipo}. */
    public static final String TIPO = "CODIGO_VERIFICACION";

    /** Cantidad de dígitos del código. */
    public static final int DIGITOS = 6;

    /** Constructor requerido por JPA. */
    protected CodigoVerificacion() {
    }

    /**
     * Emite un código de verificación.
     *
     * @param alumno       alumno que se registra
     * @param codigo       código de 6 dígitos
     * @param fechaEmision fecha y hora de emisión
     */
    public CodigoVerificacion(Alumno alumno, String codigo, LocalDateTime fechaEmision) {
        super(alumno, codigo, fechaEmision);
    }
}
