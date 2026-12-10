package utnopina.dto;

/**
 * Cantidad de respuestas "Sí" y "No" de una pregunta de ese tipo (CU08, paso 3).
 *
 * @param pregunta   texto de la pregunta
 * @param cantidadSi respuestas "Sí"
 * @param cantidadNo respuestas "No"
 */
public record ResumenSiNoDTO(String pregunta, int cantidadSi, int cantidadNo) {
}
