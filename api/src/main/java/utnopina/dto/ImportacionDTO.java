package utnopina.dto;

import utnopina.infraestructura.importacion.TipoImportacion;

/**
 * Pedido de importación (CU36).
 *
 * @param tipo          tipo de datos del archivo
 * @param nombreArchivo nombre original, con extensión .csv o .xlsx
 * @param contenido     bytes del archivo
 */
public record ImportacionDTO(TipoImportacion tipo, String nombreArchivo, byte[] contenido) {
}
