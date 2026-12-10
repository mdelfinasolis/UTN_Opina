package utnopina;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Punto de entrada de la API REST de UTN Opina (UTN – Facultad Regional Santa Fe).
 *
 * <p>La aplicación expone los casos de uso CU01–CU38 mediante controladores REST que delegan
 * en los gestores de la capa de servicios. La programación de tareas se habilita para el cierre
 * automático de sesiones inactivas (RNF05).</p>
 */
@SpringBootApplication
@EnableScheduling
public class UtnOpinaApplication {

    /**
     * Inicia la aplicación Spring Boot.
     *
     * @param args argumentos de línea de comandos
     */
    public static void main(String[] args) {
        SpringApplication.run(UtnOpinaApplication.class, args);
    }
}
