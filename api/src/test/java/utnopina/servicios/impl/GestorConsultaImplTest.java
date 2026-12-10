package utnopina.servicios.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static utnopina.servicios.impl.OpinionesDePrueba.BASES;
import static utnopina.servicios.impl.OpinionesDePrueba.GOMEZ;
import static utnopina.servicios.impl.OpinionesDePrueba.ISI;
import static utnopina.servicios.impl.OpinionesDePrueba.ISI_BASES;
import static utnopina.servicios.impl.OpinionesDePrueba.a;
import static utnopina.servicios.impl.OpinionesDePrueba.cincoDeGomez;
import static utnopina.servicios.impl.OpinionesDePrueba.opinion;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

@ExtendWith(MockitoExtension.class)
class GestorConsultaImplTest {

    private static final Long ID_ISI = 1L;
    private static final Long ID_BASES = 12L;

    @Mock
    private CarreraDAO carreraDAO;
    @Mock
    private CarreraMateriaDAO carreraMateriaDAO;
    @Mock
    private AsignacionDocenteDAO asignacionDAO;
    @Mock
    private OpinionDAO opinionDAO;

    private GestorConsultaImpl gestor;

    private final Docente ferreyra = new Docente("25789456", "Martín", "Ferreyra");
    private final Docente acosta = new Docente("31258741", "Julieta", "Acosta");
    private final Docente benitez = new Docente("20147852", "Hugo", "Benítez");

    @BeforeEach
    void crear() {
        DAOFactory fabrica = mock(DAOFactory.class);
        when(fabrica.getCarreraDAO()).thenReturn(carreraDAO);
        when(fabrica.getCarreraMateriaDAO()).thenReturn(carreraMateriaDAO);
        when(fabrica.getAsignacionDocenteDAO()).thenReturn(asignacionDAO);
        when(fabrica.getOpinionDAO()).thenReturn(opinionDAO);
        DAOFactory.establecerInstancia(fabrica);
        gestor = new GestorConsultaImpl(new CalculadorValoracion());
        lenient().when(carreraDAO.buscarPorId(ID_ISI)).thenReturn(Optional.of(ISI));
        lenient().when(carreraMateriaDAO.buscar(ID_ISI, ID_BASES)).thenReturn(Optional.of(ISI_BASES));
        lenient().when(opinionDAO.listarPorCombinacion(anyString(), eq(ID_ISI), eq(ID_BASES))).thenReturn(List.of());
    }

    private static AsignacionDocente asignacion(Docente d, boolean activa) {
        AsignacionDocente a = new AsignacionDocente(d, ISI_BASES, LocalDate.of(2024, 3, 1));
        if (!activa) {
            a.desactivar();
        }
        return a;
    }

    @Nested
    class CU07Carreras {

        @Test
        void listaTodasLasCarrerasConSuEstado() {
            Carrera tecnicatura = new Carrera("Tecnicatura Universitaria en Programación");
            tecnicatura.desactivar();
            when(carreraDAO.listar()).thenReturn(List.of(ISI, tecnicatura));

            assertThat(gestor.listarCarreras()).extracting(CarreraDTO::nombre, CarreraDTO::estado).containsExactly(
                    tuple("Ingeniería en Sistemas de Información", "ACTIVO"),
                    tuple("Tecnicatura Universitaria en Programación", "INACTIVO"));
        }
    }

    @Nested
    class CU07Plan {

        @Test
        void agrupaLasMateriasPorAnioYConservaElOrdenAlfabetico() {
            Materia algoritmos = new Materia("Algoritmos y Estructuras de Datos", null);
            Materia analisis = new Materia("Análisis Matemático I", null);
            Materia gestion = new Materia("Sistemas de Gestión", null);
            gestion.desactivar();
            when(carreraMateriaDAO.listarPorCarrera(ID_ISI)).thenReturn(List.of(
                    new CarreraMateria(ISI, algoritmos, 1), new CarreraMateria(ISI, analisis, 1),
                    ISI_BASES, new CarreraMateria(ISI, gestion, 5)));

            PlanCarreraDTO plan = gestor.consultarPlan(ID_ISI);

            assertThat(plan.carrera().nombre()).isEqualTo("Ingeniería en Sistemas de Información");
            assertThat(plan.anios()).extracting(AnioPlanDTO::anio).containsExactly(1, 3, 5);
            assertThat(plan.anios().get(0).materias()).extracting(MateriaDTO::nombre)
                    .containsExactly("Algoritmos y Estructuras de Datos", "Análisis Matemático I");
            MateriaDTO bases = plan.anios().get(1).materias().get(0);
            assertThat(bases.descripcion()).isEqualTo(BASES.getDescripcion());
            assertThat(bases.estado()).isEqualTo("ACTIVO");
            assertThat(plan.anios().get(2).materias().get(0).estado()).isEqualTo("INACTIVO");
        }

        @Test
        void alt4CarreraSinMaterias() {
            when(carreraMateriaDAO.listarPorCarrera(ID_ISI)).thenReturn(List.of());

            ReglaNegocioException e = catchThrowableOfType(ReglaNegocioException.class, () -> gestor.consultarPlan(ID_ISI));

            assertThat(e.getTipo()).isEqualTo(TipoError.REGLA);
            assertThat(e.getMessage()).isEqualTo("La carrera seleccionada no posee materias registradas");
        }

        @Test
        void carreraInexistente() {
            when(carreraDAO.buscarPorId(99L)).thenReturn(Optional.empty());

            assertThat(catchThrowableOfType(NoEncontradoException.class, () -> gestor.consultarPlan(99L)))
                    .hasMessage(Mensajes.CARRERA_NO_ENCONTRADA);
        }
    }

    @Nested
    class CU07Docentes {

        @Test
        void conTresOMasMuestraScoringYCantidadYConMenosNo() {
            List<Opinion> deFerreyra = List.of(opinion(ferreyra, ISI_BASES, true, a(4, 3, 3, 4, 3), true),
                    opinion(ferreyra, ISI_BASES, true, a(3, 4, 3, 3, 4), false),
                    opinion(ferreyra, ISI_BASES, true, a(4, 4, 3, 4, 3), true));
            List<Opinion> deAcosta = List.of(opinion(acosta, ISI_BASES, true, a(2, 3, 2, 2, 3), false),
                    opinion(acosta, ISI_BASES, true, a(3, 2, 3, 2, 2), false));
            when(asignacionDAO.listarPorCarreraMateria(ID_ISI, ID_BASES)).thenReturn(List.of(
                    asignacion(acosta, true), asignacion(ferreyra, true), asignacion(GOMEZ, true)));
            when(opinionDAO.listarPorCombinacion(GOMEZ.getDni(), ID_ISI, ID_BASES)).thenReturn(cincoDeGomez());
            when(opinionDAO.listarPorCombinacion(ferreyra.getDni(), ID_ISI, ID_BASES)).thenReturn(deFerreyra);
            when(opinionDAO.listarPorCombinacion(acosta.getDni(), ID_ISI, ID_BASES)).thenReturn(deAcosta);

            List<DocenteMateriaDTO> docentes = gestor.listarDocentes(ID_ISI, ID_BASES);

            assertThat(docentes).containsExactly(
                    new DocenteMateriaDTO("31258741", "Acosta, Julieta", true, null, 0, false),
                    new DocenteMateriaDTO("25789456", "Ferreyra, Martín", true, 3.5, 3, true),
                    new DocenteMateriaDTO("27456123", "Gómez, Laura", true, 4.1, 5, true));
        }

        @Test
        void incluyeDocentesInactivosYAsignacionesInactivasSinRepetir() {
            benitez.desactivar();
            // Ferreyra fue desasignado y vuelto a asignar: tiene dos asignaciones pero aparece una vez.
            when(asignacionDAO.listarPorCarreraMateria(ID_ISI, ID_BASES)).thenReturn(List.of(
                    asignacion(benitez, false), asignacion(ferreyra, false), asignacion(ferreyra, true)));

            List<DocenteMateriaDTO> docentes = gestor.listarDocentes(ID_ISI, ID_BASES);

            assertThat(docentes).extracting(DocenteMateriaDTO::apellidoYNombre, DocenteMateriaDTO::activo).containsExactly(
                    tuple("Benítez, Hugo", false),
                    tuple("Ferreyra, Martín", true));
        }

        @Test
        void sinDocentesDevuelveUnaListaVacia() {
            when(asignacionDAO.listarPorCarreraMateria(ID_ISI, ID_BASES)).thenReturn(List.of());

            assertThat(gestor.listarDocentes(ID_ISI, ID_BASES)).isEmpty();
        }

        @Test
        void materiaNoAsociadaALaCarrera() {
            when(carreraMateriaDAO.buscar(ID_ISI, 77L)).thenReturn(Optional.empty());

            assertThat(catchThrowableOfType(NoEncontradoException.class, () -> gestor.listarDocentes(ID_ISI, 77L)))
                    .hasMessage(Mensajes.MATERIA_NO_ASOCIADA);
            verify(asignacionDAO, never()).listarPorCarreraMateria(ID_ISI, 77L);
        }

        @Test
        void carreraInexistente() {
            when(carreraDAO.buscarPorId(99L)).thenReturn(Optional.empty());

            assertThat(catchThrowableOfType(NoEncontradoException.class, () -> gestor.listarDocentes(99L, ID_BASES)))
                    .hasMessage(Mensajes.CARRERA_NO_ENCONTRADA);
        }

        @Test
        void elListadoNoContieneDatosDeQuienesOpinaron() throws Exception {
            List<Opinion> opiniones = cincoDeGomez();
            when(asignacionDAO.listarPorCarreraMateria(ID_ISI, ID_BASES)).thenReturn(List.of(asignacion(GOMEZ, true)));
            when(opinionDAO.listarPorCombinacion(GOMEZ.getDni(), ID_ISI, ID_BASES)).thenReturn(opiniones);

            String json = new ObjectMapper().writeValueAsString(gestor.listarDocentes(ID_ISI, ID_BASES));

            assertThat(json).doesNotContainIgnoringCase("legajo").doesNotContainIgnoringCase("alumno");
            opiniones.forEach(o -> assertThat(json).doesNotContain(String.valueOf(o.getAlumno().getLegajo())));
        }
    }

    @Nested
    class CU08Valoracion {

        @Test
        void conTresOMasDevuelveLaValoracion() {
            when(asignacionDAO.listarPorCarreraMateria(ID_ISI, ID_BASES)).thenReturn(List.of(asignacion(GOMEZ, true)));
            when(opinionDAO.listarPorCombinacion(GOMEZ.getDni(), ID_ISI, ID_BASES)).thenReturn(cincoDeGomez());

            ValoracionDTO v = gestor.consultarValoracion(GOMEZ.getDni(), ID_ISI, ID_BASES);

            assertThat(v.scoringGeneral()).isEqualTo(4.1);
            assertThat(v.cantidadOpiniones()).isEqualTo(5);
        }

        @Test
        void conMenosDeTresInformaQueNoHayOpinionesSuficientes() {
            when(asignacionDAO.listarPorCarreraMateria(ID_ISI, ID_BASES)).thenReturn(List.of(asignacion(acosta, true)));
            when(opinionDAO.listarPorCombinacion(acosta.getDni(), ID_ISI, ID_BASES)).thenReturn(List.of(
                    opinion(acosta, ISI_BASES, true, a(2, 3, 2, 2, 3), false),
                    opinion(acosta, ISI_BASES, true, a(3, 2, 3, 2, 2), false)));

            ReglaNegocioException e = catchThrowableOfType(ReglaNegocioException.class,
                    () -> gestor.consultarValoracion(acosta.getDni(), ID_ISI, ID_BASES));

            assertThat(e.getTipo()).isEqualTo(TipoError.REGLA);
            assertThat(e.getMessage()).isEqualTo("Aún no hay suficientes opiniones para mostrar una valoración");
        }

        @Test
        void docenteInactivoConAsignacionInactivaSigueConsultable() {
            benitez.desactivar();
            when(asignacionDAO.listarPorCarreraMateria(ID_ISI, ID_BASES)).thenReturn(List.of(asignacion(benitez, false)));
            when(opinionDAO.listarPorCombinacion(benitez.getDni(), ID_ISI, ID_BASES)).thenReturn(List.of(
                    opinion(benitez, ISI_BASES, true, a(3, 4, 4, 3, 4), true),
                    opinion(benitez, ISI_BASES, true, a(4, 4, 3, 4, 4), false),
                    opinion(benitez, ISI_BASES, true, a(4, 3, 4, 4, 4), true)));

            assertThat(gestor.consultarValoracion(benitez.getDni(), ID_ISI, ID_BASES).docente()).isEqualTo("Benítez, Hugo");
        }

        @Test
        void docenteNoAsociadoALaCombinacion() {
            when(asignacionDAO.listarPorCarreraMateria(ID_ISI, ID_BASES)).thenReturn(List.of(asignacion(GOMEZ, true)));

            assertThat(catchThrowableOfType(NoEncontradoException.class,
                    () -> gestor.consultarValoracion("26321478", ID_ISI, ID_BASES)))
                    .hasMessage(Mensajes.DOCENTE_NO_ASOCIADO);
            verify(opinionDAO, never()).listarPorCombinacion("26321478", ID_ISI, ID_BASES);
        }

        @Test
        void materiaNoAsociadaALaCarrera() {
            when(carreraMateriaDAO.buscar(ID_ISI, 77L)).thenReturn(Optional.empty());

            assertThat(catchThrowableOfType(NoEncontradoException.class,
                    () -> gestor.consultarValoracion(GOMEZ.getDni(), ID_ISI, 77L)))
                    .hasMessage(Mensajes.MATERIA_NO_ASOCIADA);
        }
    }
}
