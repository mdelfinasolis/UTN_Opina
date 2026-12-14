package utnopina.infraestructura.importacion;

/** El archivo no se pudo leer como CSV o como Excel (.xlsx). */
public class ArchivoIlegibleException extends RuntimeException {

    /**
     * @param causa error del lector
     */
    public ArchivoIlegibleException(Throwable causa) {
        super("No se pudo leer el archivo.", causa);
    }
}
