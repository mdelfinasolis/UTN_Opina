package utnopina.dto;

/**
 * Fila del archivo que no se registró (CU36, paso 8).
 *
 * @param numeroFila número de fila en el archivo (el encabezado es la fila 1)
 * @param motivo     motivo del rechazo
 */
public record FilaRechazadaDTO(int numeroFila, String motivo) {
}
