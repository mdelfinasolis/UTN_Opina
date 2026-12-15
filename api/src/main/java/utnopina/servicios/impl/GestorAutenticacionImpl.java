package utnopina.servicios.impl;

import java.util.List;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import utnopina.dominio.Administrador;
import utnopina.dominio.Alumno;
import utnopina.dominio.EstadoCuenta;
import utnopina.dominio.Usuario;
import utnopina.dto.CambioContrasenaDTO;
import utnopina.dto.CredencialesAdminDTO;
import utnopina.dto.CredencialesAlumnoDTO;
import utnopina.dto.SesionDTO;
import utnopina.infraestructura.seguridad.GestorSesion;
import utnopina.infraestructura.seguridad.HasherContrasena;
import utnopina.infraestructura.seguridad.ValidadorContrasena;
import utnopina.persistencia.dao.AdministradorDAO;
import utnopina.persistencia.dao.AlumnoDAO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.servicios.IGestorAutenticacion;
import utnopina.servicios.Mensajes;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

/**
 * Controlador GRASP del ingreso y cierre de sesión: CU02, CU04 y CU13 (RF03).
 */
@Service
@DependsOn("configuracionPersistencia")
public class GestorAutenticacionImpl implements IGestorAutenticacion {

    /** Menú principal del alumno (RF03, CU02 paso 7). */
    public static final List<String> MENU_ALUMNO = List.of("Opiniones", "Cargar opinión", "Mis opiniones", "Usuario");

    /** Opciones del panel de administración (CU13, paso 7). */
    public static final List<String> MENU_ADMINISTRADOR = List.of("Alumnos", "Carreras", "Materias", "Docentes",
            "Asociaciones carrera-materia", "Materias en curso", "Asignaciones docentes", "Importar datos");

    private final AlumnoDAO alumnoDAO;
    private final AdministradorDAO administradorDAO;
    private final HasherContrasena hasher;
    private final ValidadorContrasena validador;
    private final GestorSesion sesiones;

    /**
     * Crea el gestor. Los DAO se obtienen de {@link DAOFactory#getInstancia()}.
     *
     * @param hasher    hash de contraseñas
     * @param validador reglas de contraseña de RF02
     * @param sesiones  registro de sesiones (Singleton)
     */
    public GestorAutenticacionImpl(HasherContrasena hasher, ValidadorContrasena validador, GestorSesion sesiones) {
        DAOFactory fabrica = DAOFactory.getInstancia();
        this.alumnoDAO = fabrica.getAlumnoDAO();
        this.administradorDAO = fabrica.getAdministradorDAO();
        this.hasher = hasher;
        this.validador = validador;
        this.sesiones = sesiones;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Primero se validan las credenciales (paso 5) y después el estado del alumno (paso 6): a un
     * alumno inactivo con la contraseña incorrecta se le informa "El legajo o la contraseña son incorrectos".
     * Una cuenta pendiente de activación no tiene contraseña, así que también da credenciales incorrectas.</p>
     */
    @Override
    @Transactional(readOnly = true)
    public SesionDTO iniciarSesionAlumno(CredencialesAlumnoDTO c) {
        Alumno alumno = alumnoDAO.buscarPorId(c.legajo())
                .filter(a -> a.getEstadoCuenta() == EstadoCuenta.ACTIVA)
                .filter(a -> a.verificarContrasena(c.contrasena(), hasher))
                .orElseThrow(() -> new ReglaNegocioException(TipoError.CREDENCIALES, Mensajes.CREDENCIALES_ALUMNO_INCORRECTAS));
        if (!alumno.estaActivo()) {
            throw new ReglaNegocioException(TipoError.NO_HABILITADO, Mensajes.ALUMNO_NO_HABILITADO);
        }
        String token = sesiones.crear(alumno);
        return new SesionDTO(token, alumno.getNombre() + " " + alumno.getApellido(), Alumno.ROL, MENU_ALUMNO, false);
    }

    @Override
    @Transactional(readOnly = true)
    public SesionDTO iniciarSesionAdministrador(CredencialesAdminDTO c) {
        Administrador admin = administradorDAO.buscarPorNombreUsuario(c.usuario().trim())
                .filter(a -> a.verificarContrasena(c.contrasena(), hasher))
                .orElseThrow(() -> new ReglaNegocioException(TipoError.CREDENCIALES, Mensajes.CREDENCIALES_ADMIN_INCORRECTAS));
        String token = sesiones.crear(admin);
        return new SesionDTO(token, admin.getNombreUsuario(), Administrador.ROL, MENU_ADMINISTRADOR,
                admin.requiereCambioContrasena());
    }

    /**
     * {@inheritDoc}
     *
     * <p>Actualiza la base y también el administrador guardado en la sesión, para que
     * {@code FiltroSesion} deje de limitarla al cambio de contraseña.</p>
     */
    @Override
    @Transactional
    public void cambiarContrasenaInicial(String token, CambioContrasenaDTO c) {
        Usuario usuario = sesiones.validar(token)
                .orElseThrow(() -> new ReglaNegocioException(TipoError.CREDENCIALES, Mensajes.SESION_EXPIRADA));
        if (!(usuario instanceof Administrador enSesion)) {
            throw new ReglaNegocioException(TipoError.NO_HABILITADO, Mensajes.ACCESO_DENEGADO);
        }
        if (!enSesion.requiereCambioContrasena()) {
            throw new ReglaNegocioException(TipoError.CONFLICTO, Mensajes.CAMBIO_INICIAL_YA_REALIZADO);
        }
        ControlContrasena.exigirFormato(validador, c);
        Administrador admin = administradorDAO.buscarPorId(enSesion.getId())
                .orElseThrow(() -> new ReglaNegocioException(TipoError.CREDENCIALES, Mensajes.SESION_EXPIRADA));
        String hash = hasher.hashear(c.nuevaContrasena());
        admin.registrarCambioInicial(hash);
        administradorDAO.actualizar(admin);
        enSesion.registrarCambioInicial(hash);
    }

    @Override
    public void cerrarSesion(String token) {
        sesiones.cerrar(token);
    }
}
