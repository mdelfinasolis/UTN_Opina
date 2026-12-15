package utnopina.servicios.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import org.springframework.stereotype.Component;
import utnopina.dominio.CarreraMateria;
import utnopina.dominio.Opinion;
import utnopina.dominio.Pregunta;
import utnopina.dominio.Respuesta;
import utnopina.dominio.RespuestaPuntuada;
import utnopina.dominio.RespuestaSiNo;
import utnopina.dominio.TipoPregunta;
import utnopina.dto.CaracteristicaDTO;
import utnopina.dto.ResumenSiNoDTO;
import utnopina.dto.ValoracionDTO;
import utnopina.servicios.Mensajes;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

/**
 * Calcula la valoración de un docente en una materia y carrera a partir de sus opiniones (CU07 y CU08).
 *
 * <ul>
 *   <li>El scoring general es el promedio de <b>todas</b> las respuestas puntuadas de 1 a 5 arañas;
 *       las preguntas Sí/No no intervienen (CU08, observaciones).</li>
 *   <li>Se consideran todas las opiniones, aunque el alumno haya respondido que el docente no fue su profesor.</li>
 *   <li>Solo hay resultado con {@value #MINIMO_OPINIONES} opiniones o más (RNF15): con menos no se
 *       calcula nada, para que no pueda deducirse quién opinó.</li>
 *   <li>Los promedios se redondean a un decimal, con la mitad hacia arriba (3,65 → 3,7).</li>
 * </ul>
 *
 * <p>El resultado contiene solo datos agregados: nunca el legajo ni otro dato del alumno (RNF01).</p>
 */
@Component
public class CalculadorValoracion {

    /** Mínimo de opiniones para mostrar el scoring y la valoración (RNF15). */
    public static final int MINIMO_OPINIONES = 3;

    /**
     * Arma la valoración completa (CU08, paso 3).
     *
     * @param opiniones opiniones de una misma combinación docente-materia-carrera
     * @return la valoración
     * @throws ReglaNegocioException (422) si hay menos de {@value #MINIMO_OPINIONES} opiniones, con el
     *                               mensaje de CU08 "Aún no hay suficientes opiniones para mostrar una valoración"
     */
    public ValoracionDTO calcular(List<Opinion> opiniones) {
        if (!alcanzaElMinimo(opiniones)) {
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.VALORACION_INSUFICIENTE);
        }
        Map<Integer, Acumulado> porPregunta = new TreeMap<>();
        for (Opinion o : opiniones) {
            for (Respuesta r : o.getRespuestas()) {
                porPregunta.computeIfAbsent(r.getPregunta().getOrden(), k -> new Acumulado(r.getPregunta())).sumar(r);
            }
        }
        List<CaracteristicaDTO> caracteristicas = new ArrayList<>();
        List<ResumenSiNoDTO> preguntasSiNo = new ArrayList<>();
        for (Acumulado a : porPregunta.values()) {
            if (a.esPuntuada()) {
                caracteristicas.add(new CaracteristicaDTO(a.nombreCaracteristica(), a.promedio(),
                        a.cantidadPorPuntuacion));
            } else {
                preguntasSiNo.add(new ResumenSiNoDTO(a.pregunta.getTexto(), a.cantidadSi, a.cantidadNo));
            }
        }
        Opinion primera = opiniones.get(0);
        CarreraMateria cm = primera.getCarreraMateria();
        return new ValoracionDTO(primera.getDocente().getApellidoYNombre(), cm.getMateria().getNombre(),
                cm.getCarrera().getNombre(), promedioGeneral(opiniones).orElse(null), opiniones.size(),
                caracteristicas, preguntasSiNo);
    }

    /**
     * Scoring general para el listado de docentes (CU07, paso 6).
     *
     * @param opiniones opiniones de una misma combinación docente-materia-carrera
     * @return el promedio de las respuestas puntuadas con un decimal, o vacío si hay menos de
     *         {@value #MINIMO_OPINIONES} opiniones ("Sin opiniones suficientes")
     */
    public Optional<Double> scoringGeneral(List<Opinion> opiniones) {
        return alcanzaElMinimo(opiniones) ? promedioGeneral(opiniones) : Optional.empty();
    }

    private static boolean alcanzaElMinimo(List<Opinion> opiniones) {
        return opiniones != null && opiniones.size() >= MINIMO_OPINIONES;
    }

    private static Optional<Double> promedioGeneral(List<Opinion> opiniones) {
        List<Integer> puntuaciones = opiniones.stream().flatMap(o -> o.getPuntuaciones().stream()).toList();
        if (puntuaciones.isEmpty()) {
            return Optional.empty();
        }
        double suma = puntuaciones.stream().mapToInt(Integer::intValue).sum();
        return Optional.of(redondear(suma / puntuaciones.size()));
    }

    /**
     * Redondea a un decimal, con la mitad hacia arriba. Usa la representación decimal del {@code double}
     * para que 3,65 dé 3,7 y no 3,6.
     */
    private static double redondear(double valor) {
        return BigDecimal.valueOf(valor).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    /** Respuestas acumuladas de una pregunta. */
    private static final class Acumulado {
        private final Pregunta pregunta;
        private final int[] cantidadPorPuntuacion = new int[RespuestaPuntuada.MAXIMO];
        private int sumaAranias;
        private int cantidadPuntuadas;
        private int cantidadSi;
        private int cantidadNo;

        private Acumulado(Pregunta pregunta) {
            this.pregunta = pregunta;
        }

        private void sumar(Respuesta r) {
            if (r instanceof RespuestaPuntuada p) {
                cantidadPorPuntuacion[p.getAranias() - 1]++;
                sumaAranias += p.getAranias();
                cantidadPuntuadas++;
            } else if (r instanceof RespuestaSiNo s) {
                if (s.isValor()) {
                    cantidadSi++;
                } else {
                    cantidadNo++;
                }
            }
        }

        private boolean esPuntuada() {
            return pregunta.getTipo() == TipoPregunta.PUNTUACION;
        }

        private Double promedio() {
            return cantidadPuntuadas == 0 ? null : redondear((double) sumaAranias / cantidadPuntuadas);
        }

        private String nombreCaracteristica() {
            String c = pregunta.getCaracteristica();
            return c == null || c.isBlank() ? pregunta.getTexto() : c;
        }
    }
}
