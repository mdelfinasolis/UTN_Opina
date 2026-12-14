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
import static utnopina.servicios.impl.CatalogoDePrueba.docente;
import static utnopina.servicios.impl.CatalogoDePrueba.docenteInactivo;
import static utnopina.servicios.impl.CatalogoDePrueba.materia;

import java.time.LocalDate;
import java.time.LocalDateTime;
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
import utnopina.dominio.CarreraMateria;
import utnopina.dominio.Docente;
import utnopina.dominio.EstadoRegistro;
import utnopina.dto.DocenteDTO;
import utnopina.dto.FiltroCatalogoDTO;
import utnopina.persistencia.dao.AsignacionDocenteDAO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.persistencia.dao.DocenteDAO;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

@ExtendWith(MockitoExtension.class)
class GestorDocenteImplTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 14);

    @Mock
    private DocenteDAO docenteDAO;
    @Mock
    private AsignacionDocenteDAO asignacionDAO;

    private GestorDocenteImpl gestor;
    private final Docente gomez = docente("27456123", "Laura", "Gómez");

    @BeforeEach
    void crear() {
        DAOFactory fabrica = mock(DAOFactory.class);
        when(fabrica.getDocenteDAO()).thenReturn(docenteDAO);
        when(fabrica.getAsignacionDocenteDAO()).thenReturn(asignacionDAO);
        DAOFactory.establecerInstancia(fabrica);
        gestor = new GestorDocenteImpl(new RelojAjustable(LocalDateTime.of(HOY, java.time.LocalTime.NOON)));
    }

    private ReglaNegocioException regla(Runnable r) {
        return catchThrowableOfType(ReglaNegocioException.class, r::run);
    }

    @Test
    void buscarYListarActivos() {
        FiltroCatalogoDTO f = new FiltroCatalogoDTO();
        when(docenteDAO.buscar(f)).thenReturn(List.of(gomez));
        when(docenteDAO.listarActivos()).thenReturn(List.of(gomez));

        assertThat(gestor.buscar(f).getElementos()).extracting(DocenteDTO::apellido).containsExactly("Gómez");
        assertThat(gestor.listarActivos()).extracting(DocenteDTO::dni).containsExactly("27456123");
    }

    @Test
    void darDeAlta() {
        when(docenteDAO.buscarPorId("30111222")).thenReturn(Optional.empty());

        gestor.darDeAlta(new DocenteDTO(" 30111222 ", " María  José", "Núñez", null));

        ArgumentCaptor<Docente> guardado = ArgumentCaptor.forClass(Docente.class);
        verify(docenteDAO).guardar(guardado.capture());
        assertThat(guardado.getValue().getApellidoYNombre()).isEqualTo("Núñez, María José");
        assertThat(guardado.getValue().getDni()).isEqualTo("30111222");
    }

    @Test
    void darDeAltaConDniExistenteEsConflictoAunqueEsteInactivo() {
        when(docenteDAO.buscarPorId("20147852")).thenReturn(Optional.of(docenteInactivo("20147852", "Hugo", "Benítez")));

        ReglaNegocioException e = regla(() -> gestor.darDeAlta(new DocenteDTO("20147852", "Hugo", "Benítez", null)));

        assertThat(e.getTipo()).isEqualTo(TipoError.CONFLICTO);
        assertThat(e.getMessage()).isEqualTo(Mensajes.DOCENTE_EXISTENTE);
    }

    @Test
    void darDeAltaValidaFormatos() {
        ReglaNegocioException e = regla(() -> gestor.darDeAlta(new DocenteDTO("123", "Ana3", null, null)));
        assertThat(e.getErrores()).containsOnlyKeys("dni", "nombre", "apellido");
        verify(docenteDAO, never()).guardar(any());
    }

    @Test
    void modificarNoCambiaElDni() {
        when(docenteDAO.buscarPorId("27456123")).thenReturn(Optional.of(gomez));

        gestor.modificar(new DocenteDTO("27456123", "Laura Inés", "Gómez", null));

        assertThat(gomez.getApellidoYNombre()).isEqualTo("Gómez, Laura Inés");
        verify(docenteDAO).actualizar(gomez);
    }

    @Test
    void modificarInactivoOInexistente() {
        when(docenteDAO.buscarPorId("20147852")).thenReturn(Optional.of(docenteInactivo("20147852", "Hugo", "Benítez")));
        assertThat(regla(() -> gestor.modificar(new DocenteDTO("20147852", "Hugo", "Benítez", null))).getMessage())
                .isEqualTo(Mensajes.DOCENTE_INACTIVO);
        assertThat(catchThrowableOfType(NoEncontradoException.class, () -> gestor.modificar(new DocenteDTO(null, "A", "B", null))))
                .hasMessage(Mensajes.DOCENTE_NO_ENCONTRADO);
    }

    @Test
    void desactivarTambienDesactivaSusAsignacionesConLaFechaDeHoy() {
        CarreraMateria cm = asociacion(1, carrera(1, "ISI"), materia(1, "Bases de Datos"), 3);
        AsignacionDocente a1 = asignacion(1, gomez, cm);
        AsignacionDocente a2 = asignacion(2, gomez, asociacion(2, carrera(1, "ISI"), materia(2, "PyE"), 2));
        when(docenteDAO.buscarPorId("27456123")).thenReturn(Optional.of(gomez));
        when(asignacionDAO.listarActivasPorDocente("27456123")).thenReturn(List.of(a1, a2));

        gestor.desactivar("27456123");

        assertThat(gomez.estaActivo()).isFalse();
        assertThat(List.of(a1, a2)).allSatisfy(a -> {
            assertThat(a.getEstado()).isEqualTo(EstadoRegistro.INACTIVO);
            assertThat(a.getFechaBaja()).isEqualTo(HOY);
        });
        verify(asignacionDAO).actualizar(a1);
        verify(asignacionDAO).actualizar(a2);
        verify(docenteDAO).actualizar(gomez);
    }

    @Test
    void desactivarUnInactivo() {
        when(docenteDAO.buscarPorId("20147852")).thenReturn(Optional.of(docenteInactivo("20147852", "Hugo", "Benítez")));
        assertThat(regla(() -> gestor.desactivar("20147852")).getTipo()).isEqualTo(TipoError.REGLA);
        verify(asignacionDAO, never()).listarActivasPorDocente(any());
    }

    @Test
    void reactivar() {
        Docente benitez = docenteInactivo("20147852", "Hugo", "Benítez");
        when(docenteDAO.buscarPorId("20147852")).thenReturn(Optional.of(benitez));

        gestor.reactivar("20147852");

        assertThat(benitez.estaActivo()).isTrue();
        verify(docenteDAO).actualizar(benitez);
        assertThat(regla(() -> gestor.reactivar("20147852")).getMessage()).isEqualTo(Mensajes.DOCENTE_YA_ACTIVO);
    }
}
