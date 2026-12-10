package utnopina.infraestructura.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import utnopina.RelojAjustable;
import utnopina.dominio.Administrador;
import utnopina.dominio.Alumno;
import utnopina.dominio.Usuario;

/** Cierre de sesión por 30 minutos de inactividad (RNF05) y cierre manual (CU04). */
class GestorSesionTest {

    private RelojAjustable reloj;
    private GestorSesion sesiones;
    private final Usuario alumno = new Alumno(24817, "44123456", "Camila", "Herrera", "cherrera@frsf.utn.edu.ar");

    @BeforeEach
    void crear() {
        reloj = new RelojAjustable(LocalDateTime.of(2026, 12, 10, 10, 0));
        sesiones = new GestorSesion(reloj, GestorSesion.MINUTOS_INACTIVIDAD);
    }

    @Test
    void creaSesionesConTokensDistintosDe64Hex() {
        String t1 = sesiones.crear(alumno);
        String t2 = sesiones.crear(alumno);
        assertThat(t1).matches("[0-9a-f]{64}").isNotEqualTo(t2);
        assertThat(sesiones.validar(t1)).contains(alumno);
    }

    @Test
    void sigueVigenteHasta29Minutos59SegundosSinActividad() {
        String token = sesiones.crear(alumno);
        reloj.avanzar(Duration.ofMinutes(30).minusSeconds(1));
        assertThat(sesiones.validar(token)).contains(alumno);
    }

    @Test
    void venceALos30MinutosSinActividadYSeElimina() {
        String token = sesiones.crear(alumno);
        reloj.avanzar(Duration.ofMinutes(30));
        assertThat(sesiones.validar(token)).isEmpty();
        assertThat(sesiones.cantidadSesiones()).isZero();
    }

    @Test
    void cadaPedidoReiniciaElPlazoDeInactividad() {
        String token = sesiones.crear(alumno);
        reloj.avanzar(Duration.ofMinutes(20));
        assertThat(sesiones.validar(token)).isPresent();
        reloj.avanzar(Duration.ofMinutes(20));
        assertThat(sesiones.validar(token)).as("40 minutos desde el ingreso, 20 desde el último pedido").isPresent();
        reloj.avanzar(Duration.ofMinutes(30));
        assertThat(sesiones.validar(token)).isEmpty();
    }

    @Test
    void expirarInactivasCierraSoloLasVencidas() {
        String vieja = sesiones.crear(alumno);
        reloj.avanzar(Duration.ofMinutes(15));
        String nueva = sesiones.crear(alumno);
        reloj.avanzar(Duration.ofMinutes(15));
        sesiones.expirarInactivas();
        assertThat(sesiones.cantidadSesiones()).isEqualTo(1);
        assertThat(sesiones.validar(vieja)).isEmpty();
        assertThat(sesiones.validar(nueva)).isPresent();
    }

    @Test
    void cerrarEliminaLaSesionYToleraTokensInexistentes() {
        String token = sesiones.crear(alumno);
        sesiones.cerrar(token);
        sesiones.cerrar(token);
        sesiones.cerrar(null);
        assertThat(sesiones.validar(token)).isEmpty();
        assertThat(sesiones.validar(null)).isEmpty();
    }

    @Test
    void losMinutosSonConfigurables() {
        sesiones.configurarMinutosInactividad(1);
        String token = sesiones.crear(alumno);
        reloj.avanzar(Duration.ofSeconds(61));
        assertThat(sesiones.validar(token)).isEmpty();
        assertThatThrownBy(() -> sesiones.configurarMinutosInactividad(0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void cerrarSesionesDeCierraSoloLasDelAlumnoIndicado() {
        String primera = sesiones.crear(alumno);
        String segunda = sesiones.crear(alumno);
        String otroAlumno = sesiones.crear(new Alumno(22964, "43301458", "Federico", "Luna", "fluna@frsf.utn.edu.ar"));
        // Un administrador cuyo usuario coincide con el legajo no es el alumno.
        String administrador = sesiones.crear(new Administrador("24817", "hash"));

        sesiones.cerrarSesionesDe(24817);
        sesiones.cerrarSesionesDe(null);

        assertThat(sesiones.validar(primera)).isEmpty();
        assertThat(sesiones.validar(segunda)).isEmpty();
        assertThat(sesiones.validar(otroAlumno)).isPresent();
        assertThat(sesiones.validar(administrador)).isPresent();
        assertThat(sesiones.cantidadSesiones()).isEqualTo(2);
    }

    @Test
    void esUnSingleton() {
        assertThat(GestorSesion.getInstancia()).isSameAs(GestorSesion.getInstancia());
        assertThat(GestorSesion.getInstancia().getMinutosInactividad()).isPositive();
    }
}
