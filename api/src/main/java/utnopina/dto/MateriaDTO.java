package utnopina.dto;

import java.util.List;

/**
 * Materia (hoja 3).
 *
 * @param id          identificador
 * @param nombre      nombre de la materia
 * @param descripcion descripción, si la tiene
 * @param carreras    carreras a las que está asociada (en el plan de una carrera queda vacía: ya se conoce la carrera)
 * @param estado      {@code ACTIVO} o {@code INACTIVO}; las inactivas se muestran con la leyenda "Inactiva"
 */
public record MateriaDTO(Long id, String nombre, String descripcion, List<String> carreras, String estado) {
}
