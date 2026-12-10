package utnopina.infraestructura.seguridad;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Hash con salt de RNF02. */
class BCryptHasherTest {

    private final BCryptHasher hasher = new BCryptHasher(4);

    @Test
    void generaHashConSaltYLoVerifica() {
        String h1 = hasher.hashear("Camila2026");
        String h2 = hasher.hashear("Camila2026");
        assertThat(h1).startsWith("$2a$04$").isNotEqualTo(h2).doesNotContain("Camila2026");
        assertThat(hasher.verificar("Camila2026", h1)).isTrue();
        assertThat(hasher.verificar("Camila2027", h1)).isFalse();
    }

    @Test
    void consideraTodosLosCaracteresDeContrasenasDeMasDe72Bytes() {
        String base = "Ñ1" + "ñ".repeat(61);
        String hash = hasher.hashear(base + "a");
        assertThat(hasher.verificar(base + "a", hash)).isTrue();
        assertThat(hasher.verificar(base + "b", hash)).isFalse();
    }

    @Test
    void rechazaValoresNulosOVacios() {
        assertThat(hasher.verificar(null, hasher.hashear("Camila2026"))).isFalse();
        assertThat(hasher.verificar("Camila2026", null)).isFalse();
        assertThat(hasher.verificar("Camila2026", "")).isFalse();
    }

    @Test
    void elCostoPorDefectoEs12() {
        assertThat(new BCryptHasher().hashear("Camila2026")).startsWith("$2a$12$");
    }
}
