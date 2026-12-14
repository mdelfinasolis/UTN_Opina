package utnopina.servicios.impl;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import utnopina.dominio.Carrera;
import utnopina.dominio.CarreraMateria;
import utnopina.dominio.Materia;
import utnopina.dto.AsociacionCarreraMateriaDTO;
import utnopina.persistencia.dao.CarreraDAO;
import utnopina.persistencia.dao.CarreraMateriaDAO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.persistencia.dao.MateriaDAO;
import utnopina.servicios.IGestorPlanEstudio;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

/**
 * Controlador GRASP del plan de estudios: CU30 y CU31, y las materias activas de una carrera que usan CU32,
 * CU34 y CU35 (D9).
 *
 * <p>La asociación se identifica por carrera y materia; el único dato modificable es el año del plan.</p>
 */
@Service
@DependsOn("configuracionPersistencia")
@Transactional(readOnly = true)
public class GestorPlanEstudioImpl implements IGestorPlanEstudio {

    private static final Comparator<CarreraMateria> POR_MATERIA =
            Conversores.alfabeticoPor(cm -> cm.getMateria().getNombre());

    private final CarreraMateriaDAO carreraMateriaDAO;
    private final CarreraDAO carreraDAO;
    private final MateriaDAO materiaDAO;

    /** Crea el gestor con los DAO de {@link DAOFactory#getInstancia()}. */
    public GestorPlanEstudioImpl() {
        DAOFactory fabrica = DAOFactory.getInstancia();
        this.carreraMateriaDAO = fabrica.getCarreraMateriaDAO();
        this.carreraDAO = fabrica.getCarreraDAO();
        this.materiaDAO = fabrica.getMateriaDAO();
    }

    @Override
    @Transactional
    public void asociar(AsociacionCarreraMateriaDTO a) {
        new ValidadorCampos()
                .obligatorio("idCarrera", a.idCarrera())
                .obligatorio("idMateria", a.idMateria())
                .anioPlan("anioPlan", a.anioPlan())
                .lanzarSiHayErrores();
        Carrera carrera = carreraActiva(a.idCarrera());
        Materia materia = materiaDAO.buscarPorId(a.idMateria())
                .orElseThrow(() -> new NoEncontradoException(Mensajes.MATERIA_NO_ENCONTRADA));
        if (!materia.estaActiva()) {
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.MATERIA_INACTIVA);
        }
        if (carreraMateriaDAO.buscar(carrera.getId(), materia.getId()).isPresent()) {
            throw new ReglaNegocioException(TipoError.CONFLICTO, Mensajes.ASOCIACION_EXISTENTE);
        }
        carreraMateriaDAO.guardar(new CarreraMateria(carrera, materia, a.anioPlan()));
    }

    @Override
    public List<AsociacionCarreraMateriaDTO> listarAsociaciones(Long idCarrera) {
        carreraActiva(idCarrera);
        List<AsociacionCarreraMateriaDTO> asociaciones = carreraMateriaDAO.listarPorCarrera(idCarrera).stream()
                .sorted(Comparator.comparingInt(CarreraMateria::getAnioPlan).thenComparing(POR_MATERIA))
                .map(Conversores::asociacion)
                .toList();
        if (asociaciones.isEmpty()) {
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.CARRERA_SIN_ASOCIACIONES);
        }
        return asociaciones;
    }

    @Override
    @Transactional
    public void modificarAnio(AsociacionCarreraMateriaDTO a) {
        new ValidadorCampos()
                .obligatorio("idCarrera", a.idCarrera())
                .obligatorio("idMateria", a.idMateria())
                .anioPlan("anioPlan", a.anioPlan())
                .lanzarSiHayErrores();
        carreraActiva(a.idCarrera());
        CarreraMateria asociacion = carreraMateriaDAO.buscar(a.idCarrera(), a.idMateria())
                .orElseThrow(() -> new NoEncontradoException(Mensajes.ASOCIACION_NO_ENCONTRADA));
        asociacion.modificarAnio(a.anioPlan());
        carreraMateriaDAO.actualizar(asociacion);
    }

    @Override
    public List<AsociacionCarreraMateriaDTO> listarMateriasActivas(Long idCarrera) {
        carreraActiva(idCarrera);
        List<AsociacionCarreraMateriaDTO> activas = carreraMateriaDAO.listarPorCarrera(idCarrera).stream()
                .filter(cm -> cm.getMateria().estaActiva())
                .sorted(POR_MATERIA)
                .map(Conversores::asociacion)
                .toList();
        if (activas.isEmpty()) {
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.CARRERA_SIN_MATERIAS_ACTIVAS);
        }
        return activas;
    }

    private Carrera carreraActiva(Long idCarrera) {
        Carrera carrera = Optional.ofNullable(idCarrera).flatMap(carreraDAO::buscarPorId)
                .orElseThrow(() -> new NoEncontradoException(Mensajes.CARRERA_NO_ENCONTRADA));
        if (!carrera.estaActiva()) {
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.CARRERA_INACTIVA);
        }
        return carrera;
    }
}
