package utnopina.presentacion;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import utnopina.dto.CambioContrasenaDTO;
import utnopina.dto.CredencialesAdminDTO;
import utnopina.dto.CredencialesAlumnoDTO;
import utnopina.dto.PerfilAlumnoDTO;
import utnopina.dto.RegistroAlumnoDTO;
import utnopina.dto.SesionDTO;
import utnopina.infraestructura.correo.CorreoNoDisponibleException;
import utnopina.servicios.IGestorAutenticacion;
import utnopina.servicios.IGestorCuenta;
import utnopina.servicios.Mensajes;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

/** Contrato HTTP de CU01 a CU06 y CU13: ingreso, registro, restablecimiento, cierre y perfil. */
class ControladorAccesoTest extends PruebaControlador {

    private IGestorAutenticacion autenticacion;
    private IGestorCuenta cuenta;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        autenticacion = mock(IGestorAutenticacion.class);
        cuenta = mock(IGestorCuenta.class);
        mvc = mvc(new ControladorAcceso(autenticacion, cuenta), new ControladorAccesoAdmin(autenticacion),
                new ControladorPerfil(cuenta));
    }

    @Nested
    @DisplayName("CU02 Iniciar sesión")
    class Ingreso {

        @Test
        void credencialesValidasDevuelvenLaSesion() throws Exception {
            when(autenticacion.iniciarSesionAlumno(any())).thenReturn(
                    new SesionDTO("t1", "Herrera, Camila", "ALUMNO", List.of(), false));
            mvc.perform(post("/api/acceso/ingreso").contentType(MediaType.APPLICATION_JSON)
                            .content(aJson(new CredencialesAlumnoDTO(24817, "Camila2026"))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.token", is("t1")))
                    .andExpect(jsonPath("$.rol", is("ALUMNO")));
        }

        @Test
        void credencialesIncorrectasDan401ConElMensajeDeLaFicha() throws Exception {
            when(autenticacion.iniciarSesionAlumno(any())).thenThrow(
                    new ReglaNegocioException(TipoError.CREDENCIALES, "Legajo o contraseña incorrectos"));
            mvc.perform(post("/api/acceso/ingreso").contentType(MediaType.APPLICATION_JSON)
                            .content(aJson(new CredencialesAlumnoDTO(24817, "Mala2026"))))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.estado", is(401)))
                    .andExpect(jsonPath("$.mensaje", is("Legajo o contraseña incorrectos")));
        }

        @Test
        void camposVaciosDan400ConErroresPorCampoSinLlegarAlGestor() throws Exception {
            mvc.perform(post("/api/acceso/ingreso").contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.mensaje", is(Mensajes.DATOS_INVALIDOS)))
                    .andExpect(jsonPath("$.errores.legajo", is(Mensajes.OBLIGATORIO)))
                    .andExpect(jsonPath("$.errores.contrasena", is(Mensajes.OBLIGATORIO)));
            verifyNoInteractions(autenticacion);
        }

        @Test
        void letrasEnElLegajoDan400ConElFormatoDelLegajo() throws Exception {
            mvc.perform(post("/api/acceso/ingreso").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"legajo\":\"abc\",\"contrasena\":\"x\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.legajo", is(Mensajes.FORMATO_LEGAJO)));
        }

        @Test
        void jsonMalFormadoDa400() throws Exception {
            mvc.perform(post("/api/acceso/ingreso").contentType(MediaType.APPLICATION_JSON).content("{legajo"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.mensaje", is(Mensajes.DATOS_INVALIDOS)));
        }

        @Test
        void otroTipoDeContenidoDa415() throws Exception {
            mvc.perform(post("/api/acceso/ingreso").contentType(MediaType.TEXT_PLAIN).content("x"))
                    .andExpect(status().isUnsupportedMediaType());
        }

        @Test
        void otroMetodoDa405() throws Exception {
            mvc.perform(get("/api/acceso/ingreso")).andExpect(status().isMethodNotAllowed());
        }
    }

    @Nested
    @DisplayName("CU01 Registrarse")
    class Registro {

        @Test
        void solicitarElCodigoResponde204() throws Exception {
            mvc.perform(post("/api/acceso/registro").contentType(MediaType.APPLICATION_JSON)
                            .content(aJson(new RegistroAlumnoDTO(23150, "45012345", "tdominguez@frsf.utn.edu.ar"))))
                    .andExpect(status().isNoContent());
            verify(cuenta).solicitarRegistro(new RegistroAlumnoDTO(23150, "45012345", "tdominguez@frsf.utn.edu.ar"));
        }

        @Test
        void correoNoDisponibleDa503ConElMensajeDeLaFicha() throws Exception {
            doThrow(new CorreoNoDisponibleException(new RuntimeException("SMTP caído")))
                    .when(cuenta).solicitarRegistro(any());
            mvc.perform(post("/api/acceso/registro").contentType(MediaType.APPLICATION_JSON)
                            .content(aJson(new RegistroAlumnoDTO(23150, "45012345", "tdominguez@frsf.utn.edu.ar"))))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.mensaje", is(Mensajes.CORREO_NO_DISPONIBLE)));
        }

        @Test
        void verificarElCodigoResponde204() throws Exception {
            mvc.perform(post("/api/acceso/registro/23150/verificacion").param("codigo", "123456"))
                    .andExpect(status().isNoContent());
            verify(cuenta).verificarCodigo(23150, "123456");
        }

        @Test
        void codigoConFormatoIncorrectoDa400EnElCampoCodigo() throws Exception {
            mvc.perform(post("/api/acceso/registro/23150/verificacion").param("codigo", "12a"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.codigo", is("Ingresá los 6 dígitos del código.")));
            verifyNoInteractions(cuenta);
        }

        @Test
        void legajoFueraDeRangoEnLaRutaDa400() throws Exception {
            mvc.perform(post("/api/acceso/registro/100000/verificacion").param("codigo", "123456"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.legajo", is(Mensajes.FORMATO_LEGAJO)));
        }

        @Test
        void letrasEnElLegajoDeLaRutaDan400() throws Exception {
            mvc.perform(post("/api/acceso/registro/abc/verificacion").param("codigo", "123456"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.legajo", is(Mensajes.FORMATO_LEGAJO)));
        }

        @Test
        void codigoVencidoDa422() throws Exception {
            doThrow(new ReglaNegocioException(TipoError.REGLA, "El código venció"))
                    .when(cuenta).verificarCodigo(23150, "123456");
            mvc.perform(post("/api/acceso/registro/23150/verificacion").param("codigo", "123456"))
                    .andExpect(status().isUnprocessableEntity());
        }

        @Test
        void definirLaContrasenaResponde204() throws Exception {
            CambioContrasenaDTO c = new CambioContrasenaDTO(null, "Nueva2026", "Nueva2026");
            mvc.perform(post("/api/acceso/registro/23150/contrasena").contentType(MediaType.APPLICATION_JSON)
                            .content(aJson(c)))
                    .andExpect(status().isNoContent());
            verify(cuenta).definirContrasena(23150, c);
        }
    }

    @Nested
    @DisplayName("CU03 Restablecer contraseña")
    class Restablecimiento {

        @Test
        void solicitarElEnlaceResponde204() throws Exception {
            mvc.perform(post("/api/acceso/restablecimiento").param("correo", "cherrera@frsf.utn.edu.ar"))
                    .andExpect(status().isNoContent());
            verify(cuenta).solicitarRestablecimiento("cherrera@frsf.utn.edu.ar");
        }

        @Test
        void correoDeOtroDominioDa400() throws Exception {
            mvc.perform(post("/api/acceso/restablecimiento").param("correo", "camila@gmail.com"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.correo").exists());
            verifyNoInteractions(cuenta);
        }

        @Test
        void correoVacioDa400Obligatorio() throws Exception {
            mvc.perform(post("/api/acceso/restablecimiento").param("correo", ""))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.correo", is(Mensajes.OBLIGATORIO)));
        }

        @Test
        void validarElEnlaceResponde204() throws Exception {
            mvc.perform(get("/api/acceso/restablecimiento/abc")).andExpect(status().isNoContent());
            verify(cuenta).validarEnlace("abc");
        }

        @Test
        void enlaceVencidoDa422() throws Exception {
            doThrow(new ReglaNegocioException(TipoError.REGLA, "El enlace venció")).when(cuenta).validarEnlace("viejo");
            mvc.perform(get("/api/acceso/restablecimiento/viejo"))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.mensaje", is("El enlace venció")));
        }

        @Test
        void restablecerResponde204() throws Exception {
            CambioContrasenaDTO c = new CambioContrasenaDTO(null, "Nueva2026", "Nueva2026");
            mvc.perform(post("/api/acceso/restablecimiento/abc").contentType(MediaType.APPLICATION_JSON).content(aJson(c)))
                    .andExpect(status().isNoContent());
            verify(cuenta).restablecerContrasena("abc", c);
        }
    }

    @Test
    @DisplayName("CU04 Cerrar sesión: se cierra la sesión del token del encabezado")
    void cerrarSesion() throws Exception {
        mvc.perform(post("/api/acceso/cierre").header(HttpHeaders.AUTHORIZATION, "Bearer t1"))
                .andExpect(status().isNoContent());
        verify(autenticacion).cerrarSesion("t1");
    }

    @Nested
    @DisplayName("CU05 y CU06 Perfil")
    class Perfil {

        @Test
        void consultarElPerfilDelAlumnoDeLaSesion() throws Exception {
            when(cuenta.consultarPerfil(24817)).thenReturn(new PerfilAlumnoDTO("Camila", "Herrera", "44123456", 24817,
                    "cherrera@frsf.utn.edu.ar", List.of("Ingeniería en Sistemas de Información")));
            mvc.perform(get("/api/perfil").requestAttr(FiltroSesion.ATRIBUTO_USUARIO, CAMILA))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.legajo", is(24817)))
                    .andExpect(jsonPath("$.carreras[0]", is("Ingeniería en Sistemas de Información")));
        }

        @Test
        void modificarLaContrasenaExigeLaActual() throws Exception {
            mvc.perform(put("/api/perfil/contrasena").requestAttr(FiltroSesion.ATRIBUTO_USUARIO, CAMILA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(aJson(new CambioContrasenaDTO("", "Nueva2026", "Nueva2026"))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.contrasenaActual", is(Mensajes.OBLIGATORIO)));
            verifyNoInteractions(cuenta);
        }

        @Test
        void modificarLaContrasenaResponde204() throws Exception {
            CambioContrasenaDTO c = new CambioContrasenaDTO("Camila2026", "Nueva2026", "Nueva2026");
            mvc.perform(put("/api/perfil/contrasena").requestAttr(FiltroSesion.ATRIBUTO_USUARIO, CAMILA)
                            .contentType(MediaType.APPLICATION_JSON).content(aJson(c)))
                    .andExpect(status().isNoContent());
            verify(cuenta).modificarContrasena(24817, c);
        }

        @Test
        void contrasenaNuevaQueNoCumpleRF02Da400ConElDetalle() throws Exception {
            doThrow(new ReglaNegocioException(TipoError.VALIDACION, Mensajes.DATOS_INVALIDOS,
                    Map.of("nuevaContrasena", "Debe tener al menos una mayúscula.")))
                    .when(cuenta).modificarContrasena(eq(24817), any());
            mvc.perform(put("/api/perfil/contrasena").requestAttr(FiltroSesion.ATRIBUTO_USUARIO, CAMILA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(aJson(new CambioContrasenaDTO("Camila2026", "nueva2026", "nueva2026"))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.nuevaContrasena", is("Debe tener al menos una mayúscula.")));
        }
    }

    @Nested
    @DisplayName("CU13 Iniciar sesión como administrador")
    class Administrador {

        @Test
        void primerIngresoDevuelveLaMarca() throws Exception {
            when(autenticacion.iniciarSesionAdministrador(any())).thenReturn(
                    new SesionDTO("a1", "admin.opina", "ADMINISTRADOR", List.of("Alumnos"), true));
            mvc.perform(post("/api/admin/acceso/ingreso").contentType(MediaType.APPLICATION_JSON)
                            .content(aJson(new CredencialesAdminDTO("admin.opina", "Inicial2026"))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.primerIngreso", is(true)))
                    .andExpect(jsonPath("$.opcionesMenu[0]", is("Alumnos")));
        }

        @Test
        void cambiarLaContrasenaInicialUsaElTokenDeLaSesion() throws Exception {
            CambioContrasenaDTO c = new CambioContrasenaDTO(null, "Admin2026", "Admin2026");
            mvc.perform(put("/api/admin/acceso/contrasena-inicial").requestAttr(FiltroSesion.ATRIBUTO_TOKEN, "a1")
                            .contentType(MediaType.APPLICATION_JSON).content(aJson(c)))
                    .andExpect(status().isNoContent());
            verify(autenticacion).cambiarContrasenaInicial("a1", c);
        }

        @Test
        void alumnoEnElPanelDa403() throws Exception {
            when(autenticacion.iniciarSesionAdministrador(any())).thenThrow(
                    new ReglaNegocioException(TipoError.NO_HABILITADO, "No habilitado"));
            mvc.perform(post("/api/admin/acceso/ingreso").contentType(MediaType.APPLICATION_JSON)
                            .content(aJson(new CredencialesAdminDTO("x", "y"))))
                    .andExpect(status().isForbidden());
        }
    }
}
