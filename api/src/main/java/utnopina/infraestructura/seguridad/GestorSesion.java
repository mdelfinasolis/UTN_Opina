package utnopina.infraestructura.seguridad;

import java.time.Clock;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import utnopina.dominio.Alumno;
import utnopina.dominio.Usuario;

/**
 * Registro único de sesiones abiertas (Singleton). Las sesiones se guardan en memoria y se cierran
 * después de 30 minutos sin actividad (RNF05): al validarlas y, periódicamente, con {@link #expirarInactivas()}.
 */
public final class GestorSesion {

    /** Minutos de inactividad de RNF05. */
    public static final int MINUTOS_INACTIVIDAD = 30;

    private static final GestorSesion INSTANCIA = new GestorSesion(Clock.systemDefaultZone(), MINUTOS_INACTIVIDAD);

    private final Map<String, Sesion> sesiones = new ConcurrentHashMap<>();
    private final GeneradorToken generador = new GeneradorToken();
    private volatile Clock reloj;
    private volatile int minutosInactividad;

    /**
     * Constructor para el Singleton y para los tests, que usan un reloj controlado.
     *
     * @param reloj              reloj del sistema
     * @param minutosInactividad minutos de inactividad permitidos
     */
    GestorSesion(Clock reloj, int minutosInactividad) {
        this.reloj = reloj;
        this.minutosInactividad = minutosInactividad;
    }

    /** @return la única instancia */
    public static GestorSesion getInstancia() {
        return INSTANCIA;
    }

    /**
     * Abre una sesión para el usuario.
     *
     * @param u usuario autenticado
     * @return token de la sesión (64 caracteres hexadecimales)
     */
    public String crear(Usuario u) {
        String token = generador.tokenSeguro();
        sesiones.put(token, new Sesion(token, u, reloj));
        return token;
    }

    /**
     * Valida un token. Si la sesión sigue vigente registra la actividad; si venció, la cierra.
     *
     * @param token token recibido
     * @return el usuario de la sesión, o vacío si no existe o venció
     */
    public Optional<Usuario> validar(String token) {
        if (token == null) {
            return Optional.empty();
        }
        Sesion sesion = sesiones.get(token);
        if (sesion == null) {
            return Optional.empty();
        }
        if (sesion.estaVencida(minutosInactividad)) {
            sesiones.remove(token, sesion);
            return Optional.empty();
        }
        sesion.registrarActividad();
        return Optional.of(sesion.getUsuario());
    }

    /**
     * Cierra la sesión (CU04). Si no existe, no hace nada.
     *
     * @param token token de la sesión
     */
    public void cerrar(String token) {
        if (token != null) {
            sesiones.remove(token);
        }
    }

    /**
     * Cierra todas las sesiones abiertas de un alumno (D25: al desactivarlo en CU17 deja de poder usar
     * el sistema de inmediato, no al vencer su sesión).
     *
     * @param legajo legajo del alumno
     */
    public void cerrarSesionesDe(Integer legajo) {
        if (legajo == null) {
            return;
        }
        String identificador = String.valueOf(legajo);
        sesiones.values().removeIf(s -> Alumno.ROL.equals(s.getUsuario().getRol())
                && identificador.equals(s.getUsuario().getIdentificador()));
    }

    /** Cierra todas las sesiones que superaron el tiempo de inactividad. */
    public void expirarInactivas() {
        sesiones.values().removeIf(s -> s.estaVencida(minutosInactividad));
    }

    /**
     * Cambia los minutos de inactividad (se configura al iniciar con {@code sesion.minutos-inactividad}).
     *
     * @param minutos minutos permitidos, mayor que cero
     */
    public void configurarMinutosInactividad(int minutos) {
        if (minutos <= 0) {
            throw new IllegalArgumentException("Los minutos de inactividad deben ser positivos");
        }
        this.minutosInactividad = minutos;
    }

    /**
     * Cambia el reloj (se configura al iniciar con la zona horaria de la aplicación).
     *
     * @param reloj reloj a usar
     */
    public void configurarReloj(Clock reloj) {
        this.reloj = reloj;
    }

    /** @return minutos de inactividad permitidos */
    public int getMinutosInactividad() {
        return minutosInactividad;
    }

    /** @return cantidad de sesiones abiertas */
    public int cantidadSesiones() {
        return sesiones.size();
    }
}
