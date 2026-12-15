package utnopina.servicios.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import utnopina.dominio.AsignacionDocente;
import utnopina.dominio.CarreraMateria;
import utnopina.dominio.Docente;
import utnopina.dto.AsignacionDTO;
import utnopina.persistencia.dao.AsignacionDocenteDAO;
import utnopina.persistencia.dao.CarreraMateriaDAO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.persistencia.dao.DocenteDAO;
import utnopina.servicios.IGestorAsignacion;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

/**
 * Controlador GRASP de las asignaciones docentes: CU34 y CU35.
 *
 * <p>Una asignación desactivada no se reactiva: si el docente vuelve a dictar la materia se registra otra, y sus
 * opiniones vuelven a poder modificarse (CU35, observaciones).</p>
 */
@Service
@DependsOn("configuracionPersistencia")
@Transactional(readOnly = true)
public class GestorAsignacionImpl implements IGestorAsignacion {

    private final AsignacionDocenteDAO asignacionDAO;
    private final DocenteDAO docenteDAO;
    private final CarreraMateriaDAO carreraMateriaDAO;
    private final Clock reloj;

    /**
     * Crea el gestor con los DAO de {@link DAOFactory#getInstancia()}.
     *
     * @param reloj reloj de la aplicación (fechas de alta y de baja)
     */
    public GestorAsignacionImpl(Clock reloj) {
        DAOFactory fabrica = DAOFactory.getInstancia();
        this.asignacionDAO = fabrica.getAsignacionDocenteDAO();
        this.docenteDAO = fabrica.getDocenteDAO();
        this.carreraMateriaDAO = fabrica.getCarreraMateriaDAO();
        this.reloj = reloj;
    }

    @Override
    @Transactional
    public void asignar(AsignacionDTO a) {
        new ValidadorCampos()
                .obligatorio("idCarrera", a.idCarrera())
                .obligatorio("idMateria", a.idMateria())
                .dni("dniDocente", a.dniDocente())
                .lanzarSiHayErrores();
        String dni = a.dniDocente().trim();
        Docente docente = docenteDAO.buscarPorId(dni)
                .orElseThrow(() -> new NoEncontradoException(Mensajes.DOCENTE_NO_ENCONTRADO));
        if (!docente.estaActivo()) {
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.DOCENTE_INACTIVO);
        }
        CarreraMateria cm = carreraMateriaDAO.buscar(a.idCarrera(), a.idMateria())
                .filter(CarreraMateria::estaVigente)
                .orElseThrow(() -> new ReglaNegocioException(TipoError.REGLA, Mensajes.MATERIA_NO_DISPONIBLE));
        if (asignacionDAO.buscarActiva(dni, a.idCarrera(), a.idMateria()).isPresent()) {
            throw new ReglaNegocioException(TipoError.CONFLICTO, Mensajes.ASIGNACION_EXISTENTE);
        }
        asignacionDAO.guardar(new AsignacionDocente(docente, cm, LocalDate.now(reloj)));
    }

    @Override
    public List<AsignacionDTO> listarActivas(Long idCarrera, Long idMateria) {
        // El DAO las ordena por apellido y nombre del docente.
        List<AsignacionDTO> activas = asignacionDAO.listarActivas(idCarrera, idMateria).stream()
                .map(Conversores::asignacion)
                .toList();
        if (activas.isEmpty()) {
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.SIN_ASIGNACIONES_ACTIVAS);
        }
        return activas;
    }

    @Override
    @Transactional
    public void desactivar(Long idAsignacion) {
        AsignacionDocente asignacion = Optional.ofNullable(idAsignacion).flatMap(asignacionDAO::buscarPorId)
                .orElseThrow(() -> new NoEncontradoException(Mensajes.ASIGNACION_NO_ENCONTRADA));
        if (!asignacion.estaActiva()) {
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.ASIGNACION_INACTIVA);
        }
        asignacion.desactivar(LocalDate.now(reloj));
        asignacionDAO.actualizar(asignacion);
    }
}
