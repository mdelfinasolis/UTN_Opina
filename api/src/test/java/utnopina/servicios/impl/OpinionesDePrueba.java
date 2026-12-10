package utnopina.servicios.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import utnopina.dominio.Alumno;
import utnopina.dominio.Carrera;
import utnopina.dominio.CarreraMateria;
import utnopina.dominio.Docente;
import utnopina.dominio.Materia;
import utnopina.dominio.Opinion;
import utnopina.dominio.Pregunta;
import utnopina.dominio.Respuesta;
import utnopina.dominio.RespuestaPuntuada;
import utnopina.dominio.RespuestaSiNo;
import utnopina.dominio.TipoPregunta;

/** Datos de prueba para el cálculo de valoraciones: el cuestionario de 7 preguntas y opiniones armadas a mano. */
final class OpinionesDePrueba {

    static final Pregunta P1 = new Pregunta(1, "¿Este docente fue profesor tuyo en esta materia?", TipoPregunta.SI_NO, null);
    static final Pregunta P2 = new Pregunta(2, "¿Cómo calificarías la claridad…?", TipoPregunta.PUNTUACION, "Claridad al explicar");
    static final Pregunta P3 = new Pregunta(3, "¿Cómo calificarías el trato…?", TipoPregunta.PUNTUACION, "Trato y predisposición");
    static final Pregunta P4 = new Pregunta(4, "¿Cómo calificarías la dinámica…?", TipoPregunta.PUNTUACION, "Dinámica de las clases");
    static final Pregunta P5 = new Pregunta(5, "¿Cómo calificarías la adecuación de las explicaciones…?", TipoPregunta.PUNTUACION,
            "Adecuación de las explicaciones");
    static final Pregunta P6 = new Pregunta(6, "¿Cómo calificarías la adecuación del nivel de exigencia…?", TipoPregunta.PUNTUACION,
            "Nivel de exigencia");
    static final Pregunta P7 = new Pregunta(7, "¿Recomendarías cursar esta materia con este docente?", TipoPregunta.SI_NO, null);

    static final Carrera ISI = new Carrera("Ingeniería en Sistemas de Información");
    static final Materia BASES = new Materia("Bases de Datos", "Modelo relacional, SQL…");
    static final CarreraMateria ISI_BASES = new CarreraMateria(ISI, BASES, 3);
    static final Docente GOMEZ = new Docente("27456123", "Laura", "Gómez");

    private static int legajo = 30000;

    private OpinionesDePrueba() {
    }

    /**
     * Opinión de un alumno distinto cada vez sobre Gómez en Bases de Datos (ISI).
     *
     * @param fueProfesor respuesta a la pregunta 1
     * @param aranias     respuestas de las preguntas 2 a 6
     * @param recomienda  respuesta a la pregunta 7
     * @return la opinión
     */
    static Opinion opinion(boolean fueProfesor, int[] aranias, boolean recomienda) {
        return opinion(GOMEZ, ISI_BASES, fueProfesor, aranias, recomienda);
    }

    static Opinion opinion(Docente docente, CarreraMateria cm, boolean fueProfesor, int[] aranias, boolean recomienda) {
        int l = ++legajo;
        Alumno autor = new Alumno(l, String.format("4%07d", l), "Nombre" + l, "Apellido" + l, "a" + l + "@frsf.utn.edu.ar");
        List<Respuesta> respuestas = new ArrayList<>();
        respuestas.add(new RespuestaSiNo(P1, fueProfesor));
        Pregunta[] puntuadas = {P2, P3, P4, P5, P6};
        for (int i = 0; i < puntuadas.length; i++) {
            respuestas.add(new RespuestaPuntuada(puntuadas[i], aranias[i]));
        }
        respuestas.add(new RespuestaSiNo(P7, recomienda));
        return new Opinion(autor, docente, cm, LocalDateTime.of(2026, 6, 1, 10, 0), respuestas);
    }

    static int[] a(int... valores) {
        return valores;
    }

    /** @return las 5 opiniones de Gómez en Bases de Datos del seed (scoring 4,1) */
    static List<Opinion> cincoDeGomez() {
        return List.of(
                opinion(true, a(5, 4, 4, 5, 4), true),
                opinion(true, a(4, 5, 4, 4, 3), true),
                opinion(false, a(3, 4, 3, 4, 3), true),
                opinion(true, a(5, 5, 4, 5, 4), true),
                opinion(true, a(4, 4, 5, 4, 4), false));
    }
}
