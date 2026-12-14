package utnopina.presentacion;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import utnopina.dto.ErrorDTO;
import utnopina.infraestructura.correo.CorreoNoDisponibleException;
import utnopina.infraestructura.seguridad.ConfiguracionSeguridad;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

/**
 * Traduce las excepciones a respuestas HTTP con un {@link ErrorDTO} que lleva el mensaje que muestra el frontend.
 *
 * <ul>
 *   <li>{@link ReglaNegocioException}: 400, 401, 403, 409 o 422 según su {@link TipoError}.</li>
 *   <li>{@link NoEncontradoException}: 404.</li>
 *   <li>Errores de formato (Bean Validation, JSON mal formado, parámetros): 400 con un mensaje por campo.</li>
 *   <li>{@link CorreoNoDisponibleException}: 503 con el mensaje de CU01 y CU03.</li>
 *   <li>Cualquier otro error: 500, sin detalles internos.</li>
 * </ul>
 */
@RestControllerAdvice
public class ManejadorGlobalExcepciones {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorGlobalExcepciones.class);

    /**
     * Regla de negocio no cumplida.
     *
     * @param e excepción
     * @return error con el código que corresponde al tipo de rechazo
     */
    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<ErrorDTO> manejarNegocio(ReglaNegocioException e) {
        HttpStatus estado = switch (e.getTipo()) {
            case VALIDACION -> HttpStatus.BAD_REQUEST;
            case CREDENCIALES -> HttpStatus.UNAUTHORIZED;
            case NO_HABILITADO -> HttpStatus.FORBIDDEN;
            case CONFLICTO -> HttpStatus.CONFLICT;
            case REGLA -> HttpStatus.UNPROCESSABLE_ENTITY;
        };
        return error(estado, e.getMessage(), e.getErrores());
    }

    /**
     * Registro inexistente.
     *
     * @param e excepción
     * @return error 404
     */
    @ExceptionHandler(NoEncontradoException.class)
    public ResponseEntity<ErrorDTO> manejarNoEncontrado(NoEncontradoException e) {
        return error(HttpStatus.NOT_FOUND, e.getMessage(), Map.of());
    }

    /**
     * Errores de Bean Validation en el cuerpo del pedido o en los filtros de búsqueda. Un valor que no se pudo
     * convertir se informa con un mensaje propio, no con el de Spring: letras en el legajo de CU14 dan el mismo
     * formato requerido que un legajo fuera de rango.
     *
     * @param e excepción
     * @return error 400 con el formato requerido de cada campo
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDTO> manejarValidacion(MethodArgumentNotValidException e) {
        Map<String, String> errores = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f -> agregar(errores, f.getField(),
                f.isBindingFailure() ? mensajeDeFormato(f.getField(), true) : f.getDefaultMessage()));
        e.getBindingResult().getGlobalErrors().forEach(g -> agregar(errores, g.getObjectName(), g.getDefaultMessage()));
        return error(HttpStatus.BAD_REQUEST, Mensajes.DATOS_INVALIDOS, errores);
    }

    /**
     * Errores de validación de parámetros (ruta, formulario o cuerpo) detectados por la validación de métodos.
     *
     * @param e excepción
     * @return error 400 con el formato requerido de cada campo
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorDTO> manejarValidacionParametros(HandlerMethodValidationException e) {
        Map<String, String> errores = new LinkedHashMap<>();
        for (ParameterValidationResult resultado : e.getParameterValidationResults()) {
            if (resultado instanceof ParameterErrors errs) {
                for (FieldError f : errs.getFieldErrors()) {
                    agregar(errores, f.getField(), f.getDefaultMessage());
                }
            } else {
                String nombre = resultado.getMethodParameter().getParameterName();
                resultado.getResolvableErrors().forEach(r -> agregar(errores, nombre, r.getDefaultMessage()));
            }
        }
        return error(HttpStatus.BAD_REQUEST, Mensajes.DATOS_INVALIDOS, errores);
    }

    /**
     * Restricciones de Bean Validation verificadas fuera de Spring MVC (por ejemplo, con {@code @Validated}
     * a nivel de clase). Se responde igual que un error de formato, no como un error inesperado.
     *
     * @param e excepción
     * @return error 400 con el formato requerido de cada parámetro
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorDTO> manejarRestricciones(ConstraintViolationException e) {
        Map<String, String> errores = new LinkedHashMap<>();
        for (ConstraintViolation<?> v : e.getConstraintViolations()) {
            String nombre = null;
            for (Path.Node nodo : v.getPropertyPath()) {
                nombre = nodo.getName();
            }
            agregar(errores, nombre, v.getMessage());
        }
        return error(HttpStatus.BAD_REQUEST, Mensajes.DATOS_INVALIDOS, errores);
    }

    /**
     * Cuerpo JSON ilegible o con un tipo incorrecto (por ejemplo, letras en el legajo).
     *
     * @param e excepción
     * @return error 400
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorDTO> manejarFormato(HttpMessageNotReadableException e) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (e.getCause() instanceof MismatchedInputException m && !m.getPath().isEmpty()) {
            String campo = m.getPath().get(m.getPath().size() - 1).getFieldName();
            if (campo != null) {
                errores.put(campo, mensajeDeFormato(campo, m instanceof InvalidFormatException));
            }
        }
        return error(HttpStatus.BAD_REQUEST, Mensajes.DATOS_INVALIDOS, errores);
    }

    /**
     * Parámetro de ruta o de consulta con tipo incorrecto.
     *
     * @param e excepción
     * @return error 400
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorDTO> manejarTipoParametro(MethodArgumentTypeMismatchException e) {
        return error(HttpStatus.BAD_REQUEST, Mensajes.DATOS_INVALIDOS, Map.of(e.getName(), mensajeDeFormato(e.getName(), true)));
    }

    /**
     * Falta un parámetro o un encabezado obligatorio.
     *
     * @param e excepción
     * @return error 400
     */
    @ExceptionHandler({MissingServletRequestParameterException.class, MissingRequestHeaderException.class})
    public ResponseEntity<ErrorDTO> manejarFaltante(Exception e) {
        String nombre = e instanceof MissingServletRequestParameterException p ? p.getParameterName()
                : ((MissingRequestHeaderException) e).getHeaderName();
        return error(HttpStatus.BAD_REQUEST, Mensajes.DATOS_INVALIDOS, Map.of(nombre, Mensajes.OBLIGATORIO));
    }

    /**
     * Archivo que supera el límite de multipart (6 MB): mismo mensaje que el gestor da a partir de 5 MB (CU36,
     * alt. 4.1).
     *
     * @param e excepción
     * @return error 400 con el formato requerido del archivo
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorDTO> manejarArchivoGrande(MaxUploadSizeExceededException e) {
        return error(HttpStatus.BAD_REQUEST, Mensajes.DATOS_INVALIDOS, Map.of("archivo", Mensajes.FORMATO_ARCHIVO));
    }

    /**
     * El Servicio de correo institucional no está disponible (CU01 y CU03, flujo de excepción).
     *
     * @param e excepción
     * @return error 503
     */
    @ExceptionHandler(CorreoNoDisponibleException.class)
    public ResponseEntity<ErrorDTO> manejarCorreo(CorreoNoDisponibleException e) {
        LOG.warn("No se pudo enviar un correo: {}", e.getCause() == null ? e.getMessage() : e.getCause().getMessage());
        return error(HttpStatus.SERVICE_UNAVAILABLE, Mensajes.CORREO_NO_DISPONIBLE, Map.of());
    }

    /**
     * Ruta inexistente.
     *
     * @param e excepción
     * @return error 404
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorDTO> manejarRutaInexistente(NoResourceFoundException e) {
        return error(HttpStatus.NOT_FOUND, "El recurso solicitado no existe.", Map.of());
    }

    /**
     * Método HTTP o tipo de contenido no admitido.
     *
     * @param e excepción
     * @return error 405 o 415
     */
    @ExceptionHandler({HttpRequestMethodNotSupportedException.class, HttpMediaTypeNotSupportedException.class})
    public ResponseEntity<ErrorDTO> manejarPedidoNoAdmitido(Exception e) {
        HttpStatus estado = e instanceof HttpRequestMethodNotSupportedException
                ? HttpStatus.METHOD_NOT_ALLOWED : HttpStatus.UNSUPPORTED_MEDIA_TYPE;
        return error(estado, "El pedido no es admitido por esta ruta.", Map.of());
    }

    /**
     * Error no previsto: se registra y se responde sin detalles internos.
     *
     * @param e excepción
     * @return error 500
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorDTO> manejarInesperado(Exception e) {
        LOG.error("Error no previsto", e);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, Mensajes.ERROR_INESPERADO, Map.of());
    }

    /** Conserva un mensaje por campo; si alguno es "obligatorio", ese tiene prioridad. */
    private static void agregar(Map<String, String> errores, String campo, String mensaje) {
        errores.merge(campo, mensaje, (anterior, nuevo) -> Mensajes.OBLIGATORIO.equals(nuevo) ? nuevo : anterior);
    }

    private static String mensajeDeFormato(String campo, boolean tipoIncorrecto) {
        if (campo != null && campo.toLowerCase().contains("legajo")) {
            return Mensajes.FORMATO_LEGAJO;
        }
        return tipoIncorrecto ? Mensajes.FORMATO_INVALIDO : Mensajes.DATOS_INVALIDOS;
    }

    private static ResponseEntity<ErrorDTO> error(HttpStatus estado, String mensaje, Map<String, String> errores) {
        return ResponseEntity.status(estado)
                .body(new ErrorDTO(estado.value(), mensaje, errores, LocalDateTime.now(ConfiguracionSeguridad.ZONA)));
    }
}
