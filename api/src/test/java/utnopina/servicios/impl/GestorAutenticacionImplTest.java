package utnopina.servicios.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import utnopina.dominio.Administrador;
import utnopina.dominio.Alumno;
import utnopina.dto.CambioContrasenaDTO;
import utnopina.dto.CredencialesAdminDTO;
import utnopina.dto.CredencialesAlumnoDTO;
import utnopina.dto.SesionDTO;
import utnopina.infraestructura.seguridad.BCryptHasher;
import utnopina.infraestructura.seguridad.GestorSesion;
import utnopina.infraestructura.seguridad.ValidadorContrasena;
import utnopina.persistencia.dao.AdministradorDAO;
import utnopina.persistencia.dao.AlumnoDAO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.servicios.Mensajes;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

/** Flujos principales y alternativos de CU02, CU04 y CU13. */
@ExtendWith(MockitoExtension.class)
class GestorAutenticacionImplTest {

    @Mock
    private AlumnoDAO alumnoDAO;
    @Mock
    private AdministradorDAO administradorDAO;
    @Mock
    private GestorSesion sesiones;

    private final BCryptHasher hasher = new BCryptHasher(4);
    private GestorAutenticacionImpl gestor;
    private Alumno camila;
    private Administrador admin;

    @BeforeEach
    void crear() {
        DAOFactory fabrica = mock(DAOFactory.class);
        when(fabrica.getAlumnoDAO()).thenReturn(alumnoDAO);
        when(fabrica.getAdministradorDAO()).thenReturn(administradorDAO);
        DAOFactory.establecerInstancia(fabrica);
        gestor = new GestorAutenticacionImpl(hasher, new ValidadorContrasena(), sesiones);
        camila = new Alumno(24817, "44123456", "Camila", "Herrera", "cherrera@frsf.utn.edu.ar");
        camila.activarCuenta(hasher.hashear("Camila2026"));
        admin = new Administrador("admin.opina", hasher.hashear("Inicial2026"));
    }

    private static ReglaNegocioException regla(org.assertj.core.api.ThrowableAssert.ThrowingCallable c) {
        return catchThrowableOfType(ReglaNegocioException.class, c);
    }

    @Test
    void cu02IngresoCorrectoAbreSesionConElMenuPrincipal() {
        when(alumnoDAO.buscarPorId(24817)).thenReturn(Optional.of(camila));
        when(sesiones.crear(camila)).thenReturn("token-camila");
        SesionDTO sesion = gestor.iniciarSesionAlumno(new CredencialesAlumnoDTO(24817, "Camila2026"));
        assertThat(sesion.token()).isEqualTo("token-camila");
        assertThat(sesion.rol()).isEqualTo(Alumno.ROL);
        assertThat(sesion.nombreUsuario()).isEqualTo("Camila Herrera");
        assertThat(sesion.opcionesMenu()).containsExactly("Opiniones", "Cargar opinión", "Mis opiniones", "Usuario");
        assertThat(sesion.primerIngreso()).isFalse();
    }

    @Test
    void cu02Alt5CredencialesIncorrectas() {
        when(alumnoDAO.buscarPorId(24817)).thenReturn(Optional.of(camila));
        when(alumnoDAO.buscarPorId(99999)).thenReturn(Optional.empty());
        for (CredencialesAlumnoDTO c : new CredencialesAlumnoDTO[]{
                new CredencialesAlumnoDTO(24817, "camila2026"), new CredencialesAlumnoDTO(99999, "Camila2026")}) {
            ReglaNegocioException e = regla(() -> gestor.iniciarSesionAlumno(c));
            assertThat(e.getTipo()).isEqualTo(TipoError.CREDENCIALES);
            assertThat(e).hasMessage(Mensajes.CREDENCIALES_ALUMNO_INCORRECTAS);
        }
        verify(sesiones, never()).crear(any());
    }

    @Test
    void cu02Alt5CuentaPendienteNoTieneContrasena() {
        Alumno pendiente = new Alumno(25003, "45011987", "Lucía", "Ibarra", "libarra@frsf.utn.edu.ar");
        when(alumnoDAO.buscarPorId(25003)).thenReturn(Optional.of(pendiente));
        assertThat(regla(() -> gestor.iniciarSesionAlumno(new CredencialesAlumnoDTO(25003, "Lucia2026"))).getTipo())
                .isEqualTo(TipoError.CREDENCIALES);
    }

    @Test
    void cu02Alt6AlumnoInactivoConContrasenaCorrecta() {
        camila.desactivar();
        when(alumnoDAO.buscarPorId(24817)).thenReturn(Optional.of(camila));
        ReglaNegocioException e = regla(() -> gestor.iniciarSesionAlumno(new CredencialesAlumnoDTO(24817, "Camila2026")));
        assertThat(e.getTipo()).isEqualTo(TipoError.NO_HABILITADO);
        assertThat(e).hasMessage(Mensajes.ALUMNO_NO_HABILITADO);
        assertThat(regla(() -> gestor.iniciarSesionAlumno(new CredencialesAlumnoDTO(24817, "Otra2026"))).getTipo())
                .as("con la contraseña incorrecta se informan credenciales incorrectas (paso 5 antes que el 6)")
                .isEqualTo(TipoError.CREDENCIALES);
    }

    @Test
    void cu13PrimerIngresoIndicaQueDebeCambiarLaContrasena() {
        when(administradorDAO.buscarPorNombreUsuario("admin.opina")).thenReturn(Optional.of(admin));
        when(sesiones.crear(admin)).thenReturn("token-admin");
        SesionDTO sesion = gestor.iniciarSesionAdministrador(new CredencialesAdminDTO(" admin.opina ", "Inicial2026"));
        assertThat(sesion.primerIngreso()).isTrue();
        assertThat(sesion.rol()).isEqualTo(Administrador.ROL);
        assertThat(sesion.opcionesMenu()).hasSize(8).startsWith("Alumnos").endsWith("Importar datos");
    }

    @Test
    void cu13Alt5CredencialesIncorrectas() {
        when(administradorDAO.buscarPorNombreUsuario("admin.opina")).thenReturn(Optional.of(admin));
        ReglaNegocioException e = regla(() -> gestor.iniciarSesionAdministrador(new CredencialesAdminDTO("admin.opina", "Otra")));
        assertThat(e.getTipo()).isEqualTo(TipoError.CREDENCIALES);
        assertThat(e).hasMessage(Mensajes.CREDENCIALES_ADMIN_INCORRECTAS);
    }

    @Test
    void cu13Alt6CambioInicialActualizaLaBaseYLaSesion() {
        Administrador gestionado = new Administrador("admin.opina", admin.getContrasenaHash());
        when(sesiones.validar("token-admin")).thenReturn(Optional.of(admin));
        when(administradorDAO.buscarPorId(admin.getId())).thenReturn(Optional.of(gestionado));

        gestor.cambiarContrasenaInicial("token-admin", new CambioContrasenaDTO(null, "Admin2026", "Admin2026"));

        assertThat(gestionado.requiereCambioContrasena()).isFalse();
        assertThat(hasher.verificar("Admin2026", gestionado.getContrasenaHash())).isTrue();
        assertThat(admin.requiereCambioContrasena()).as("la copia guardada en la sesión").isFalse();
        verify(administradorDAO).actualizar(gestionado);
    }

    @Test
    void cu13Alt63FormatoInvalidoNoCambiaNada() {
        when(sesiones.validar("token-admin")).thenReturn(Optional.of(admin));
        ReglaNegocioException e = regla(() -> gestor.cambiarContrasenaInicial("token-admin",
                new CambioContrasenaDTO(null, "admin", "admin")));
        assertThat(e.getTipo()).isEqualTo(TipoError.VALIDACION);
        assertThat(admin.requiereCambioContrasena()).isTrue();
        verify(administradorDAO, never()).actualizar(any());
    }

    @Test
    void cambioInicialYaRealizadoSesionDeAlumnoOSesionVencida() {
        admin.registrarCambioInicial(hasher.hashear("Admin2026"));
        when(sesiones.validar("token-admin")).thenReturn(Optional.of(admin));
        when(sesiones.validar("token-camila")).thenReturn(Optional.of(camila));
        when(sesiones.validar("vencido")).thenReturn(Optional.empty());
        CambioContrasenaDTO c = new CambioContrasenaDTO(null, "Admin2027", "Admin2027");
        assertThat(regla(() -> gestor.cambiarContrasenaInicial("token-admin", c)).getTipo()).isEqualTo(TipoError.CONFLICTO);
        assertThat(regla(() -> gestor.cambiarContrasenaInicial("token-camila", c)).getTipo()).isEqualTo(TipoError.NO_HABILITADO);
        assertThat(regla(() -> gestor.cambiarContrasenaInicial("vencido", c)).getTipo()).isEqualTo(TipoError.CREDENCIALES);
    }

    @Test
    void cu04CerrarSesionDelegaEnElGestorDeSesiones() {
        gestor.cerrarSesion("token");
        verify(sesiones).cerrar("token");
    }
}
