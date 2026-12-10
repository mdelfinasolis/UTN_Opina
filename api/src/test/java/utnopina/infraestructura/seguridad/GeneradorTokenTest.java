package utnopina.infraestructura.seguridad;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Códigos de verificación y tokens de enlace. */
class GeneradorTokenTest {

    private final GeneradorToken generador = new GeneradorToken();

    @Test
    void codigoDe6DigitosConCerosALaIzquierda() {
        Set<String> codigos = new HashSet<>();
        for (int i = 0; i < 2000; i++) {
            String codigo = generador.codigoNumerico(6);
            assertThat(codigo).matches("[0-9]{6}");
            codigos.add(codigo);
        }
        assertThat(codigos).hasSizeGreaterThan(1900);
    }

    @Test
    void tokenSeguroDe64CaracteresHexadecimales() {
        assertThat(generador.tokenSeguro()).matches("[0-9a-f]{64}").isNotEqualTo(generador.tokenSeguro());
    }
}
