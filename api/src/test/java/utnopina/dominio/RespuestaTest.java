package utnopina.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Respuestas del cuestionario (CU09 y CU12): rango de arañas, Sí/No y copia del valor al modificar. */
class RespuestaTest {

    private final Pregunta puntuada = new Pregunta(1, "Explica con claridad", TipoPregunta.PUNTUACION, "Claridad");
    private final Pregunta siNo = new Pregunta(7, "¿Lo recomendarías?", TipoPregunta.SI_NO, null);

    @ParameterizedTest
    @ValueSource(ints = {RespuestaPuntuada.MINIMO, 3, RespuestaPuntuada.MAXIMO})
    void puntuacionDentroDelRango(int aranias) {
        RespuestaPuntuada r = new RespuestaPuntuada(puntuada, aranias);
        assertThat(r.getAranias()).isEqualTo(aranias);
        assertThat(r.getValorTexto()).isEqualTo(String.valueOf(aranias));
        assertThat(r.getPregunta()).isSameAs(puntuada);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 6, -1})
    void puntuacionFueraDelRangoSeRechaza(int aranias) {
        assertThatThrownBy(() -> new RespuestaPuntuada(puntuada, aranias))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("entre 1 y 5");
    }

    @Test
    void modificarUnaPuntuacionCopiaElValorNuevo() {
        RespuestaPuntuada actual = new RespuestaPuntuada(puntuada, 2);
        actual.copiarValorDe(new RespuestaPuntuada(puntuada, 5));
        assertThat(actual.getAranias()).isEqualTo(5);
    }

    @Test
    void unaPuntuacionNoAceptaUnSiNo() {
        RespuestaPuntuada actual = new RespuestaPuntuada(puntuada, 2);
        assertThatThrownBy(() -> actual.copiarValorDe(new RespuestaSiNo(siNo, true)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(actual.getAranias()).isEqualTo(2);
    }

    @Test
    void siNoSeMuestraEnEspanol() {
        assertThat(new RespuestaSiNo(siNo, true).getValorTexto()).isEqualTo("Sí");
        assertThat(new RespuestaSiNo(siNo, false).getValorTexto()).isEqualTo("No");
    }

    @Test
    void modificarUnSiNoCopiaElValorNuevo() {
        RespuestaSiNo actual = new RespuestaSiNo(siNo, false);
        actual.copiarValorDe(new RespuestaSiNo(siNo, true));
        assertThat(actual.isValor()).isTrue();
    }

    @Test
    void unSiNoNoAceptaUnaPuntuacion() {
        RespuestaSiNo actual = new RespuestaSiNo(siNo, true);
        assertThatThrownBy(() -> actual.copiarValorDe(new RespuestaPuntuada(puntuada, 4)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(actual.isValor()).isTrue();
    }
}
