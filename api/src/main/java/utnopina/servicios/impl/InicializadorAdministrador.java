package utnopina.servicios.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import utnopina.dominio.Administrador;
import utnopina.infraestructura.seguridad.HasherContrasena;
import utnopina.persistencia.dao.AdministradorDAO;
import utnopina.persistencia.dao.DAOFactory;

/**
 * Crea la cuenta del administrador al poner en marcha el sistema, si todavía no existe ninguna
 * (CU13, observaciones). Queda con primer ingreso pendiente: la contraseña inicial debe cambiarse.
 */
@Component
@DependsOn("configuracionPersistencia")
public class InicializadorAdministrador implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(InicializadorAdministrador.class);

    private final AdministradorDAO administradorDAO;
    private final HasherContrasena hasher;
    private final String usuario;
    private final String contrasenaInicial;

    /**
     * Crea el inicializador.
     *
     * @param hasher            hash de contraseñas
     * @param usuario           nombre de usuario ({@code admin.usuario})
     * @param contrasenaInicial contraseña inicial ({@code admin.contrasena-inicial})
     */
    public InicializadorAdministrador(HasherContrasena hasher,
                                      @Value("${admin.usuario}") String usuario,
                                      @Value("${admin.contrasena-inicial}") String contrasenaInicial) {
        this.administradorDAO = DAOFactory.getInstancia().getAdministradorDAO();
        this.hasher = hasher;
        this.usuario = usuario;
        this.contrasenaInicial = contrasenaInicial;
    }

    /**
     * Crea el administrador si no hay ninguno.
     *
     * @param args argumentos de la aplicación (no se usan)
     */
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (administradorDAO.listar().isEmpty()) {
            administradorDAO.guardar(new Administrador(usuario, hasher.hashear(contrasenaInicial)));
            LOG.info("Se creó el administrador '{}' con la contraseña inicial configurada (debe cambiarse en el primer ingreso).", usuario);
        }
    }
}
