package utnopina.servicios;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Una regla de negocio impide completar la operación. Lleva el mensaje exacto que muestra el frontend
 * y, si corresponde, los errores por campo ("debajo de cada campo erróneo se muestra el formato requerido").
 */
public class ReglaNegocioException extends RuntimeException {

    private final TipoError tipo;
    private final transient Map<String, String> errores;

    /**
     * Crea una excepción de tipo {@link TipoError#REGLA}.
     *
     * @param mensaje mensaje para el usuario
     */
    public ReglaNegocioException(String mensaje) {
        this(TipoError.REGLA, mensaje, Map.of());
    }

    /**
     * Crea una excepción sin errores por campo.
     *
     * @param tipo    clase de rechazo
     * @param mensaje mensaje para el usuario
     */
    public ReglaNegocioException(TipoError tipo, String mensaje) {
        this(tipo, mensaje, Map.of());
    }

    /**
     * Crea una excepción con errores por campo.
     *
     * @param tipo    clase de rechazo
     * @param mensaje mensaje general para el usuario
     * @param errores mensaje por campo (nombre del campo → formato requerido)
     */
    public ReglaNegocioException(TipoError tipo, String mensaje, Map<String, String> errores) {
        super(mensaje);
        this.tipo = tipo;
        this.errores = Collections.unmodifiableMap(new LinkedHashMap<>(errores));
    }

    /**
     * Error de formato en campos del formulario.
     *
     * @param errores mensaje por campo
     * @return la excepción
     */
    public static ReglaNegocioException validacion(Map<String, String> errores) {
        return new ReglaNegocioException(TipoError.VALIDACION, Mensajes.DATOS_INVALIDOS, errores);
    }

    /** @return clase de rechazo */
    public TipoError getTipo() {
        return tipo;
    }

    /** @return errores por campo, en el orden en que se detectaron (vacío si no hay) */
    public Map<String, String> getErrores() {
        return errores;
    }
}
