package utnopina.servicios.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static utnopina.servicios.impl.CatalogoDePrueba.asignacion;
import static utnopina.servicios.impl.CatalogoDePrueba.asociacion;
import static utnopina.servicios.impl.CatalogoDePrueba.carrera;
import static utnopina.servicios.impl.CatalogoDePrueba.carreraInactiva;
import static utnopina.servicios.impl.CatalogoDePrueba.docente;
import static utnopina.servicios.impl.CatalogoDePrueba.docenteInactivo;
import static utnopina.servicios.impl.CatalogoDePrueba.materia;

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
import utnopina.dominio.AsignacionDocente;
import utnopina.dominio.Carrera;
import utnopina.dominio.CarreraMateria;
import utnopina.dominio.Docente;
import utnopina.dominio.EstadoRegistro;
import utnopina.dto.AsignacionDTO;
import utnopina.persistencia.dao.AsignacionDocenteDAO;
import utnopina.persistencia.dao.CarreraMateriaDAO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.persistencia.dao.DocenteDAO;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

@ExtendWith(MockitoExtension.class)
class GestorAsignacionImplTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 14);

    @Mock
    private AsignacionDocenteDAO asignacionDAO;
    @Mock
    private DocenteDAO docenteDAO;
    @Mock
    private CarreraMateriaDAO carreraMateriaDAO;

    private GestorAsignacionImpl gestor;
    private final Carrera isi = carrera(1, "Ingeniería en Sistemas de Información");
    private final CarreraMateria isiBases = asociacion(30, isi, materia(10, "Bases de Datos"), 3);
    private final Docente medina = docente("28963258", "Carolina", "Medina");

    @BeforeEach
    void crear() {
        DAOFactory fabrica = mock(DAOFactory.class);
        when(fabrica.getAsignacionDocenteDAO()).thenReturn(asignacionDAO);
        when(fabrica.getDocenteDAO()).thenReturn(docenteDAO);
        when(fabrica.getCarreraMateriaDAO()).thenReturn(carreraMateriaDAO);
        DAOFactory.establecerInstancia(fabrica);
        gestor = new GestorAsignacionImpl(new RelojAjustable(LocalDateTime.of(HOY, LocalTime.NOON)));
    }

    private ReglaNegocioException regla(Runnable r) {
        return catchThrowableOfType(ReglaNegocioException.class, r::run);
    }

    private static AsignacionDTO dto(String dni, Long carrera, Long materia) {
        return new AsignacionDTO(null, dni, null, carrera, materia);
    }

    @Test
    void asignarRegistraUnaAsignacionActivaConFechaDeHoy() {
        when(docenteDAO.buscarPorId("28963258")).thenReturn(Optional.of(medina));
        when(carreraMateriaDAO.buscar(1L, 10L)).thenReturn(Optional.of(isiBases));
        when(asignacionDAO.buscarActiva("28963258", 1L, 10L)).thenReturn(Optional.empty());

        gestor.asignar(dto(" 28963258 ", 1L, 10L));

        ArgumentCaptor<AsignacionDocente> guardada = ArgumentCaptor.forClass(AsignacionDocente.class);
        verify(asignacionDAO).guardar(guardada.capture());
        assertThat(guardada.getValue().estaActiva()).isTrue();
        assertThat(guardada.getValue().getFechaAlta()).isEqualTo(HOY);
        assertThat(guardada.getValue().getCarreraMateria()).isEqualTo(isiBases);
    }

    @Test
    void asignacionActivaExistenteEsConflicto() {
        when(docenteDAO.buscarPorId("28963258")).thenReturn(Optional.of(medina));
        when(carreraMateriaDAO.buscar(1L, 10L)).thenReturn(Optional.of(isiBases));
        when(asignacionDAO.buscarActiva("28963258", 1L, 10L)).thenReturn(Optional.of(asignacion(1, medina, isiBases)));

        ReglaNegocioException e = regla(() -> gestor.asignar(dto("28963258", 1L, 10L)));

        assertThat(e.getTipo()).isEqualTo(TipoError.CONFLICTO);
        assertThat(e.getMessage()).isEqualTo(Mensajes.ASIGNACION_EXISTENTE);
        verify(asignacionDAO, never()).guardar(any());
    }

    @Test
    void docenteInactivoInexistenteOMateriaNoDisponible() {
        when(docenteDAO.buscarPorId("20147852")).thenReturn(Optional.of(docenteInactivo("20147852", "Hugo", "Benítez")));
        assertThat(regla(() -> gestor.asignar(dto("20147852", 1L, 10L))).getMessage())
                .isEqualTo(Mensajes.DOCENTE_INACTIVO);

        assertThat(catchThrowableOfType(NoEncontradoException.class, () -> gestor.asignar(dto("12345678", 1L, 10L))))
                .hasMessage(Mensajes.DOCENTE_NO_ENCONTRADO);

        when(docenteDAO.buscarPorId("28963258")).thenReturn(Optional.of(medina));
        Carrera tecnicatura = carreraInactiva(5, "Tecnicatura");
        when(carreraMateriaDAO.buscar(5L, 10L)).thenReturn(Optional.of(asociacion(40, tecnicatura, materia(10, "BD"), 1)));
        assertThat(regla(() -> gestor.asignar(dto("28963258", 5L, 10L))).getMessage())
                .isEqualTo(Mensajes.MATERIA_NO_DISPONIBLE);
        assertThat(regla(() -> gestor.asignar(dto("28963258", 3L, 10L))).getMessage())
                .isEqualTo(Mensajes.MATERIA_NO_DISPONIBLE);

        assertThat(regla(() -> gestor.asignar(dto(null, null, null))).getErrores())
                .containsOnlyKeys("idCarrera", "idMateria", "dniDocente");
    }

    @Test
    void listarActivas() {
        when(asignacionDAO.listarActivas(1L, 10L)).thenReturn(List.of(asignacion(1, medina, isiBases)));

        assertThat(gestor.listarActivas(1L, 10L))
                .containsExactly(new AsignacionDTO(1L, "28963258", "Medina, Carolina", 1L, 10L));
    }

    @Test
    void listarSinAsignacionesActivas() {
        when(asignacionDAO.listarActivas(1L, 12L)).thenReturn(List.of());

        assertThat(regla(() -> gestor.listarActivas(1L, 12L)).getMessage())
                .isEqualTo(Mensajes.SIN_ASIGNACIONES_ACTIVAS);
    }

    @Test
    void desactivarConFechaDeBajaDeHoy() {
        AsignacionDocente a = asignacion(1, medina, isiBases);
        when(asignacionDAO.buscarPorId(1L)).thenReturn(Optional.of(a));

        gestor.desactivar(1L);

        assertThat(a.getEstado()).isEqualTo(EstadoRegistro.INACTIVO);
        assertThat(a.getFechaBaja()).isEqualTo(HOY);
        verify(asignacionDAO).actualizar(a);
        assertThat(regla(() -> gestor.desactivar(1L)).getMessage()).isEqualTo(Mensajes.ASIGNACION_INACTIVA);
        assertThat(catchThrowableOfType(NoEncontradoException.class, () -> gestor.desactivar(2L)))
                .hasMessage(Mensajes.ASIGNACION_NO_ENCONTRADA);
    }
}
