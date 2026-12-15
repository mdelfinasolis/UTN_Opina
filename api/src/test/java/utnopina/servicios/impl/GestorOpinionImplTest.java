package utnopina.servicios.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import utnopina.RelojAjustable;
import utnopina.dominio.Alumno;
import utnopina.dominio.AsignacionDocente;
import utnopina.dominio.Carrera;
import utnopina.dominio.CarreraMateria;
import utnopina.dominio.Docente;
import utnopina.dominio.Materia;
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
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

@ExtendWith(MockitoExtension.class)
class GestorOpinionImplTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 14, 10, 30);
    private static final Integer LEGAJO = 24817;

    @Mock
    private OpinionDAO opinionDAO;
    @Mock
    private PreguntaDAO preguntaDAO;
    @Mock
    private MateriaEnCursoDAO materiaEnCursoDAO;
    @Mock
    private AsignacionDocenteDAO asignacionDAO;
    @Mock
    private AlumnoDAO alumnoDAO;
    @Mock
    private DocenteDAO docenteDAO;
    @Mock
    private CarreraMateriaDAO carreraMateriaDAO;

    private GestorOpinionImpl gestor;

    private final List<Pregunta> preguntas = new ArrayList<>();
    private Alumno camila;
    private Carrera isi;
    private Carrera industrial;
    private Materia bases;
    private Materia disenio;
    private CarreraMateria isiBases;
    private CarreraMateria isiDisenio;
    private CarreraMateria indBases;
    private Docente gomez;
    private Docente paredes;

    private static <T> T conId(T entidad, Object id) {
        ReflectionTestUtils.setField(entidad, id instanceof String ? "dni" : "id", id);
        return entidad;
    }

    @BeforeEach
    void crear() {
        DAOFactory fabrica = mock(DAOFactory.class);
        when(fabrica.getOpinionDAO()).thenReturn(opinionDAO);
        when(fabrica.getPreguntaDAO()).thenReturn(preguntaDAO);
        when(fabrica.getMateriaEnCursoDAO()).thenReturn(materiaEnCursoDAO);
        when(fabrica.getAsignacionDocenteDAO()).thenReturn(asignacionDAO);
        when(fabrica.getAlumnoDAO()).thenReturn(alumnoDAO);
        when(fabrica.getDocenteDAO()).thenReturn(docenteDAO);
        when(fabrica.getCarreraMateriaDAO()).thenReturn(carreraMateriaDAO);
        DAOFactory.establecerInstancia(fabrica);
        gestor = new GestorOpinionImpl(new RelojAjustable(AHORA));

        for (int orden = 1; orden <= 7; orden++) {
            boolean siNo = orden == 1 || orden == 7;
            preguntas.add(conId(new Pregunta(orden, "Pregunta " + orden, siNo ? TipoPregunta.SI_NO : TipoPregunta.PUNTUACION,
                    siNo ? null : "Característica " + orden), (long) orden));
        }
        lenient().when(preguntaDAO.listarOrdenadas()).thenReturn(preguntas);

        camila = new Alumno(LEGAJO, "44123456", "Camila", "Herrera", "cherrera@frsf.utn.edu.ar");
        isi = conId(new Carrera("Ingeniería en Sistemas de Información"), 1L);
        industrial = conId(new Carrera("Ingeniería Industrial"), 2L);
        bases = conId(new Materia("Bases de Datos", null), 12L);
        disenio = conId(new Materia("Diseño de Sistemas de Información", null), 11L);
        isiBases = conId(new CarreraMateria(isi, bases, 3), 100L);
        isiDisenio = conId(new CarreraMateria(isi, disenio, 3), 101L);
        indBases = conId(new CarreraMateria(industrial, bases, 2), 102L);
        gomez = new Docente("27456123", "Laura", "Gómez");
        paredes = new Docente("29123789", "Sofía", "Paredes");
        lenient().when(alumnoDAO.buscarPorId(LEGAJO)).thenReturn(Optional.of(camila));
    }

    private static List<RespuestaDTO> respuestasCompletas() {
        return List.of(new RespuestaDTO(1L, null, true), new RespuestaDTO(2L, 5, null), new RespuestaDTO(3L, 4, null),
                new RespuestaDTO(4L, 4, null), new RespuestaDTO(5L, 3, null), new RespuestaDTO(6L, 4, null),
                new RespuestaDTO(7L, null, false));
    }

    private OpinionDTO opinionSobreGomez(List<RespuestaDTO> respuestas) {
        return new OpinionDTO(null, gomez.getDni(), bases.getId(), isi.getId(), respuestas);
    }

    private Opinion opinionGuardada(long id, Alumno autor, Docente docente, CarreraMateria cm) {
        List<Respuesta> respuestas = new ArrayList<>();
        for (Pregunta p : preguntas) {
            respuestas.add(p.getTipo() == TipoPregunta.SI_NO ? new RespuestaSiNo(p, true) : new RespuestaPuntuada(p, 3));
        }
        // Se agregan en orden inverso para comprobar que la consulta las devuelve en el orden del cuestionario.
        java.util.Collections.reverse(respuestas);
        return conId(new Opinion(autor, docente, cm, AHORA.minusDays(30), respuestas), id);
    }

    private void cursa(CarreraMateria cm) {
        lenient().when(carreraMateriaDAO.buscar(cm.getCarrera().getId(), cm.getMateria().getId())).thenReturn(Optional.of(cm));
        lenient().when(materiaEnCursoDAO.existe(LEGAJO, cm.getId())).thenReturn(true);
    }

    private void asignado(Docente d, CarreraMateria cm) {
        lenient().when(asignacionDAO.buscarActiva(d.getDni(), cm.getCarrera().getId(), cm.getMateria().getId()))
                .thenReturn(Optional.of(new AsignacionDocente(d, cm, LocalDate.of(2026, 3, 1))));
    }

    @Nested
    class CU09Listados {

        @Test
        void materiasEnCursoSoloConCarreraYMateriaActivas() {
            Materia inactiva = conId(new Materia("Sistemas de Gestión", null), 23L);
            inactiva.desactivar();
            when(materiaEnCursoDAO.listarPorAlumno(LEGAJO)).thenReturn(List.of(
                    conId(new MateriaEnCurso(camila, isiBases, LocalDate.of(2026, 3, 10)), 1L),
                    conId(new MateriaEnCurso(camila, conId(new CarreraMateria(isi, inactiva, 5), 103L), LocalDate.of(2026, 3, 10)), 2L),
                    conId(new MateriaEnCurso(camila, indBases, LocalDate.of(2026, 3, 10)), 3L)));

            assertThat(gestor.listarMateriasEnCurso(LEGAJO)).containsExactly(
                    new MateriaEnCursoDTO(1L, LEGAJO, 1L, "Ingeniería en Sistemas de Información", 12L, "Bases de Datos"),
                    new MateriaEnCursoDTO(3L, LEGAJO, 2L, "Ingeniería Industrial", 12L, "Bases de Datos"));
        }

        @Test
        void docentesSoloActivosConAsignacionActiva() {
            Docente inactivo = new Docente("20147852", "Hugo", "Benítez");
            inactivo.desactivar();
            when(asignacionDAO.listarActivas(1L, 12L)).thenReturn(List.of(
                    new AsignacionDocente(inactivo, isiBases, LocalDate.of(2024, 3, 1)),
                    new AsignacionDocente(gomez, isiBases, LocalDate.of(2024, 3, 1))));

            assertThat(gestor.listarDocentesParaOpinar(1L, 12L))
                    .containsExactly(new DocenteDTO("27456123", "Laura", "Gómez", "ACTIVO"));
        }

        @Test
        void cu10DelegaEnElDAO() {
            when(opinionDAO.existe(LEGAJO, gomez.getDni(), 1L, 12L)).thenReturn(true);

            assertThat(gestor.verificarOpinionExistente(LEGAJO, gomez.getDni(), 1L, 12L)).isTrue();
            assertThat(gestor.verificarOpinionExistente(LEGAJO, paredes.getDni(), 1L, 12L)).isFalse();
        }
    }

    @Nested
    class CU09Registrar {

        @BeforeEach
        void preparar() {
            cursa(isiBases);
            asignado(gomez, isiBases);
            lenient().when(docenteDAO.buscarPorId(gomez.getDni())).thenReturn(Optional.of(gomez));
        }

        @Test
        void registraLaOpinionAsociadaAlAlumnoConSusSieteRespuestas() {
            gestor.registrarOpinion(LEGAJO, opinionSobreGomez(respuestasCompletas()));

            ArgumentCaptor<Opinion> guardada = ArgumentCaptor.forClass(Opinion.class);
            verify(opinionDAO).guardar(guardada.capture());
            Opinion o = guardada.getValue();
            assertThat(o.getAlumno()).isSameAs(camila);
            assertThat(o.getDocente()).isSameAs(gomez);
            assertThat(o.getCarreraMateria()).isSameAs(isiBases);
            assertThat(o.getFechaRegistro()).isEqualTo(AHORA);
            assertThat(o.estaCompleta()).isTrue();
            assertThat(o.getPuntuaciones()).containsExactly(5, 4, 4, 3, 4);
        }

        @Test
        void alt7YaExisteLaOpinion() {
            when(opinionDAO.existe(LEGAJO, gomez.getDni(), 1L, 12L)).thenReturn(true);

            ReglaNegocioException e = catchThrowableOfType(ReglaNegocioException.class,
                    () -> gestor.registrarOpinion(LEGAJO, opinionSobreGomez(respuestasCompletas())));

            assertThat(e.getTipo()).isEqualTo(TipoError.CONFLICTO);
            assertThat(e.getMessage()).isEqualTo("Ya registraste una opinión sobre este docente en esta materia. "
                    + "Podés modificarla desde Mis opiniones");
            verify(opinionDAO, never()).guardar(any());
        }

        @Test
        void alt10PreguntasSinResponderOFueraDeRango() {
            List<RespuestaDTO> incompletas = List.of(new RespuestaDTO(2L, 5, null), new RespuestaDTO(4L, 6, null),
                    new RespuestaDTO(5L, 3, null), new RespuestaDTO(6L, 4, null), new RespuestaDTO(7L, null, true));

            ReglaNegocioException e = catchThrowableOfType(ReglaNegocioException.class,
                    () -> gestor.registrarOpinion(LEGAJO, opinionSobreGomez(incompletas)));

            assertThat(e.getTipo()).isEqualTo(TipoError.VALIDACION);
            assertThat(e.getErrores()).containsExactly(
                    org.assertj.core.api.Assertions.entry("pregunta1", "Esta pregunta es obligatoria"),
                    org.assertj.core.api.Assertions.entry("pregunta3", "Esta pregunta es obligatoria"),
                    org.assertj.core.api.Assertions.entry("pregunta4", "Elegí un puntaje de 1 a 5."));
            verify(opinionDAO, never()).guardar(any());
        }

        @Test
        void sinRespuestasTodasLasPreguntasSonObligatorias() {
            ReglaNegocioException e = catchThrowableOfType(ReglaNegocioException.class,
                    () -> gestor.registrarOpinion(LEGAJO, opinionSobreGomez(null)));

            assertThat(e.getErrores()).hasSize(7).containsValue(Mensajes.PREGUNTA_OBLIGATORIA);
        }

        @Test
        void faltaLaCombinacion() {
            ReglaNegocioException e = catchThrowableOfType(ReglaNegocioException.class,
                    () -> gestor.registrarOpinion(LEGAJO, new OpinionDTO(null, " ", null, null, respuestasCompletas())));

            assertThat(e.getErrores()).containsOnlyKeys("dniDocente", "idCarrera", "idMateria");
            assertThat(catchThrowableOfType(ReglaNegocioException.class, () -> gestor.registrarOpinion(LEGAJO, null))
                    .getErrores()).hasSize(3);
        }

        @Test
        void alumnoInactivoNoPuedeOpinar() {
            camila.desactivar();

            assertThat(catchThrowableOfType(ReglaNegocioException.class,
                    () -> gestor.registrarOpinion(LEGAJO, opinionSobreGomez(respuestasCompletas()))).getTipo())
                    .isEqualTo(TipoError.NO_HABILITADO);
        }

        @Test
        void laMateriaDebeEstarEnCurso() {
            when(materiaEnCursoDAO.existe(LEGAJO, isiBases.getId())).thenReturn(false);

            assertThat(catchThrowableOfType(ReglaNegocioException.class,
                    () -> gestor.registrarOpinion(LEGAJO, opinionSobreGomez(respuestasCompletas()))))
                    .hasMessage(Mensajes.MATERIA_NO_EN_CURSO);
        }

        @Test
        void laMateriaDebeEstarActiva() {
            bases.desactivar();

            assertThat(catchThrowableOfType(ReglaNegocioException.class,
                    () -> gestor.registrarOpinion(LEGAJO, opinionSobreGomez(respuestasCompletas()))))
                    .hasMessage(Mensajes.MATERIA_NO_EN_CURSO);
        }

        @Test
        void elDocenteDebeEstarActivoYConAsignacionActiva() {
            gomez.desactivar();
            assertThat(catchThrowableOfType(ReglaNegocioException.class,
                    () -> gestor.registrarOpinion(LEGAJO, opinionSobreGomez(respuestasCompletas()))))
                    .hasMessage(Mensajes.DOCENTE_SIN_ASIGNACION_ACTIVA);

            when(docenteDAO.buscarPorId(paredes.getDni())).thenReturn(Optional.of(paredes));
            when(asignacionDAO.buscarActiva(paredes.getDni(), 1L, 12L)).thenReturn(Optional.empty());
            assertThat(catchThrowableOfType(ReglaNegocioException.class,
                    () -> gestor.registrarOpinion(LEGAJO, new OpinionDTO(null, paredes.getDni(), 12L, 1L, respuestasCompletas()))))
                    .hasMessage(Mensajes.DOCENTE_SIN_ASIGNACION_ACTIVA);
            verify(opinionDAO, never()).guardar(any());
        }
    }

    @Nested
    class CU11Consultar {

        @Test
        void opinionesDeLaCarreraOrdenadasYConSuEstadoDeModificacion() {
            Opinion deParedes = opinionGuardada(8L, camila, paredes, isiDisenio);
            Opinion deGomez = opinionGuardada(7L, camila, gomez, isiBases);
            Opinion deOtraCarrera = opinionGuardada(9L, camila, gomez, indBases);
            when(opinionDAO.listarPorAlumno(LEGAJO)).thenReturn(List.of(deParedes, deGomez, deOtraCarrera));
            asignado(gomez, isiBases);
            when(asignacionDAO.buscarActiva(paredes.getDni(), 1L, 11L)).thenReturn(Optional.empty());

            List<OpinionPropiaDTO> propias = gestor.consultarOpinionesPropias(LEGAJO, 1L);

            assertThat(propias).extracting(OpinionPropiaDTO::idOpinion, OpinionPropiaDTO::materia, OpinionPropiaDTO::modificable)
                    .containsExactly(org.assertj.core.groups.Tuple.tuple(7L, "Bases de Datos", true),
                            org.assertj.core.groups.Tuple.tuple(8L, "Diseño de Sistemas de Información", false));
            OpinionPropiaDTO primera = propias.get(0);
            assertThat(primera.docente()).isEqualTo("Gómez, Laura");
            assertThat(primera.carrera()).isEqualTo("Ingeniería en Sistemas de Información");
            assertThat(primera.anioPlan()).isEqualTo(3);
            assertThat(primera.respuestas()).extracting(RespuestaDTO::idPregunta).containsExactly(1L, 2L, 3L, 4L, 5L, 6L, 7L);
            assertThat(primera.respuestas().get(0)).isEqualTo(new RespuestaDTO(1L, null, true));
            assertThat(primera.respuestas().get(1)).isEqualTo(new RespuestaDTO(2L, 3, null));
        }

        @Test
        void carrerasConOpinionesSinRepetirYEnOrden() {
            when(opinionDAO.listarPorAlumno(LEGAJO)).thenReturn(List.of(opinionGuardada(1L, camila, gomez, isiBases),
                    opinionGuardada(2L, camila, gomez, indBases), opinionGuardada(3L, camila, paredes, isiDisenio)));

            assertThat(gestor.listarCarrerasConOpiniones(LEGAJO)).extracting(CarreraDTO::nombre)
                    .containsExactly("Ingeniería en Sistemas de Información", "Ingeniería Industrial");
        }
    }

    @Nested
    class CU12Modificar {

        private Opinion propia;

        @BeforeEach
        void preparar() {
            propia = opinionGuardada(7L, camila, gomez, isiBases);
            lenient().when(opinionDAO.buscarPorId(7L)).thenReturn(Optional.of(propia));
            asignado(gomez, isiBases);
        }

        @Test
        void reemplazaLasRespuestas() {
            gestor.modificarOpinion(LEGAJO, new OpinionDTO(7L, null, null, null, respuestasCompletas()));

            assertThat(propia.getPuntuaciones()).containsExactlyInAnyOrder(5, 4, 4, 3, 4);
            assertThat(propia.getFechaModificacion()).isNotNull();
            verify(opinionDAO).actualizar(propia);
        }

        @Test
        void laOpinionDeOtroAlumnoNoSeEncuentra() {
            Alumno otro = new Alumno(22964, "43301458", "Federico", "Luna", "fluna@frsf.utn.edu.ar");
            when(opinionDAO.buscarPorId(8L)).thenReturn(Optional.of(opinionGuardada(8L, otro, gomez, isiBases)));

            assertThat(catchThrowableOfType(NoEncontradoException.class,
                    () -> gestor.modificarOpinion(LEGAJO, new OpinionDTO(8L, null, null, null, respuestasCompletas()))))
                    .hasMessage(Mensajes.OPINION_NO_ENCONTRADA);
            assertThat(catchThrowableOfType(NoEncontradoException.class,
                    () -> gestor.modificarOpinion(LEGAJO, new OpinionDTO(null, null, null, null, respuestasCompletas()))))
                    .isNotNull();
            assertThat(catchThrowableOfType(NoEncontradoException.class, () -> gestor.modificarOpinion(LEGAJO, null))).isNotNull();
            verify(opinionDAO, never()).actualizar(any());
        }

        @Test
        void noSeModificaSiElDocenteNoTieneAsignacionActivaOEstaInactivo() {
            when(asignacionDAO.buscarActiva(gomez.getDni(), 1L, 12L)).thenReturn(Optional.empty());
            assertThat(catchThrowableOfType(ReglaNegocioException.class,
                    () -> gestor.modificarOpinion(LEGAJO, new OpinionDTO(7L, null, null, null, respuestasCompletas()))))
                    .hasMessage(Mensajes.OPINION_NO_MODIFICABLE);

            asignado(gomez, isiBases);
            isi.desactivar();
            assertThat(catchThrowableOfType(ReglaNegocioException.class,
                    () -> gestor.modificarOpinion(LEGAJO, new OpinionDTO(7L, null, null, null, respuestasCompletas())))
                    .getTipo()).isEqualTo(TipoError.REGLA);
            verify(opinionDAO, never()).actualizar(any());
        }

        @Test
        void alt4PreguntasSinResponderMantieneLasRespuestasAnteriores() {
            ReglaNegocioException e = catchThrowableOfType(ReglaNegocioException.class,
                    () -> gestor.modificarOpinion(LEGAJO, new OpinionDTO(7L, null, null, null, List.of(new RespuestaDTO(1L, null, false)))));

            assertThat(e.getErrores()).containsOnlyKeys("pregunta2", "pregunta3", "pregunta4", "pregunta5", "pregunta6", "pregunta7");
            assertThat(propia.getPuntuaciones()).containsOnly(3);
            verify(opinionDAO, never()).actualizar(any());
        }
    }
}
