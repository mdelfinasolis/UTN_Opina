package utnopina.presentacion;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import utnopina.dominio.Administrador;
import utnopina.dominio.Alumno;
import utnopina.dominio.Usuario;
import utnopina.dto.ErrorDTO;
import utnopina.infraestructura.seguridad.ConfiguracionSeguridad;
import utnopina.infraestructura.seguridad.GestorSesion;
import utnopina.servicios.Mensajes;

/**
 * Intercepting Filter: antes de llegar a cada controlador verifica la sesión y el rol que exige la ruta.
 *
 * <ul>
 *   <li>{@code /api/admin/**} (salvo el ingreso) exige una sesión de administrador. Mientras el
 *       administrador no cambie la contraseña inicial, solo puede usar {@code /api/admin/acceso/contrasena-inicial}
 *       (CU13, alt. 6). El cierre de sesión es público y siempre está disponible.</li>
 *   <li>{@code /api/perfil}, {@code /api/consultas}, {@code /api/opiniones} y {@code /api/mis-opiniones}
 *       exigen una sesión de alumno.</li>
 *   <li>El resto ({@code /api/acceso/**}, Swagger) es público.</li>
 * </ul>
 *
 * <p>Si la sesión es válida, el usuario y el token quedan en los atributos {@link #ATRIBUTO_USUARIO}
 * y {@link #ATRIBUTO_TOKEN} del pedido. Cada pedido válido registra actividad en la sesión (RNF05).</p>
 */
public class FiltroSesion implements Filter {

    /** Atributo del pedido con el {@link Usuario} autenticado. */
    public static final String ATRIBUTO_USUARIO = "utnopina.usuario";
    /** Atributo del pedido con el token de la sesión. */
    public static final String ATRIBUTO_TOKEN = "utnopina.token";

    private static final String PREFIJO_BEARER = "Bearer ";
    private static final String RUTA_ADMIN = "/api/admin/";
    private static final String RUTA_INGRESO_ADMIN = "/api/admin/acceso/ingreso";
    private static final String RUTA_CAMBIO_INICIAL = "/api/admin/acceso/contrasena-inicial";
    private static final List<String> RUTAS_ALUMNO =
            List.of("/api/perfil", "/api/consultas", "/api/opiniones", "/api/mis-opiniones");

    private final GestorSesion sesiones;
    private final ObjectMapper json;

    /**
     * Crea el filtro.
     *
     * @param sesiones registro de sesiones (Singleton)
     * @param json     serializador JSON para las respuestas de error
     */
    public FiltroSesion(GestorSesion sesiones, ObjectMapper json) {
        this.sesiones = sesiones;
        this.json = json;
    }

    /**
     * Verifica la sesión y el rol del pedido.
     *
     * @param solicitud pedido HTTP
     * @param respuesta respuesta HTTP
     * @param cadena    resto de la cadena de filtros
     * @throws IOException      si falla la escritura de la respuesta
     * @throws ServletException si falla el resto de la cadena
     */
    @Override
    public void doFilter(ServletRequest solicitud, ServletResponse respuesta, FilterChain cadena)
            throws IOException, ServletException {
        HttpServletRequest pedido = (HttpServletRequest) solicitud;
        HttpServletResponse salida = (HttpServletResponse) respuesta;
        String ruta = ruta(pedido);
        Optional<String> rolRequerido = "OPTIONS".equalsIgnoreCase(pedido.getMethod())
                ? Optional.empty() : requiereRol(ruta);
        if (rolRequerido.isEmpty()) {
            cadena.doFilter(solicitud, respuesta);
            return;
        }
        String token = extraerToken(pedido.getHeader(HttpHeaders.AUTHORIZATION));
        if (token == null) {
            responderError(salida, HttpStatus.UNAUTHORIZED, Mensajes.SESION_REQUERIDA);
            return;
        }
        Optional<Usuario> usuario = sesiones.validar(token);
        if (usuario.isEmpty()) {
            responderError(salida, HttpStatus.UNAUTHORIZED, Mensajes.SESION_EXPIRADA);
            return;
        }
        if (!rolRequerido.get().equals(usuario.get().getRol())) {
            responderError(salida, HttpStatus.FORBIDDEN, Mensajes.ACCESO_DENEGADO);
            return;
        }
        if (usuario.get() instanceof Administrador admin && admin.requiereCambioContrasena()
                && !RUTA_CAMBIO_INICIAL.equals(ruta)) {
            responderError(salida, HttpStatus.FORBIDDEN, Mensajes.CAMBIO_INICIAL_OBLIGATORIO);
            return;
        }
        pedido.setAttribute(ATRIBUTO_USUARIO, usuario.get());
        pedido.setAttribute(ATRIBUTO_TOKEN, token);
        cadena.doFilter(solicitud, respuesta);
    }

    /**
     * Indica qué rol exige una ruta.
     *
     * @param ruta ruta del pedido, sin el contexto de la aplicación
     * @return el rol requerido, o vacío si la ruta es pública
     */
    Optional<String> requiereRol(String ruta) {
        if (RUTA_INGRESO_ADMIN.equals(ruta)) {
            return Optional.empty();
        }
        if (ruta.startsWith(RUTA_ADMIN)) {
            return Optional.of(Administrador.ROL);
        }
        boolean deAlumno = RUTAS_ALUMNO.stream().anyMatch(r -> ruta.equals(r) || ruta.startsWith(r + "/"));
        return deAlumno ? Optional.of(Alumno.ROL) : Optional.empty();
    }

    /**
     * Obtiene el token de un encabezado {@code Authorization: Bearer <token>}.
     *
     * @param encabezado valor del encabezado (puede ser nulo)
     * @return el token, o {@code null} si no hay
     */
    static String extraerToken(String encabezado) {
        if (encabezado == null || !encabezado.regionMatches(true, 0, PREFIJO_BEARER, 0, PREFIJO_BEARER.length())) {
            return null;
        }
        String token = encabezado.substring(PREFIJO_BEARER.length()).trim();
        return token.isEmpty() ? null : token;
    }

    /** Ruta normalizada por el contenedor (sin contexto, sin "//" ni parámetros de ruta). */
    private static String ruta(HttpServletRequest pedido) {
        String ruta = pedido.getServletPath();
        if (pedido.getPathInfo() != null) {
            ruta += pedido.getPathInfo();
        }
        return ruta;
    }

    private void responderError(HttpServletResponse salida, HttpStatus estado, String mensaje) throws IOException {
        salida.setStatus(estado.value());
        salida.setContentType(MediaType.APPLICATION_JSON_VALUE);
        salida.setCharacterEncoding(StandardCharsets.UTF_8.name());
        ErrorDTO error = new ErrorDTO(estado.value(), mensaje, Map.of(),
                LocalDateTime.now(ConfiguracionSeguridad.ZONA));
        json.writeValue(salida.getOutputStream(), error);
    }
}
