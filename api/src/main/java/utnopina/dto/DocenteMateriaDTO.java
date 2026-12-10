package utnopina.dto;

/**
 * Docente asociado a una materia dentro de una carrera, con su scoring general (CU07, paso 6).
 * No incluye datos de los alumnos que opinaron (RNF01).
 *
 * <p>Con menos de 3 opiniones (RNF15), {@code opinionesSuficientes} es {@code false},
 * {@code scoringGeneral} es {@code null} y {@code cantidadOpiniones} es 0: el número exacto
 * no se informa (decisión 25).</p>
 *
 * @param dniDocente           DNI del docente
 * @param apellidoYNombre      "Apellido, Nombre"
 * @param activo               {@code false} si el docente está inactivo (leyenda "Inactivo")
 * @param scoringGeneral       promedio de las respuestas puntuadas, con un decimal, o {@code null}
 * @param cantidadOpiniones    cantidad de opiniones, o 0 si no son suficientes
 * @param opinionesSuficientes {@code true} si hay al menos 3 opiniones
 */
public record DocenteMateriaDTO(String dniDocente, String apellidoYNombre, boolean activo, Double scoringGeneral,
                                int cantidadOpiniones, boolean opinionesSuficientes) {
}
