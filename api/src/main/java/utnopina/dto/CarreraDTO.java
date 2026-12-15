package utnopina.dto;

/**
 * Carrera para listados y selects (hoja 3).
 *
 * @param id     identificador
 * @param nombre nombre de la carrera
 * @param estado {@code ACTIVO} o {@code INACTIVO}; las inactivas se muestran con la leyenda "Inactiva"
 */
public record CarreraDTO(Long id, String nombre, String estado) {
}
