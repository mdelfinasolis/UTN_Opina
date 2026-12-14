package utnopina.infraestructura.importacion;

/** «Strategy»: lee un archivo de un formato determinado y lo convierte en un {@link ArchivoTabular}. */
public interface LectorArchivo {

    /**
     * @param contenido bytes del archivo
     * @return encabezados y filas
     * @throws ArchivoIlegibleException si el contenido no corresponde al formato
     */
    ArchivoTabular leer(byte[] contenido);
}
