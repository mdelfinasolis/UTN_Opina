package utnopina.infraestructura.seguridad;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Las cinco reglas de RF02 y la confirmación (CU01, CU03, CU06, CU13). */
class ValidadorContrasenaTest {

    private final ValidadorContrasena validador = new ValidadorContrasena();

    @ParameterizedTest
    @ValueSource(strings = {"Camila26", "Ñandú2026", "ÁRBOL2026ñ", "Clave#2026$%&", "Aa1aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"})
    void aceptaContrasenasQueCumplenRf02(String contrasena) {
        assertThat(validador.validar(contrasena)).isEmpty();
    }

    @Test
    void longitudEntre8y64Caracteres() {
        assertThat(validador.validar("Abcdef1")).containsExactly("Debe tener entre 8 y 64 caracteres.");
        assertThat(validador.validar("Abcdef12")).isEmpty();
        assertThat(validador.validar("Aa1" + "x".repeat(61))).isEmpty();
        assertThat(validador.validar("Aa1" + "x".repeat(62))).containsExactly("Debe tener entre 8 y 64 caracteres.");
    }

    @Test
    void cuentaCaracteresYNoBytes() {
        // 64 caracteres con ñ: 128 bytes en UTF-8, pero es una contraseña válida.
        assertThat(validador.validar("Ñ1" + "ñ".repeat(62))).isEmpty();
    }

    @Test
    void cadaReglaInformaSuMensaje() {
        assertThat(validador.validar("camila2026")).containsExactly("Debe contener al menos una letra mayúscula.");
        assertThat(validador.validar("CAMILA2026")).containsExactly("Debe contener al menos una letra minúscula.");
        assertThat(validador.validar("CamilaHerrera")).containsExactly("Debe contener al menos un número.");
        assertThat(validador.validar("Camila 2026")).containsExactly("No debe contener espacios.");
        assertThat(validador.validar("Camila\t2026")).containsExactly("No debe contener espacios.");
    }

    @Test
    void informaTodasLasReglasIncumplidasEnOrden() {
        assertThat(validador.validar("a b")).containsExactly(
                "Debe tener entre 8 y 64 caracteres.",
                "Debe contener al menos una letra mayúscula.",
                "Debe contener al menos un número.",
                "No debe contener espacios.");
        assertThat(validador.validar(null)).hasSize(4);
    }

    @Test
    void laConfirmacionDebeCoincidirExactamente() {
        assertThat(validador.validarConfirmacion("Camila2026", "Camila2026")).isTrue();
        assertThat(validador.validarConfirmacion("Camila2026", "camila2026")).isFalse();
        assertThat(validador.validarConfirmacion("Camila2026", null)).isFalse();
        assertThat(validador.validarConfirmacion(null, null)).isFalse();
    }

    @Test
    void admiteAgregarReglas() {
        validador.agregarRegla(new ReglaContrasena() {
            @Override
            public boolean cumple(String c) {
                return !c.contains("UTN");
            }

            @Override
            public String getMensaje() {
                return "No debe contener UTN.";
            }
        });
        assertThat(validador.validar("ClaveUTN2026")).containsExactly("No debe contener UTN.");
    }
}
