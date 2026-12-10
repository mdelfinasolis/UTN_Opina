package utnopina.dto;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Respuesta de error de la API.
 *
 * @param estado  código HTTP
 * @param mensaje mensaje para mostrar al usuario
 * @param errores mensaje por campo con el formato requerido (vacío si el error no es de un campo)
 * @param fecha   momento del error
 */
public record ErrorDTO(int estado, String mensaje, Map<String, String> errores, LocalDateTime fecha) {
}
