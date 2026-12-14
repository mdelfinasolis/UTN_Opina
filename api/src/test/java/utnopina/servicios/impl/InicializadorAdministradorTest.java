package utnopina.servicios.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import utnopina.dominio.Administrador;
import utnopina.infraestructura.seguridad.BCryptHasher;
import utnopina.persistencia.dao.AdministradorDAO;
import utnopina.persistencia.dao.DAOFactory;

/** CU13, observaciones: la cuenta del administrador se crea al poner en marcha el sistema (decisión 44). */
class InicializadorAdministradorTest {

    private final BCryptHasher hasher = new BCryptHasher(4);
    private AdministradorDAO administradorDAO;
    private InicializadorAdministrador inicializador;

    @BeforeEach
    void preparar() {
        administradorDAO = mock(AdministradorDAO.class);
        DAOFactory fabrica = mock(DAOFactory.class);
        when(fabrica.getAdministradorDAO()).thenReturn(administradorDAO);
        DAOFactory.establecerInstancia(fabrica);
        inicializador = new InicializadorAdministrador(hasher, "admin.opina", "Inicial2026");
    }

    @Test
    void sinAdministradoresCreaUnoQueDebeCambiarLaContrasena() {
        when(administradorDAO.listar()).thenReturn(List.of());
        inicializador.run();
        ArgumentCaptor<Administrador> creado = ArgumentCaptor.forClass(Administrador.class);
        verify(administradorDAO).guardar(creado.capture());
        assertThat(creado.getValue().getNombreUsuario()).isEqualTo("admin.opina");
        assertThat(creado.getValue().requiereCambioContrasena()).isTrue();
        assertThat(hasher.verificar("Inicial2026", creado.getValue().getContrasenaHash())).isTrue();
    }

    @Test
    void siYaHayUnAdministradorNoCreaOtro() {
        when(administradorDAO.listar()).thenReturn(List.of(new Administrador("admin.opina", "hash")));
        inicializador.run();
        verify(administradorDAO, never()).guardar(any());
    }
}
