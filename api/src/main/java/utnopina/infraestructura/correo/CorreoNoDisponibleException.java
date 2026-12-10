package utnopina.infraestructura.correo;

/**
 * El Servicio de correo institucional no está disponible (flujo de excepción de CU01 y CU03).
 * Se traduce a HTTP 503 con el mensaje "No fue posible enviar el correo. Intentá nuevamente más tarde".
 */
public class CorreoNoDisponibleException extends RuntimeException {

    /**
     * Crea la excepción.
     *
     * @param causa error del cliente de correo
     */
    public CorreoNoDisponibleException(Throwable causa) {
        super("Servicio de correo institucional no disponible", causa);
    }
}
