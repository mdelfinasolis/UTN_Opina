package utnopina.persistencia.jpa;

import jakarta.persistence.EntityManagerFactory;
import org.springframework.context.annotation.Configuration;
import utnopina.persistencia.dao.DAOFactory;

/**
 * Registra {@link DAOFactoryJPA} como la instancia única de {@link DAOFactory} al iniciar la aplicación.
 * Los gestores declaran {@code @DependsOn(ConfiguracionPersistencia.NOMBRE)} para crearse después.
 */
@Configuration(ConfiguracionPersistencia.NOMBRE)
public class ConfiguracionPersistencia {

    /** Nombre del bean, usado en {@code @DependsOn}. */
    public static final String NOMBRE = "configuracionPersistencia";

    /**
     * Crea la fábrica JPA y la registra en el Singleton.
     *
     * @param emf fábrica de administradores de entidades provista por Spring Boot
     */
    public ConfiguracionPersistencia(EntityManagerFactory emf) {
        DAOFactory.establecerInstancia(new DAOFactoryJPA(emf));
    }
}
