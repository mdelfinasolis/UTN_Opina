package utnopina.servicios.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.assertj.core.groups.Tuple.tuple;
import static utnopina.servicios.impl.OpinionesDePrueba.a;
import static utnopina.servicios.impl.OpinionesDePrueba.cincoDeGomez;
import static utnopina.servicios.impl.OpinionesDePrueba.opinion;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import utnopina.dominio.Alumno;
import utnopina.dominio.Opinion;
import utnopina.dominio.Pregunta;
import utnopina.dominio.RespuestaPuntuada;
import utnopina.dominio.TipoPregunta;
import utnopina.dto.CaracteristicaDTO;
import utnopina.dto.ResumenSiNoDTO;
import utnopina.dto.ValoracionDTO;
import utnopina.servicios.Mensajes;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

class CalculadorValoracionTest {

    private final CalculadorValoracion calculador = new CalculadorValoracion();

    private static List<Opinion> primeras(int cantidad) {
        return new ArrayList<>(cincoDeGomez().subList(0, cantidad));
    }

    @Nested
    class MinimoDeTresOpiniones {

        @Test
        void elMinimoEsTres() {
            assertThat(CalculadorValoracion.MINIMO_OPINIONES).isEqualTo(3);
        }

        @ParameterizedTest(name = "{0} opiniones: sin scoring")
        @ValueSource(ints = {0, 1, 2})
        void conMenosDeTresNoHayScoring(int cantidad) {
            assertThat(calculador.scoringGeneral(primeras(cantidad))).isEmpty();
        }

        @ParameterizedTest(name = "{0} opiniones: CU08 informa que no alcanzan")
        @ValueSource(ints = {0, 1, 2})
        void conMenosDeTresLaValoracionSeRechazaSinCalcularNada(int cantidad) {
            ReglaNegocioException e = catchThrowableOfType(ReglaNegocioException.class,
                    () -> calculador.calcular(primeras(cantidad)));
            assertThat(e.getTipo()).isEqualTo(TipoError.REGLA);
            assertThat(e.getMessage()).isEqualTo("Aún no hay suficientes opiniones para mostrar una valoración")
                    .isEqualTo(Mensajes.VALORACION_INSUFICIENTE);
            assertThat(e.getErrores()).isEmpty();
        }

        @Test
        void sinListaNoHayScoring() {
            assertThat(calculador.scoringGeneral(null)).isEmpty();
        }

        @Test
        void conTresYaHayScoringYValoracion() {
            assertThat(calculador.scoringGeneral(primeras(3))).isPresent();
            assertThat(calculador.calcular(primeras(3)).cantidadOpiniones()).isEqualTo(3);
        }
    }

    @Nested
    class Calculo {

        /** Las 3 opiniones de Ferreyra en Bases de Datos del seed: justo el mínimo. */
        private final List<Opinion> tresDeFerreyra = List.of(
                opinion(true, a(4, 3, 3, 4, 3), true),
                opinion(true, a(3, 4, 3, 3, 4), false),
                opinion(true, a(4, 4, 3, 4, 3), true));

        @Test
        void conTresOpinionesCalculaPromediosYCantidades() {
            ValoracionDTO v = calculador.calcular(tresDeFerreyra);

            // 52 arañas en 15 respuestas = 3,466… → 3,5
            assertThat(v.scoringGeneral()).isEqualTo(3.5);
            assertThat(v.cantidadOpiniones()).isEqualTo(3);
            assertThat(v.caracteristicas()).extracting(CaracteristicaDTO::nombre).containsExactly(
                    "Claridad al explicar", "Trato y predisposición", "Dinámica de las clases",
                    "Adecuación de las explicaciones", "Nivel de exigencia");
            assertThat(v.caracteristicas()).extracting(CaracteristicaDTO::promedio)
                    .containsExactly(3.7, 3.7, 3.0, 3.7, 3.3);
            assertThat(v.caracteristicas().get(0).cantidadPorPuntuacion()).containsExactly(0, 0, 1, 2, 0);
            assertThat(v.caracteristicas().get(2).cantidadPorPuntuacion()).containsExactly(0, 0, 3, 0, 0);
            assertThat(v.preguntasSiNo()).containsExactly(
                    new ResumenSiNoDTO("¿Este docente fue profesor tuyo en esta materia?", 3, 0),
                    new ResumenSiNoDTO("¿Recomendarías cursar esta materia con este docente?", 2, 1));
        }

        @Test
        void conCincoOpinionesIncluyeLaDeQuienNoLoTuvoDeProfesor() {
            ValoracionDTO v = calculador.calcular(cincoDeGomez());

            // 103 arañas en 25 respuestas = 4,12 → 4,1 (con la opinión de quien respondió "No" en la pregunta 1)
            assertThat(v.scoringGeneral()).isEqualTo(4.1);
            assertThat(v.cantidadOpiniones()).isEqualTo(5);
            assertThat(v.caracteristicas()).extracting(CaracteristicaDTO::promedio)
                    .containsExactly(4.2, 4.4, 4.0, 4.4, 3.6);
            assertThat(v.caracteristicas()).extracting(c -> List.of(c.cantidadPorPuntuacion()[0], c.cantidadPorPuntuacion()[1],
                    c.cantidadPorPuntuacion()[2], c.cantidadPorPuntuacion()[3], c.cantidadPorPuntuacion()[4]))
                    .containsExactly(List.of(0, 0, 1, 2, 2), List.of(0, 0, 0, 3, 2), List.of(0, 0, 1, 3, 1),
                            List.of(0, 0, 0, 3, 2), List.of(0, 0, 2, 3, 0));
            assertThat(v.preguntasSiNo()).extracting(ResumenSiNoDTO::cantidadSi, ResumenSiNoDTO::cantidadNo)
                    .containsExactly(tuple(4, 1), tuple(4, 1));
            assertThat(v.docente()).isEqualTo("Gómez, Laura");
            assertThat(v.materia()).isEqualTo("Bases de Datos");
            assertThat(v.carrera()).isEqualTo("Ingeniería en Sistemas de Información");
        }

        @Test
        void elListadoYLaValoracionDanElMismoScoring() {
            assertThat(calculador.scoringGeneral(cincoDeGomez())).contains(4.1);
            assertThat(calculador.scoringGeneral(tresDeFerreyra)).contains(3.5);
        }

        @Test
        void lasPreguntasSiNoNoIntervienenEnElScoring() {
            List<Opinion> todasSi = List.of(opinion(true, a(4, 3, 3, 4, 3), true),
                    opinion(true, a(3, 4, 3, 3, 4), true), opinion(true, a(4, 4, 3, 4, 3), true));
            List<Opinion> todasNo = List.of(opinion(false, a(4, 3, 3, 4, 3), false),
                    opinion(false, a(3, 4, 3, 3, 4), false), opinion(false, a(4, 4, 3, 4, 3), false));

            assertThat(calculador.calcular(todasSi).scoringGeneral())
                    .isEqualTo(calculador.calcular(todasNo).scoringGeneral()).isEqualTo(3.5);
        }

        @Test
        void redondeaAUnDecimalConLaMitadHaciaArriba() {
            // 73 arañas en 20 respuestas = 3,65 → 3,7 (no 3,6); 17/4 = 4,25 → 4,3; 15/4 = 3,75 → 3,8; 13/4 = 3,25 → 3,3
            List<Opinion> cuatro = List.of(opinion(true, a(4, 4, 4, 4, 4), true), opinion(true, a(4, 4, 4, 4, 4), true),
                    opinion(true, a(5, 4, 3, 3, 3), true), opinion(true, a(4, 3, 3, 3, 2), true));

            ValoracionDTO v = calculador.calcular(cuatro);

            assertThat(v.scoringGeneral()).isEqualTo(3.7);
            assertThat(v.caracteristicas()).extracting(CaracteristicaDTO::promedio).containsExactly(4.3, 3.8, 3.5, 3.5, 3.3);
        }

        @Test
        void sinNombreDeCaracteristicaUsaElTextoDeLaPregunta() {
            Pregunta sinNombre = new Pregunta(2, "Texto de la pregunta",
                    TipoPregunta.PUNTUACION, null);
            List<Opinion> opiniones = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                opiniones.add(new Opinion(new Alumno(40000 + i, "4400000" + i, "N", "A", "x" + i + "@frsf.utn.edu.ar"),
                        OpinionesDePrueba.GOMEZ, OpinionesDePrueba.ISI_BASES, LocalDateTime.of(2026, 6, 1, 10, 0),
                        List.of(new RespuestaPuntuada(sinNombre, 3))));
            }

            assertThat(calculador.calcular(opiniones).caracteristicas()).extracting(CaracteristicaDTO::nombre)
                    .containsExactly("Texto de la pregunta");
        }
    }

    @Nested
    class Anonimato {

        @Test
        void laValoracionNoContieneDatosDeQuienesOpinaron() throws Exception {
            List<Opinion> opiniones = cincoDeGomez();
            String json = new ObjectMapper().writeValueAsString(calculador.calcular(opiniones));

            assertThat(json).doesNotContainIgnoringCase("legajo").doesNotContainIgnoringCase("alumno")
                    .doesNotContainIgnoringCase("correo").doesNotContainIgnoringCase("fecha");
            for (Opinion o : opiniones) {
                assertThat(json).doesNotContain(String.valueOf(o.getAlumno().getLegajo()))
                        .doesNotContain(o.getAlumno().getDni())
                        .doesNotContain(o.getAlumno().getApellido())
                        .doesNotContain(o.getAlumno().getCorreoInstitucional());
            }
        }
    }
}
