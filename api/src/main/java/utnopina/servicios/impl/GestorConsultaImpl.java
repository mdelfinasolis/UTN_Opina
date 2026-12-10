package utnopina.servicios.impl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import utnopina.dominio.AsignacionDocente;
import utnopina.dominio.Carrera;
import utnopina.dominio.CarreraMateria;
import utnopina.dominio.Docente;
import utnopina.dominio.Materia;
import utnopina.dominio.Opinion;
import utnopina.dto.AnioPlanDTO;
import utnopina.dto.CarreraDTO;
import utnopina.dto.DocenteMateriaDTO;
import utnopina.dto.MateriaDTO;
import utnopina.dto.PlanCarreraDTO;
import utnopina.dto.ValoracionDTO;
import utnopina.persistencia.dao.AsignacionDocenteDAO;
import utnopina.persistencia.dao.CarreraDAO;
import utnopina.persistencia.dao.CarreraMateriaDAO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.persistencia.dao.OpinionDAO;
import utnopina.servicios.IGestorConsulta;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

/**
 * Controlador GRASP de la consulta de opiniones: CU07 y CU08.
 *
 * <p>Las carreras, materias y docentes inactivos se incluyen con su estado, para la consulta
 * histórica (RF08). El cálculo y el mínimo de 3 opiniones están en {@link CalculadorValoracion}.</p>
 */
@Service
@DependsOn("configuracionPersistencia")
@Transactional(readOnly = true)
public class GestorConsultaImpl implements IGestorConsulta {

    private final CarreraDAO carreraDAO;
    private final CarreraMateriaDAO carreraMateriaDAO;
    private final AsignacionDocenteDAO asignacionDAO;
    private final OpinionDAO opinionDAO;
    private final CalculadorValoracion calculador;

    /**
     * Crea el gestor. Los DAO se obtienen de {@link DAOFactory#getInstancia()}.
     *
     * @param calculador cálculo del scoring y de la valoración
     */
    public GestorConsultaImpl(CalculadorValoracion calculador) {
        DAOFactory fabrica = DAOFactory.getInstancia();
        this.carreraDAO = fabrica.getCarreraDAO();
        this.carreraMateriaDAO = fabrica.getCarreraMateriaDAO();
        this.asignacionDAO = fabrica.getAsignacionDocenteDAO();
        this.opinionDAO = fabrica.getOpinionDAO();
        this.calculador = calculador;
    }

    @Override
    public List<CarreraDTO> listarCarreras() {
        return carreraDAO.listar().stream().map(GestorConsultaImpl::aDTO).toList();
    }

    @Override
    public PlanCarreraDTO consultarPlan(Long idCarrera) {
        Carrera carrera = buscarCarrera(idCarrera);
        List<CarreraMateria> asociaciones = carreraMateriaDAO.listarPorCarrera(idCarrera);
        if (asociaciones.isEmpty()) {
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.CARRERA_SIN_MATERIAS);
        }
        // El DAO las devuelve por año y por nombre (collation en español): se conserva ese orden.
        Map<Integer, List<MateriaDTO>> porAnio = new TreeMap<>();
        for (CarreraMateria cm : asociaciones) {
            porAnio.computeIfAbsent(cm.getAnioPlan(), a -> new ArrayList<>()).add(aDTO(cm.getMateria()));
        }
        List<AnioPlanDTO> anios = porAnio.entrySet().stream()
                .map(e -> new AnioPlanDTO(e.getKey(), List.copyOf(e.getValue())))
                .toList();
        return new PlanCarreraDTO(aDTO(carrera), anios);
    }

    @Override
    public List<DocenteMateriaDTO> listarDocentes(Long idCarrera, Long idMateria) {
        buscarAsociacion(idCarrera, idMateria);
        return docentesAsociados(idCarrera, idMateria).stream()
                .map(d -> {
                    List<Opinion> opiniones = opinionDAO.listarPorCombinacion(d.getDni(), idCarrera, idMateria);
                    Optional<Double> scoring = calculador.scoringGeneral(opiniones);
                    // Con menos de 3 opiniones no se informa ni el scoring ni la cantidad (RNF15, decisión 25).
                    return new DocenteMateriaDTO(d.getDni(), d.getApellidoYNombre(), d.estaActivo(),
                            scoring.orElse(null), scoring.isPresent() ? opiniones.size() : 0, scoring.isPresent());
                })
                .toList();
    }

    @Override
    public ValoracionDTO consultarValoracion(String dniDocente, Long idCarrera, Long idMateria) {
        buscarAsociacion(idCarrera, idMateria);
        boolean asociado = docentesAsociados(idCarrera, idMateria).stream()
                .anyMatch(d -> d.getDni().equals(dniDocente));
        if (!asociado) {
            throw new NoEncontradoException(Mensajes.DOCENTE_NO_ASOCIADO);
        }
        return calculador.calcular(opinionDAO.listarPorCombinacion(dniDocente, idCarrera, idMateria));
    }

    private Carrera buscarCarrera(Long idCarrera) {
        return carreraDAO.buscarPorId(idCarrera)
                .orElseThrow(() -> new NoEncontradoException(Mensajes.CARRERA_NO_ENCONTRADA));
    }

    private CarreraMateria buscarAsociacion(Long idCarrera, Long idMateria) {
        buscarCarrera(idCarrera);
        return carreraMateriaDAO.buscar(idCarrera, idMateria)
                .orElseThrow(() -> new NoEncontradoException(Mensajes.MATERIA_NO_ASOCIADA));
    }

    /**
     * Docentes con alguna asignación, activa o inactiva, en la combinación (decisión 27), sin repetir:
     * un docente desasignado y vuelto a asignar tiene dos asignaciones.
     */
    private List<Docente> docentesAsociados(Long idCarrera, Long idMateria) {
        Map<String, Docente> docentes = new LinkedHashMap<>();
        for (AsignacionDocente a : asignacionDAO.listarPorCarreraMateria(idCarrera, idMateria)) {
            docentes.putIfAbsent(a.getDocente().getDni(), a.getDocente());
        }
        return List.copyOf(docentes.values());
    }

    private static CarreraDTO aDTO(Carrera c) {
        return new CarreraDTO(c.getId(), c.getNombre(), c.getEstado().name());
    }

    private static MateriaDTO aDTO(Materia m) {
        return new MateriaDTO(m.getId(), m.getNombre(), m.getDescripcion(), List.of(), m.getEstado().name());
    }
}
