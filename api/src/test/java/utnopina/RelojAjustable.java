package utnopina;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Reloj para pruebas que se puede adelantar a voluntad (vencimientos de 15 y 30 minutos).
 */
public class RelojAjustable extends Clock {

    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");
    private Instant instante;

    /**
     * Crea el reloj en una fecha y hora local de Argentina.
     *
     * @param inicio fecha y hora inicial
     */
    public RelojAjustable(LocalDateTime inicio) {
        this.instante = inicio.atZone(ZONA).toInstant();
    }

    /**
     * Adelanta el reloj.
     *
     * @param duracion tiempo a adelantar
     */
    public void avanzar(Duration duracion) {
        instante = instante.plus(duracion);
    }

    /** @return fecha y hora local actual del reloj */
    public LocalDateTime ahora() {
        return LocalDateTime.ofInstant(instante, ZONA);
    }

    @Override
    public ZoneId getZone() {
        return ZONA;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return this;
    }

    @Override
    public Instant instant() {
        return instante;
    }
}
