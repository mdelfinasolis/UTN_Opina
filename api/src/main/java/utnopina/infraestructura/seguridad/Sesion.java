package utnopina.infraestructura.seguridad;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import utnopina.dominio.Usuario;

/**
 * Sesión abierta de un usuario (alumno o administrador). Guarda el momento del último pedido
 * para cerrarla por inactividad (RNF05).
 */
public class Sesion {

    private final String token;
    private volatile Usuario usuario;
    private volatile LocalDateTime ultimoAcceso;
    private final Clock reloj;

    /**
     * Abre una sesión con actividad en este momento.
     *
     * @param token   identificador de la sesión
     * @param usuario usuario autenticado
     * @param reloj   reloj del sistema (los tests usan uno fijo)
     */
    public Sesion(String token, Usuario usuario, Clock reloj) {
        this.token = token;
        this.usuario = usuario;
        this.reloj = reloj;
        this.ultimoAcceso = LocalDateTime.now(reloj);
    }

    /** Registra actividad: reinicia el plazo de inactividad. */
    public void registrarActividad() {
        this.ultimoAcceso = LocalDateTime.now(reloj);
    }

    /**
     * Indica si pasaron al menos {@code minutos} minutos desde el último pedido.
     *
     * @param minutos minutos de inactividad permitidos
     * @return {@code true} si la sesión venció
     */
    public boolean estaVencida(int minutos) {
        return !LocalDateTime.now(reloj).isBefore(ultimoAcceso.plus(Duration.ofMinutes(minutos)));
    }

    /** @return identificador de la sesión */
    public String getToken() {
        return token;
    }

    /** @return usuario autenticado */
    public Usuario getUsuario() {
        return usuario;
    }

    /** @return momento del último pedido */
    public LocalDateTime getUltimoAcceso() {
        return ultimoAcceso;
    }
}
