package utnopina.presentacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import utnopina.dto.CredencialesAlumnoDTO;
import utnopina.dto.ErrorDTO;
import utnopina.infraestructura.correo.CorreoNoDisponibleException;
import utnopina.servicios.Mensajes;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

/**
 * Manejadores de {@link ManejadorGlobalExcepciones} que las pruebas con MockMvc no alcanzan (límite de
 * multipart, ruta inexistente, validación fuera de Spring MVC, error no previsto) y el código HTTP de cada
 * {@link TipoError}.
 */
class ManejadorGlobalExcepcionesTest {

    private final ManejadorGlobalExcepciones manejador = new ManejadorGlobalExcepciones();

    @Test
    void cadaTipoDeReglaTieneSuCodigo() {
        Map<TipoError, HttpStatus> esperado = Map.of(TipoError.VALIDACION, HttpStatus.BAD_REQUEST,
                TipoError.CREDENCIALES, HttpStatus.UNAUTHORIZED, TipoError.NO_HABILITADO, HttpStatus.FORBIDDEN,
                TipoError.CONFLICTO, HttpStatus.CONFLICT, TipoError.REGLA, HttpStatus.UNPROCESSABLE_ENTITY);
        esperado.forEach((tipo, estado) -> {
            ResponseEntity<ErrorDTO> r = manejador.manejarNegocio(new ReglaNegocioException(tipo, "texto"));
            assertThat(r.getStatusCode()).isEqualTo(estado);
            assertThat(r.getBody().estado()).isEqualTo(estado.value());
            assertThat(r.getBody().mensaje()).isEqualTo("texto");
            assertThat(r.getBody().fecha()).isNotNull();
        });
    }

    @Test
    void archivoQueSuperaElLimiteDeMultipartDaElFormatoDelArchivo() {
        ResponseEntity<ErrorDTO> r = manejador.manejarArchivoGrande(new MaxUploadSizeExceededException(6_291_456));
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(r.getBody().errores()).containsEntry("archivo", Mensajes.FORMATO_ARCHIVO);
    }

    @Test
    void rutaInexistenteDa404() {
        ResponseEntity<ErrorDTO> r = manejador.manejarRutaInexistente(mock(NoResourceFoundException.class));
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void restriccionesFueraDeSpringMvcSeInformanPorCampo() {
        Validator validador = Validation.buildDefaultValidatorFactory().getValidator();
        ConstraintViolationException e = new ConstraintViolationException(
                validador.validate(new CredencialesAlumnoDTO(0, "")));
        ResponseEntity<ErrorDTO> r = manejador.manejarRestricciones(e);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(r.getBody().errores())
                .containsEntry("legajo", Mensajes.FORMATO_LEGAJO)
                .containsEntry("contrasena", Mensajes.OBLIGATORIO);
    }

    @Test
    void encabezadoFaltanteEsObligatorio() throws Exception {
        MethodParameter parametro = new MethodParameter(
                ControladorAcceso.class.getMethod("cerrarSesion", String.class), 0);
        ResponseEntity<ErrorDTO> r = manejador.manejarFaltante(new MissingRequestHeaderException("Authorization", parametro));
        assertThat(r.getBody().errores()).containsEntry("Authorization", Mensajes.OBLIGATORIO);
    }

    @Test
    void correoNoDisponibleSinCausaTambienDa503() {
        ResponseEntity<ErrorDTO> r = manejador.manejarCorreo(new CorreoNoDisponibleException(null));
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(r.getBody().mensaje()).isEqualTo(Mensajes.CORREO_NO_DISPONIBLE);
    }

    @Test
    void errorNoPrevistoDa500SinDetallesInternos() {
        ResponseEntity<ErrorDTO> r = manejador.manejarInesperado(new IllegalStateException("conexión perdida a 10.0.0.5"));
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(r.getBody().mensaje()).isEqualTo(Mensajes.ERROR_INESPERADO).doesNotContain("10.0.0.5");
        assertThat(r.getBody().errores()).isEmpty();
    }
}
