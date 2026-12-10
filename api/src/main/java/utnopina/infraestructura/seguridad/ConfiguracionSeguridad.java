package utnopina.infraestructura.seguridad;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Publica el reloj de la aplicación y el {@link GestorSesion} como beans, y cierra periódicamente
 * las sesiones inactivas (RNF05).
 */
@Configuration
public class ConfiguracionSeguridad {

    /** Zona horaria de la facultad, usada en fechas de tokens, opiniones y sesiones. */
    public static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");

    private final GestorSesion gestorSesion = GestorSesion.getInstancia();

    /**
     * Configura el Singleton de sesiones.
     *
     * @param minutos minutos de inactividad ({@code sesion.minutos-inactividad}, 30 por defecto)
     */
    public ConfiguracionSeguridad(@Value("${sesion.minutos-inactividad:30}") int minutos) {
        gestorSesion.configurarMinutosInactividad(minutos);
        gestorSesion.configurarReloj(Clock.system(ZONA));
    }

    /** @return reloj de la aplicación en la zona de la facultad */
    @Bean
    public Clock reloj() {
        return Clock.system(ZONA);
    }

    /** @return el Singleton de sesiones, para inyectarlo en gestores y filtros */
    @Bean
    public GestorSesion gestorSesion() {
        return gestorSesion;
    }

    /** Cierra cada minuto las sesiones que superaron el tiempo de inactividad. */
    @Scheduled(fixedRate = 60_000)
    public void expirarSesionesInactivas() {
        gestorSesion.expirarInactivas();
    }
}
