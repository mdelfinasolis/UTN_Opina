package utnopina.dto;

import java.util.List;

/**
 * Valoración de un docente en una materia y carrera (CU08). Solo se arma con 3 opiniones o más (RNF15)
 * y contiene únicamente datos agregados: ningún dato permite identificar a quienes opinaron (RNF01).
 *
 * @param docente           "Apellido, Nombre" del docente
 * @param materia           nombre de la materia
 * @param carrera           nombre de la carrera
 * @param scoringGeneral    promedio de todas las respuestas puntuadas, con un decimal
 * @param cantidadOpiniones cantidad de opiniones consideradas
 * @param caracteristicas   resultado de cada característica puntuada, en el orden del cuestionario
 * @param preguntasSiNo     resultado de cada pregunta Sí/No, en el orden del cuestionario
 */
public record ValoracionDTO(String docente, String materia, String carrera, Double scoringGeneral,
                            int cantidadOpiniones, List<CaracteristicaDTO> caracteristicas,
                            List<ResumenSiNoDTO> preguntasSiNo) {
}
