package utnopina.servicios.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static utnopina.servicios.impl.CatalogoDePrueba.asociacion;
import static utnopina.servicios.impl.CatalogoDePrueba.carrera;
import static utnopina.servicios.impl.CatalogoDePrueba.carreraInactiva;
import static utnopina.servicios.impl.CatalogoDePrueba.materia;
import static utnopina.servicios.impl.CatalogoDePrueba.materiaInactiva;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import utnopina.dominio.Carrera;
import utnopina.dominio.CarreraMateria;
import utnopina.dominio.Materia;
import utnopina.dto.AsociacionCarreraMateriaDTO;
import utnopina.persistencia.dao.CarreraDAO;
import utnopina.persistencia.dao.CarreraMateriaDAO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.persistencia.dao.MateriaDAO;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

@ExtendWith(MockitoExtension.class)
class GestorPlanEstudioImplTest {

    @Mock
    private CarreraMateriaDAO carreraMateriaDAO;
    @Mock
    private CarreraDAO carreraDAO;
    @Mock
    private MateriaDAO materiaDAO;

    private GestorPlanEstudioImpl gestor;
    private final Carrera civil = carrera(3, "Ingeniería Civil");
    private final Materia fisica = materia(12, "Física II");
    private final Materia algebra = materia(13, "Álgebra y Geometría Analítica");
    private final Materia analisis = materia(14, "Análisis Matemático I");

    @BeforeEach
    void crear() {
        DAOFactory fabrica = mock(DAOFactory.class);
        when(fabrica.getCarreraMateriaDAO()).thenReturn(carreraMateriaDAO);
        when(fabrica.getCarreraDAO()).thenReturn(carreraDAO);
        when(fabrica.getMateriaDAO()).thenReturn(materiaDAO);
        DAOFactory.establecerInstancia(fabrica);
        gestor = new GestorPlanEstudioImpl();
    }

    private ReglaNegocioException regla(Runnable r) {
        return catchThrowableOfType(ReglaNegocioException.class, r::run);
    }

    private static AsociacionCarreraMateriaDTO dto(Long carrera, Long materia, int anio) {
        return new AsociacionCarreraMateriaDTO(carrera, materia, anio, null, false);
    }

    @Test
    void asociar() {
        when(carreraDAO.buscarPorId(3L)).thenReturn(Optional.of(civil));
        when(materiaDAO.buscarPorId(12L)).thenReturn(Optional.of(fisica));
        when(carreraMateriaDAO.buscar(3L, 12L)).thenReturn(Optional.empty());

        gestor.asociar(dto(3L, 12L, 2));

        ArgumentCaptor<CarreraMateria> guardada = ArgumentCaptor.forClass(CarreraMateria.class);
        verify(carreraMateriaDAO).guardar(guardada.capture());
        assertThat(guardada.getValue().getAnioPlan()).isEqualTo(2);
        assertThat(guardada.getValue().getMateria()).isEqualTo(fisica);
    }

    @Test
    void asociarExistenteEsConflicto() {
        when(carreraDAO.buscarPorId(3L)).thenReturn(Optional.of(civil));
        when(materiaDAO.buscarPorId(12L)).thenReturn(Optional.of(fisica));
        when(carreraMateriaDAO.buscar(3L, 12L)).thenReturn(Optional.of(asociacion(1, civil, fisica, 1)));

        ReglaNegocioException e = regla(() -> gestor.asociar(dto(3L, 12L, 2)));

        assertThat(e.getTipo()).isEqualTo(TipoError.CONFLICTO);
        assertThat(e.getMessage()).isEqualTo(Mensajes.ASOCIACION_EXISTENTE);
        verify(carreraMateriaDAO, never()).guardar(any());
    }

    @Test
    void asociarValidaCamposYEstados() {
        assertThat(regla(() -> gestor.asociar(dto(null, null, 0))).getErrores())
                .containsOnlyKeys("idCarrera", "idMateria", "anioPlan");
        assertThat(regla(() -> gestor.asociar(dto(3L, 12L, 6))).getErrores())
                .containsEntry("anioPlan", Mensajes.FORMATO_ANIO_PLAN);

        when(carreraDAO.buscarPorId(5L)).thenReturn(Optional.of(carreraInactiva(5, "Tecnicatura")));
        assertThat(regla(() -> gestor.asociar(dto(5L, 12L, 1))).getMessage()).isEqualTo(Mensajes.CARRERA_INACTIVA);

        when(carreraDAO.buscarPorId(3L)).thenReturn(Optional.of(civil));
        when(materiaDAO.buscarPorId(20L)).thenReturn(Optional.of(materiaInactiva(20, "Sistemas de Gestión")));
        assertThat(regla(() -> gestor.asociar(dto(3L, 20L, 1))).getMessage()).isEqualTo(Mensajes.MATERIA_INACTIVA);
        assertThat(catchThrowableOfType(NoEncontradoException.class, () -> gestor.asociar(dto(3L, 99L, 1))))
                .hasMessage(Mensajes.MATERIA_NO_ENCONTRADA);
    }

    @Test
    void listarAsociacionesPorAnioYMateria() {
        when(carreraDAO.buscarPorId(3L)).thenReturn(Optional.of(civil));
        when(carreraMateriaDAO.listarPorCarrera(3L)).thenReturn(List.of(
                asociacion(1, civil, fisica, 2), asociacion(2, civil, analisis, 1), asociacion(3, civil, algebra, 1)));

        assertThat(gestor.listarAsociaciones(3L))
                .extracting(a -> a.anioPlan() + " " + a.materia())
                .containsExactly("1 Álgebra y Geometría Analítica", "1 Análisis Matemático I", "2 Física II");
    }

    @Test
    void listarAsociacionesDeCarreraSinMateriasOInexistente() {
        when(carreraDAO.buscarPorId(3L)).thenReturn(Optional.of(civil));
        when(carreraMateriaDAO.listarPorCarrera(3L)).thenReturn(List.of());
        assertThat(regla(() -> gestor.listarAsociaciones(3L)).getMessage()).isEqualTo(Mensajes.CARRERA_SIN_ASOCIACIONES);
        assertThat(catchThrowableOfType(NoEncontradoException.class, () -> gestor.listarAsociaciones(null)))
                .hasMessage(Mensajes.CARRERA_NO_ENCONTRADA);
    }

    @Test
    void modificarAnio() {
        CarreraMateria cm = asociacion(1, civil, fisica, 2);
        when(carreraDAO.buscarPorId(3L)).thenReturn(Optional.of(civil));
        when(carreraMateriaDAO.buscar(3L, 12L)).thenReturn(Optional.of(cm));

        gestor.modificarAnio(dto(3L, 12L, 4));

        assertThat(cm.getAnioPlan()).isEqualTo(4);
        verify(carreraMateriaDAO).actualizar(cm);
    }

    @Test
    void modificarAnioDeAsociacionInexistenteOSinAnio() {
        when(carreraDAO.buscarPorId(3L)).thenReturn(Optional.of(civil));
        when(carreraMateriaDAO.buscar(3L, 10L)).thenReturn(Optional.empty());

        assertThat(catchThrowableOfType(NoEncontradoException.class, () -> gestor.modificarAnio(dto(3L, 10L, 4))))
                .hasMessage(Mensajes.ASOCIACION_NO_ENCONTRADA);
        assertThat(regla(() -> gestor.modificarAnio(dto(3L, 10L, 0))).getErrores())
                .containsEntry("anioPlan", Mensajes.OBLIGATORIO);
    }

    @Test
    void listarMateriasActivasPorNombre() {
        when(carreraDAO.buscarPorId(3L)).thenReturn(Optional.of(civil));
        when(carreraMateriaDAO.listarPorCarrera(3L)).thenReturn(List.of(
                asociacion(1, civil, fisica, 2), asociacion(2, civil, materiaInactiva(20, "Sistemas de Gestión"), 5),
                asociacion(3, civil, algebra, 1)));

        assertThat(gestor.listarMateriasActivas(3L))
                .extracting(AsociacionCarreraMateriaDTO::materia)
                .containsExactly("Álgebra y Geometría Analítica", "Física II");
    }

    @Test
    void listarMateriasActivasSinNinguna() {
        when(carreraDAO.buscarPorId(3L)).thenReturn(Optional.of(civil));
        when(carreraMateriaDAO.listarPorCarrera(3L))
                .thenReturn(List.of(asociacion(2, civil, materiaInactiva(20, "Sistemas de Gestión"), 5)));

        assertThat(regla(() -> gestor.listarMateriasActivas(3L)).getMessage())
                .isEqualTo(Mensajes.CARRERA_SIN_MATERIAS_ACTIVAS);
    }
}
