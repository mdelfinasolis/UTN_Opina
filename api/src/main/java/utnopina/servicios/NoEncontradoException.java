package utnopina.servicios;

/**
 * El registro pedido no existe (o no está disponible para quien lo pide). Se traduce a HTTP 404.
 */
public class NoEncontradoException extends RuntimeException {

    /**
     * Crea la excepción.
     *
     * @param mensaje mensaje para el usuario
     */
    public NoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
