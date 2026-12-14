package utnopina.servicios.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import utnopina.servicios.Mensajes;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

class ValidadorCamposTest {

    private static ReglaNegocioException errores(ValidadorCampos v) {
        return catchThrowableOfType(ReglaNegocioException.class, v::lanzarSiHayErrores);
    }

    @Test
    void sinErroresNoLanza() {
        ValidadorCampos v = new ValidadorCampos()
                .legajo("legajo", 99999)
                .dni("dni", " 12345678 ")
                .nombrePersona("nombre", "  María   José ")
                .correo("correo", "ALGUIEN@FRSF.UTN.EDU.AR")
                .texto("nombreCarrera", "Ingeniería", 150, Mensajes.MAXIMO_150)
                .textoOpcional("descripcion", null, 500, Mensajes.MAXIMO_500)
                .anioPlan("anio", 5)
                .obligatorio("carreras", List.of(1L));
        assertThat(v.hayErrores()).isFalse();
        assertThatCode(v::lanzarSiHayErrores).doesNotThrowAnyException();
    }

    @Test
    void juntaUnErrorPorCampoEnElOrdenDelFormulario() {
        ReglaNegocioException e = errores(new ValidadorCampos()
                .legajo("legajo", 0)
                .dni("dni", "1234567")
                .nombrePersona("nombre", "Ana3")
                .nombrePersona("apellido", "   ")
                .correo("correo", "ana@gmail.com")
                .obligatorio("carreras", List.of()));
        assertThat(e.getTipo()).isEqualTo(TipoError.VALIDACION);
        assertThat(e.getErrores()).containsExactly(
                org.assertj.core.api.Assertions.entry("legajo", Mensajes.FORMATO_LEGAJO),
                org.assertj.core.api.Assertions.entry("dni", Mensajes.FORMATO_DNI),
                org.assertj.core.api.Assertions.entry("nombre", Mensajes.FORMATO_NOMBRE_PERSONA),
                org.assertj.core.api.Assertions.entry("apellido", Mensajes.OBLIGATORIO),
                org.assertj.core.api.Assertions.entry("correo", Mensajes.FORMATO_CORREO),
                org.assertj.core.api.Assertions.entry("carreras", Mensajes.OBLIGATORIO));
    }

    @Test
    void elPrimerErrorDeUnCampoEsElQueQueda() {
        ReglaNegocioException e = errores(new ValidadorCampos()
                .legajo("legajo", null)
                .cumple("legajo", 1, x -> false, "otro mensaje"));
        assertThat(e.getErrores()).containsEntry("legajo", Mensajes.OBLIGATORIO).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 100000})
    void legajoFueraDeRango(int legajo) {
        assertThat(errores(new ValidadorCampos().legajo("legajo", legajo)).getErrores())
                .containsEntry("legajo", Mensajes.FORMATO_LEGAJO);
    }

    @Test
    void largosMaximos() {
        ReglaNegocioException e = errores(new ValidadorCampos()
                .nombrePersona("nombre", "a".repeat(101))
                .texto("carrera", "b".repeat(151), 150, Mensajes.MAXIMO_150)
                .textoOpcional("descripcion", "c".repeat(501), 500, Mensajes.MAXIMO_500)
                .correo("correo", "d".repeat(90) + "@frsf.utn.edu.ar"));
        assertThat(e.getErrores()).containsOnlyKeys("nombre", "carrera", "descripcion", "correo");
        assertThat(new ValidadorCampos().nombrePersona("nombre", "a".repeat(100)).hayErrores()).isFalse();
    }

    @Test
    void anioPlanCeroEsSinCompletarYFueraDeRangoEsFormato() {
        assertThat(errores(new ValidadorCampos().anioPlan("anio", 0)).getErrores())
                .containsEntry("anio", Mensajes.OBLIGATORIO);
        assertThat(errores(new ValidadorCampos().anioPlan("anio", 6)).getErrores())
                .containsEntry("anio", Mensajes.FORMATO_ANIO_PLAN);
    }

    @Test
    void normaliza() {
        assertThat(ValidadorCampos.normalizar("  Ana   María ")).isEqualTo("Ana María");
        assertThat(ValidadorCampos.normalizar(null)).isNull();
        assertThat(ValidadorCampos.normalizarOpcional("   ")).isNull();
        assertThat(ValidadorCampos.normalizarOpcional(" texto ")).isEqualTo("texto");
    }
}
