package utnopina.dto;

import java.util.List;

/**
 * Resumen de una importación (CU36, paso 8).
 *
 * @param filasRegistradas cantidad de filas registradas
 * @param filasRechazadas  filas rechazadas, con su número y motivo, en el orden del archivo
 */
public record ResultadoImportacionDTO(int filasRegistradas, List<FilaRechazadaDTO> filasRechazadas) {
}
