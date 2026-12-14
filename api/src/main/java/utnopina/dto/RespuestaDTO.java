package utnopina.dto;

/**
 * Respuesta a una pregunta del cuestionario (hoja 3). Las puntuadas llevan {@code aranias} (1 a 5)
 * y las de tipo Sí/No llevan {@code valorSiNo}.
 *
 * @param idPregunta pregunta respondida
 * @param aranias    puntuación de 1 a 5 arañas, o {@code null}
 * @param valorSiNo  respuesta Sí ({@code true}) o No ({@code false}), o {@code null}
 */
public record RespuestaDTO(Long idPregunta, Integer aranias, Boolean valorSiNo) {
}
