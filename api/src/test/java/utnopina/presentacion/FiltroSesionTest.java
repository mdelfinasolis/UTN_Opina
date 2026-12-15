package utnopina.presentacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import utnopina.dominio.Administrador;
import utnopina.dominio.Alumno;
import utnopina.infraestructura.seguridad.GestorSesion;
import utnopina.servicios.Mensajes;

/** Intercepting Filter: sesión, rol por ruta y cambio obligatorio de la contraseña inicial. */
class FiltroSesionTest {

    private GestorSesion sesiones;
    private FiltroSesion filtro;
    private final Alumno alumno = new Alumno(24817, "44123456", "Camila", "Herrera", "cherrera@frsf.utn.edu.ar");

    @BeforeEach
    void crear() {
        sesiones = mock(GestorSesion.class);
        filtro = new FiltroSesion(sesiones, new ObjectMapper().registerModule(new JavaTimeModule()));
        when(sesiones.validar("alumno")).thenReturn(Optional.of(alumno));
        when(sesiones.validar("vencido")).thenReturn(Optional.empty());
    }

    private MockHttpServletResponse ejecutar(String metodo, String ruta, String token, MockFilterChain cadena) throws Exception {
        MockHttpServletRequest pedido = new MockHttpServletRequest(metodo, ruta);
        pedido.setServletPath(ruta);
        if (token != null) {
            pedido.addHeader("Authorization", "Bearer " + token);
        }
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        filtro.doFilter(pedido, respuesta, cadena);
        return respuesta;
    }

    @Test
    void rolRequeridoSegunLaRuta() {
        assertThat(filtro.requiereRol("/api/acceso/ingreso")).isEmpty();
        assertThat(filtro.requiereRol("/api/acceso/cierre")).isEmpty();
        assertThat(filtro.requiereRol("/api/admin/acceso/ingreso")).isEmpty();
        assertThat(filtro.requiereRol("/api/admin/acceso/contrasena-inicial")).contains(Administrador.ROL);
        assertThat(filtro.requiereRol("/api/admin/alumnos")).contains(Administrador.ROL);
        assertThat(filtro.requiereRol("/api/perfil")).contains(Alumno.ROL);
        assertThat(filtro.requiereRol("/api/perfil/contrasena")).contains(Alumno.ROL);
        assertThat(filtro.requiereRol("/api/mis-opiniones")).contains(Alumno.ROL);
        assertThat(filtro.requiereRol("/api/perfiles")).isEmpty();
        assertThat(filtro.requiereRol("/swagger-ui/index.html")).isEmpty();
    }

    @Test
    void rutaPublicaYPreflightPasanSinToken() throws Exception {
        MockFilterChain cadena = new MockFilterChain();
        ejecutar("POST", "/api/acceso/ingreso", null, cadena);
        assertThat(cadena.getRequest()).isNotNull();
        MockFilterChain preflight = new MockFilterChain();
        ejecutar("OPTIONS", "/api/perfil", null, preflight);
        assertThat(preflight.getRequest()).isNotNull();
    }

    @Test
    void sinTokenOTokenVencidoResponde401() throws Exception {
        MockHttpServletResponse r = ejecutar("GET", "/api/perfil", null, new MockFilterChain());
        assertThat(r.getStatus()).isEqualTo(401);
        assertThat(r.getContentAsString(java.nio.charset.StandardCharsets.UTF_8)).contains(Mensajes.SESION_REQUERIDA);
        r = ejecutar("GET", "/api/perfil", "vencido", new MockFilterChain());
        assertThat(r.getStatus()).isEqualTo(401);
        assertThat(r.getContentAsString(java.nio.charset.StandardCharsets.UTF_8)).contains(Mensajes.SESION_EXPIRADA);
    }

    @Test
    void rolIncorrectoResponde403() throws Exception {
        MockHttpServletResponse r = ejecutar("GET", "/api/admin/alumnos", "alumno", new MockFilterChain());
        assertThat(r.getStatus()).isEqualTo(403);
        assertThat(r.getContentAsString(java.nio.charset.StandardCharsets.UTF_8)).contains(Mensajes.ACCESO_DENEGADO);
    }

    @Test
    void sesionValidaPasaConElUsuarioYElToken() throws Exception {
        MockFilterChain cadena = new MockFilterChain();
        ejecutar("GET", "/api/perfil", "alumno", cadena);
        assertThat(cadena.getRequest().getAttribute(FiltroSesion.ATRIBUTO_USUARIO)).isSameAs(alumno);
        assertThat(cadena.getRequest().getAttribute(FiltroSesion.ATRIBUTO_TOKEN)).isEqualTo("alumno");
    }

    @Test
    void administradorEnPrimerIngresoSoloPuedeCambiarLaContrasena() throws Exception {
        Administrador admin = new Administrador("admin.opina", "hash");
        when(sesiones.validar("admin")).thenReturn(Optional.of(admin));

        MockHttpServletResponse r = ejecutar("GET", "/api/admin/alumnos", "admin", new MockFilterChain());
        assertThat(r.getStatus()).isEqualTo(403);
        assertThat(r.getContentAsString(java.nio.charset.StandardCharsets.UTF_8)).contains(Mensajes.CAMBIO_INICIAL_OBLIGATORIO);

        MockFilterChain cambio = new MockFilterChain();
        ejecutar("PUT", "/api/admin/acceso/contrasena-inicial", "admin", cambio);
        assertThat(cambio.getRequest()).isNotNull();

        admin.registrarCambioInicial("nuevo");
        MockFilterChain despues = new MockFilterChain();
        ejecutar("GET", "/api/admin/alumnos", "admin", despues);
        assertThat(despues.getRequest()).isNotNull();
    }

    @Test
    void extraeElTokenDelEncabezadoBearer() {
        assertThat(FiltroSesion.extraerToken("Bearer abc")).isEqualTo("abc");
        assertThat(FiltroSesion.extraerToken("bearer  abc ")).isEqualTo("abc");
        assertThat(FiltroSesion.extraerToken("Basic abc")).isNull();
        assertThat(FiltroSesion.extraerToken("Bearer ")).isNull();
        assertThat(FiltroSesion.extraerToken(null)).isNull();
    }
}
