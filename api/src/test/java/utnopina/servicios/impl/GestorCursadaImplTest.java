package utnopina.servicios.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static utnopina.servicios.impl.CatalogoDePrueba.alumno;
import static utnopina.servicios.impl.CatalogoDePrueba.asociacion;
import static utnopina.servicios.impl.CatalogoDePrueba.carrera;
import static utnopina.servicios.impl.CatalogoDePrueba.carreraInactiva;
import static utnopina.servicios.impl.CatalogoDePrueba.enCurso;
import static utnopina.servicios.impl.CatalogoDePrueba.materia;
import static utnopina.servicios.impl.CatalogoDePrueba.materiaInactiva;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import utnopina.RelojAjustable;
import utnopina.dominio.Alumno;
import utnopina.dominio.Carrera;
import utnopina.dominio.CarreraMateria;
import utnopina.dominio.MateriaEnCurso;
import utnopina.dto.AlumnoDTO;
import utnopina.dto.MateriaEnCursoDTO;
import utnopina.persistencia.dao.AlumnoDAO;
import utnopina.persistencia.dao.CarreraMateriaDAO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.persistencia.dao.MateriaEnCursoDAO;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

@ExtendWith(MockitoExtension.class)
class GestorCursadaImplTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 14);

    @Mock
    private AlumnoDAO alumnoDAO;
    @Mock
    private MateriaEnCursoDAO materiaEnCursoDAO;
    @Mock
    private CarreraMateriaDAO carreraMateriaDAO;

    private GestorCursadaImpl gestor;
    private final Carrera isi = carrera(1, "Ingeniería en Sistemas de Información");
    private final Carrera industrial = carrera(2, "Ingeniería Industrial");
    private final Carrera tecnicatura = carreraInactiva(5, "Tecnicatura Universitaria en Programación");
    private Alumno camila;

    @BeforeEach
    void crear() {
        DAOFactory fabrica = mock(DAOFactory.class);
        when(fabrica.getAlumnoDAO()).thenReturn(alumnoDAO);
        when(fabrica.getMateriaEnCursoDAO()).thenReturn(materiaEnCursoDAO);
        when(fabrica.getCarreraMateriaDAO()).thenReturn(carreraMateriaDAO);
        DAOFactory.establecerInstancia(fabrica);
        gestor = new GestorCursadaImpl(new RelojAjustable(LocalDateTime.of(HOY, LocalTime.NOON)));
        camila = alumno(24817, "Camila", "Herrera", industrial, tecnicatura, isi);
        lenient().when(alumnoDAO.buscarPorId(24817)).thenReturn(Optional.of(camila));
    }

    private ReglaNegocioException regla(Runnable r) {
        return catchThrowableOfType(ReglaNegocioException.class, r::run);
    }

    private static MateriaEnCursoDTO dto(Integer legajo, Long carrera, Long materia) {
        return new MateriaEnCursoDTO(null, legajo, carrera, null, materia, null);
    }

    @Test
    void buscarAlumnoActivoInformaSoloSusCarrerasActivasPorNombre() {
        AlumnoDTO a = gestor.buscarAlumnoActivo(24817);

        assertThat(a.carreras()).containsExactly(isi.getNombre(), industrial.getNombre());
        assertThat(a.idsCarreras()).containsExactly(1L, 2L);
    }

    @Test
    void buscarAlumnoInactivoOConLegajoInvalido() {
        camila.desactivar();
        assertThat(catchThrowableOfType(NoEncontradoException.class, () -> gestor.buscarAlumnoActivo(24817)))
                .hasMessage(Mensajes.ALUMNO_ACTIVO_NO_ENCONTRADO_LEGAJO);
        assertThat(regla(() -> gestor.buscarAlumnoActivo(0)).getErrores())
                .containsEntry("legajo", Mensajes.FORMATO_LEGAJO);
    }

    @Test
    void registrarMateriaEnCurso() {
        CarreraMateria isiBases = asociacion(30, isi, materia(10, "Bases de Datos"), 3);
        when(carreraMateriaDAO.buscar(1L, 10L)).thenReturn(Optional.of(isiBases));
        when(materiaEnCursoDAO.existe(24817, 30L)).thenReturn(false);

        gestor.registrarMateriaEnCurso(dto(24817, 1L, 10L));

        ArgumentCaptor<MateriaEnCurso> guardada = ArgumentCaptor.forClass(MateriaEnCurso.class);
        verify(materiaEnCursoDAO).guardar(guardada.capture());
        assertThat(guardada.getValue().getCarreraMateria()).isEqualTo(isiBases);
        assertThat(guardada.getValue().getFechaRegistro()).isEqualTo(HOY);
    }

    @Test
    void registrarMateriaYaEnCursoEsConflicto() {
        when(carreraMateriaDAO.buscar(1L, 10L))
                .thenReturn(Optional.of(asociacion(30, isi, materia(10, "Bases de Datos"), 3)));
        when(materiaEnCursoDAO.existe(24817, 30L)).thenReturn(true);

        ReglaNegocioException e = regla(() -> gestor.registrarMateriaEnCurso(dto(24817, 1L, 10L)));

        assertThat(e.getTipo()).isEqualTo(TipoError.CONFLICTO);
        assertThat(e.getMessage()).isEqualTo(Mensajes.MATERIA_YA_EN_CURSO);
    }

    @Test
    void registrarEnCarreraAjenaOInactivaOConMateriaNoDisponible() {
        assertThat(regla(() -> gestor.registrarMateriaEnCurso(dto(24817, 3L, 10L))).getMessage())
                .isEqualTo(Mensajes.CARRERA_NO_DEL_ALUMNO);
        assertThat(regla(() -> gestor.registrarMateriaEnCurso(dto(24817, 5L, 10L))).getMessage())
                .isEqualTo(Mensajes.CARRERA_NO_DEL_ALUMNO);
        when(carreraMateriaDAO.buscar(1L, 20L))
                .thenReturn(Optional.of(asociacion(31, isi, materiaInactiva(20, "Sistemas de Gestión"), 5)));
        assertThat(regla(() -> gestor.registrarMateriaEnCurso(dto(24817, 1L, 20L))).getMessage())
                .isEqualTo(Mensajes.MATERIA_NO_DISPONIBLE);
        assertThat(regla(() -> gestor.registrarMateriaEnCurso(dto(null, null, null))).getErrores())
                .containsOnlyKeys("legajo", "idCarrera", "idMateria");
        verify(materiaEnCursoDAO, never()).guardar(any());
    }

    @Test
    void listarMateriasEnCurso() {
        CarreraMateria isiBases = asociacion(30, isi, materia(10, "Bases de Datos"), 3);
        when(materiaEnCursoDAO.listarPorAlumno(24817)).thenReturn(List.of(enCurso(7, camila, isiBases)));

        assertThat(gestor.listarMateriasEnCurso(24817))
                .extracting(m -> m.id() + " " + m.carrera() + " · " + m.materia())
                .containsExactly("7 Ingeniería en Sistemas de Información · Bases de Datos");
    }

    @Test
    void listarSinMateriasEnCurso() {
        when(materiaEnCursoDAO.listarPorAlumno(24817)).thenReturn(List.of());

        assertThat(regla(() -> gestor.listarMateriasEnCurso(24817)).getMessage())
                .isEqualTo(Mensajes.ALUMNO_SIN_MATERIAS_EN_CURSO);
    }

    @Test
    void quitarMateriaEnCurso() {
        MateriaEnCurso m = enCurso(7, camila, asociacion(30, isi, materia(10, "Bases de Datos"), 3));
        when(materiaEnCursoDAO.buscarPorId(7L)).thenReturn(Optional.of(m));

        gestor.quitarMateriaEnCurso(7L);

        verify(materiaEnCursoDAO).eliminar(m);
        assertThat(catchThrowableOfType(NoEncontradoException.class, () -> gestor.quitarMateriaEnCurso(8L)))
                .hasMessage(Mensajes.MATERIA_EN_CURSO_NO_ENCONTRADA);
    }
}
