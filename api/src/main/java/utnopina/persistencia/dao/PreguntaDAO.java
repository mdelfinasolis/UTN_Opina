package utnopina.persistencia.dao;

import utnopina.dominio.Pregunta;

import java.util.List;

/**
 * Acceso a datos de las preguntas del cuestionario ({@code T = Pregunta, ID = Long}).
 */
public interface PreguntaDAO extends GenericDAO<Pregunta, Long> {

    /**
     * Lista las preguntas en el orden del cuestionario (1 a 7).
     *
     * @return preguntas ordenadas
     */
    List<Pregunta> listarOrdenadas();
}
