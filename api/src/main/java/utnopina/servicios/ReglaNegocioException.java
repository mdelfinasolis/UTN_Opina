package utnopina.servicios;

import java.util.Map;

/**
 * Una regla de negocio impide completar la operación. Lleva el mensaje exacto que muestra el frontend
 * y, si corresponde, los errores por campo ("debajo de cada campo erróneo se muestra el formato requerido").
 */
public class ReglaNegocioException extends RuntimeException {

    /** Clase de rechazo; la presentación la traduce a un código HTTP. */
    public enum Tipo {
        /** Datos con formato inválido (400). */
        VALIDACION,
        /** Credenciales incorrectas (401). */
        CREDENCIALES,
        /** El usuario no está habilitado para la operación (403). */
        NO_HABILITADO,
        /** El estado actual impide la operación, por ejemplo un duplicado (409). */
        CONFLICTO,
        /** Otra regla de negocio no se cumple (422). */
        REGLA
    }

    private final Tipo tipo;
    private final transient Map<String, String> errores;

    /**
     * Crea una excepción de tipo {@link Tipo#REGLA}.
     *
     * @param mensaje mensaje para el usuario
     */
    public ReglaNegocioException(String mensaje) {
        this(Tipo.REGLA, mensaje, Map.of());
    }

    /**
     * Crea una excepción sin errores por campo.
     *
     * @param tipo    clase de rechazo
     * @param mensaje mensaje para el usuario
     */
    public ReglaNegocioException(Tipo tipo, String mensaje) {
        this(tipo, mensaje, Map.of());
    }

    /**
     * Crea una excepción con errores por campo.
     *
     * @param tipo    clase de rechazo
     * @param mensaje mensaje general para el usuario
     * @param errores mensaje por campo (nombre del campo → formato requerido)
     */
    public ReglaNegocioException(Tipo tipo, String mensaje, Map<String, String> errores) {
        super(mensaje);
        this.tipo = tipo;
        this.errores = Map.copyOf(errores);
    }

    /**
     * Error de formato en campos del formulario.
     *
     * @param errores mensaje por campo
     * @return la excepción
     */
    public static ReglaNegocioException validacion(Map<String, String> errores) {
        return new ReglaNegocioException(Tipo.VALIDACION, Mensajes.DATOS_INVALIDOS, errores);
    }

    /** @return clase de rechazo */
    public Tipo getTipo() {
        return tipo;
    }

    /** @return errores por campo (vacío si no hay) */
    public Map<String, String> getErrores() {
        return errores;
    }
}
