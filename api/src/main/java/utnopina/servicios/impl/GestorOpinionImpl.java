package utnopina.servicios.impl;

import java.text.Collator;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import utnopina.dominio.Alumno;
import utnopina.dominio.Carrera;
import utnopina.dominio.CarreraMateria;
import utnopina.dominio.Docente;
import utnopina.dominio.MateriaEnCurso;
import utnopina.dominio.Opinion;
import utnopina.dominio.Pregunta;
import utnopina.dominio.Respuesta;
import utnopina.dominio.RespuestaPuntuada;
import utnopina.dominio.RespuestaSiNo;
import utnopina.dominio.TipoPregunta;
import utnopina.dto.CarreraDTO;
import utnopina.dto.DocenteDTO;
import utnopina.dto.MateriaEnCursoDTO;
import utnopina.dto.OpinionDTO;
import utnopina.dto.OpinionPropiaDTO;
import utnopina.dto.RespuestaDTO;
import utnopina.persistencia.dao.AlumnoDAO;
import utnopina.persistencia.dao.AsignacionDocenteDAO;
import utnopina.persistencia.dao.CarreraMateriaDAO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.persistencia.dao.DocenteDAO;
import utnopina.persistencia.dao.MateriaEnCursoDAO;
import utnopina.persistencia.dao.OpinionDAO;
import utnopina.persistencia.dao.PreguntaDAO;
import utnopina.servicios.IGestorOpinion;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

/**
 * Controlador GRASP de las opiniones del alumno: CU09, CU10, CU11 y CU12.
 *
 * <p>La opinión queda asociada internamente al alumno (RF11), pero ninguna vista pública lo expone (RNF01).
 * Una opinión solo se registra o modifica si la carrera, la materia y el docente están activos y el docente
 * tiene una asignación activa en esa materia y carrera (RF10, RF13).</p>
 */
@Service
@DependsOn("configuracionPersistencia")
@Transactional(readOnly = true)
public class GestorOpinionImpl implements IGestorOpinion {

    private static final Collator COLLATOR = Collator.getInstance(Locale.of("es", "AR"));

    private final OpinionDAO opinionDAO;
    private final PreguntaDAO preguntaDAO;
    private final MateriaEnCursoDAO materiaEnCursoDAO;
    private final AsignacionDocenteDAO asignacionDAO;
    private final AlumnoDAO alumnoDAO;
    private final DocenteDAO docenteDAO;
    private final CarreraMateriaDAO carreraMateriaDAO;
    private final Clock reloj;

    /**
     * Crea el gestor. Los DAO se obtienen de {@link DAOFactory#getInstancia()}.
     *
     * @param reloj reloj de la aplicación (fecha de registro de la opinión)
     */
    public GestorOpinionImpl(Clock reloj) {
        DAOFactory fabrica = DAOFactory.getInstancia();
        this.opinionDAO = fabrica.getOpinionDAO();
        this.preguntaDAO = fabrica.getPreguntaDAO();
        this.materiaEnCursoDAO = fabrica.getMateriaEnCursoDAO();
        this.asignacionDAO = fabrica.getAsignacionDocenteDAO();
        this.alumnoDAO = fabrica.getAlumnoDAO();
        this.docenteDAO = fabrica.getDocenteDAO();
        this.carreraMateriaDAO = fabrica.getCarreraMateriaDAO();
        this.reloj = reloj;
    }

    // ------------------------------------------------------------------ CU09 y CU10

    @Override
    public List<MateriaEnCursoDTO> listarMateriasEnCurso(Integer legajo) {
        // El DAO las ordena por carrera y por materia (collation en español).
        return materiaEnCursoDAO.listarPorAlumno(legajo).stream()
                .filter(m -> m.getCarreraMateria().estaVigente())
                .map(GestorOpinionImpl::aDTO)
                .toList();
    }

    @Override
    public List<DocenteDTO> listarDocentesParaOpinar(Long idCarrera, Long idMateria) {
        // El DAO las ordena por apellido y nombre; un docente tiene a lo sumo una asignación activa por combinación.
        return asignacionDAO.listarActivas(idCarrera, idMateria).stream()
                .map(a -> a.getDocente())
                .filter(Docente::estaActivo)
                .map(d -> new DocenteDTO(d.getDni(), d.getNombre(), d.getApellido(), d.getEstado().name()))
                .toList();
    }

    @Override
    public boolean verificarOpinionExistente(Integer legajo, String dniDocente, Long idCarrera, Long idMateria) {
        return opinionDAO.existe(legajo, dniDocente, idCarrera, idMateria);
    }

    @Override
    @Transactional
    public void registrarOpinion(Integer legajo, OpinionDTO o) {
        exigirCombinacion(o);
        Alumno alumno = alumnoActivo(legajo);
        CarreraMateria cm = materiaEnCurso(legajo, o.idCarrera(), o.idMateria());
        Docente docente = docenteDAO.buscarPorId(o.dniDocente())
                .filter(Docente::estaActivo)
                .filter(d -> asignacionDAO.buscarActiva(d.getDni(), o.idCarrera(), o.idMateria()).isPresent())
                .orElseThrow(() -> new ReglaNegocioException(TipoError.REGLA, Mensajes.DOCENTE_SIN_ASIGNACION_ACTIVA));
        // CU09, paso 7: «include» CU10.
        if (verificarOpinionExistente(legajo, docente.getDni(), o.idCarrera(), o.idMateria())) {
            throw new ReglaNegocioException(TipoError.CONFLICTO, Mensajes.OPINION_EXISTENTE);
        }
        List<Respuesta> respuestas = respuestasValidas(o.respuestas());
        opinionDAO.guardar(new Opinion(alumno, docente, cm, LocalDateTime.now(reloj), respuestas));
    }

    // ------------------------------------------------------------------ CU11 y CU12

    @Override
    public List<OpinionPropiaDTO> consultarOpinionesPropias(Integer legajo, Long idCarrera) {
        return opinionDAO.listarPorAlumno(legajo).stream()
                .filter(o -> o.getCarreraMateria().getCarrera().getId().equals(idCarrera))
                .sorted(Comparator.comparingInt((Opinion o) -> o.getCarreraMateria().getAnioPlan())
                        .thenComparing(o -> o.getCarreraMateria().getMateria().getNombre(), COLLATOR)
                        .thenComparing(o -> o.getDocente().getApellidoYNombre(), COLLATOR))
                .map(o -> new OpinionPropiaDTO(o.getId(), o.getDocente().getApellidoYNombre(),
                        o.getCarreraMateria().getMateria().getNombre(), o.getCarreraMateria().getCarrera().getNombre(),
                        o.getCarreraMateria().getAnioPlan(), respuestasDTO(o), esModificable(o)))
                .toList();
    }

    @Override
    @Transactional
    public void modificarOpinion(Integer legajo, OpinionDTO o) {
        alumnoActivo(legajo);
        Opinion opinion = (o == null || o.idOpinion() == null ? null
                : opinionDAO.buscarPorId(o.idOpinion()).filter(op -> op.getAlumno().getLegajo().equals(legajo)).orElse(null));
        if (opinion == null) {
            throw new NoEncontradoException(Mensajes.OPINION_NO_ENCONTRADA);
        }
        if (!esModificable(opinion)) {
            throw new ReglaNegocioException(TipoError.REGLA, Mensajes.OPINION_NO_MODIFICABLE);
        }
        opinion.actualizarRespuestas(respuestasValidas(o.respuestas()));
        opinionDAO.actualizar(opinion);
    }

    @Override
    public List<CarreraDTO> listarCarrerasConOpiniones(Integer legajo) {
        return opinionDAO.listarPorAlumno(legajo).stream()
                .map(o -> o.getCarreraMateria().getCarrera())
                .collect(Collectors.toMap(Carrera::getId, Function.identity(), (a, b) -> a, LinkedHashMap::new))
                .values().stream()
                .sorted(Comparator.comparing(Carrera::getNombre, COLLATOR))
                .map(c -> new CarreraDTO(c.getId(), c.getNombre(), c.getEstado().name()))
                .toList();
    }

    // ------------------------------------------------------------------ reglas comunes

    /** La combinación es obligatoria; la interfaz siempre la envía. */
    private static void exigirCombinacion(OpinionDTO o) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (o == null || o.dniDocente() == null || o.dniDocente().isBlank()) {
            errores.put("dniDocente", Mensajes.OBLIGATORIO);
        }
        if (o == null || o.idCarrera() == null) {
            errores.put("idCarrera", Mensajes.OBLIGATORIO);
        }
        if (o == null || o.idMateria() == null) {
            errores.put("idMateria", Mensajes.OBLIGATORIO);
        }
        if (!errores.isEmpty()) {
            throw ReglaNegocioException.validacion(errores);
        }
    }

    private Alumno alumnoActivo(Integer legajo) {
        return alumnoDAO.buscarPorId(legajo)
                .filter(Alumno::estaActivo)
                .orElseThrow(() -> new ReglaNegocioException(TipoError.NO_HABILITADO, Mensajes.ALUMNO_NO_HABILITADO));
    }

    /** CU09, paso 2: la materia debe estar en curso para el alumno, con carrera y materia activas. */
    private CarreraMateria materiaEnCurso(Integer legajo, Long idCarrera, Long idMateria) {
        return carreraMateriaDAO.buscar(idCarrera, idMateria)
                .filter(CarreraMateria::estaVigente)
                .filter(cm -> materiaEnCursoDAO.existe(legajo, cm.getId()))
                .orElseThrow(() -> new ReglaNegocioException(TipoError.REGLA, Mensajes.MATERIA_NO_EN_CURSO));
    }

    /**
     * RF13: la carrera, la materia y el docente deben estar activos, y el docente debe tener una asignación activa
     * en la combinación (la original o una posterior: CU12, observaciones).
     */
    private boolean esModificable(Opinion o) {
        CarreraMateria cm = o.getCarreraMateria();
        Docente d = o.getDocente();
        return cm.estaVigente() && d.estaActivo()
                && asignacionDAO.buscarActiva(d.getDni(), cm.getCarrera().getId(), cm.getMateria().getId()).isPresent();
    }

    /**
     * CU09 paso 10 y CU12 paso 4: las 7 preguntas deben estar respondidas con un valor de su tipo. Los errores
     * se informan por pregunta ({@code pregunta1} a {@code pregunta7}, según su orden).
     */
    private List<Respuesta> respuestasValidas(List<RespuestaDTO> recibidas) {
        Map<Long, RespuestaDTO> porPregunta = recibidas == null ? Map.of() : recibidas.stream()
                .filter(Objects::nonNull)
                .filter(r -> r.idPregunta() != null)
                .collect(Collectors.toMap(RespuestaDTO::idPregunta, Function.identity(), (a, b) -> b));
        Map<String, String> errores = new LinkedHashMap<>();
        List<Respuesta> respuestas = new ArrayList<>();
        for (Pregunta p : preguntaDAO.listarOrdenadas()) {
            RespuestaDTO r = porPregunta.get(p.getId());
            String campo = "pregunta" + p.getOrden();
            if (p.getTipo() == TipoPregunta.PUNTUACION) {
                Integer aranias = r == null ? null : r.aranias();
                if (aranias == null) {
                    errores.put(campo, Mensajes.PREGUNTA_OBLIGATORIA);
                } else if (aranias < RespuestaPuntuada.MINIMO || aranias > RespuestaPuntuada.MAXIMO) {
                    errores.put(campo, Mensajes.ARANIAS_INVALIDAS);
                } else {
                    respuestas.add(new RespuestaPuntuada(p, aranias));
                }
            } else if (r == null || r.valorSiNo() == null) {
                errores.put(campo, Mensajes.PREGUNTA_OBLIGATORIA);
            } else {
                respuestas.add(new RespuestaSiNo(p, r.valorSiNo()));
            }
        }
        if (!errores.isEmpty()) {
            throw ReglaNegocioException.validacion(errores);
        }
        return respuestas;
    }

    private static List<RespuestaDTO> respuestasDTO(Opinion o) {
        return o.getRespuestas().stream()
                .sorted(Comparator.comparingInt(r -> r.getPregunta().getOrden()))
                .map(r -> r instanceof RespuestaPuntuada p
                        ? new RespuestaDTO(r.getPregunta().getId(), p.getAranias(), null)
                        : new RespuestaDTO(r.getPregunta().getId(), null, ((RespuestaSiNo) r).isValor()))
                .toList();
    }

    private static MateriaEnCursoDTO aDTO(MateriaEnCurso m) {
        CarreraMateria cm = m.getCarreraMateria();
        return new MateriaEnCursoDTO(m.getId(), m.getAlumno().getLegajo(), cm.getCarrera().getId(),
                cm.getCarrera().getNombre(), cm.getMateria().getId(), cm.getMateria().getNombre());
    }
}
