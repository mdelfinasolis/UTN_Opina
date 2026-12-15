package utnopina.servicios.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static utnopina.servicios.impl.CatalogoDePrueba.carrera;
import static utnopina.servicios.impl.CatalogoDePrueba.carreraInactiva;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import utnopina.dominio.Carrera;
import utnopina.dominio.EstadoRegistro;
import utnopina.dto.CarreraDTO;
import utnopina.dto.FiltroCatalogoDTO;
import utnopina.dto.PaginaDTO;
import utnopina.persistencia.dao.CarreraDAO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

@ExtendWith(MockitoExtension.class)
class GestorCarreraImplTest {

    @Mock
    private CarreraDAO carreraDAO;

    private GestorCarreraImpl gestor;
    private final Carrera isi = carrera(1, "Ingeniería en Sistemas de Información");

    @BeforeEach
    void crear() {
        DAOFactory fabrica = mock(DAOFactory.class);
        when(fabrica.getCarreraDAO()).thenReturn(carreraDAO);
        DAOFactory.establecerInstancia(fabrica);
        gestor = new GestorCarreraImpl();
    }

    private ReglaNegocioException regla(Runnable r) {
        return catchThrowableOfType(ReglaNegocioException.class, r::run);
    }

    @Test
    void buscarPagina() {
        FiltroCatalogoDTO f = new FiltroCatalogoDTO();
        f.setPagina(1);
        List<Carrera> doce = IntStream.rangeClosed(1, 12).mapToObj(i -> carrera(i, "Carrera " + i)).toList();
        when(carreraDAO.buscar(f)).thenReturn(doce);

        PaginaDTO<CarreraDTO> pagina = gestor.buscar(f);

        assertThat(pagina.getTotalElementos()).isEqualTo(12);
        assertThat(pagina.getTotalPaginas()).isEqualTo(2);
        assertThat(pagina.getElementos()).extracting(CarreraDTO::nombre).containsExactly("Carrera 11", "Carrera 12");
    }

    @Test
    void darDeAltaNormalizaElNombre() {
        when(carreraDAO.buscarActivaPorNombre("Ingeniería Civil")).thenReturn(Optional.empty());

        gestor.darDeAlta(new CarreraDTO(null, "  Ingeniería   Civil ", null));

        ArgumentCaptor<Carrera> guardada = ArgumentCaptor.forClass(Carrera.class);
        verify(carreraDAO).guardar(guardada.capture());
        assertThat(guardada.getValue().getNombre()).isEqualTo("Ingeniería Civil");
        assertThat(guardada.getValue().estaActiva()).isTrue();
    }

    @Test
    void darDeAltaConNombreDeOtraActivaEsConflicto() {
        when(carreraDAO.buscarActivaPorNombre("ingeniería en sistemas de información")).thenReturn(Optional.of(isi));

        ReglaNegocioException e = regla(() -> gestor.darDeAlta(new CarreraDTO(null, "ingeniería en sistemas de información", null)));

        assertThat(e.getTipo()).isEqualTo(TipoError.CONFLICTO);
        assertThat(e.getMessage()).isEqualTo(Mensajes.CARRERA_EXISTENTE);
        verify(carreraDAO, never()).guardar(any());
    }

    @Test
    void darDeAltaValidaElNombre() {
        ReglaNegocioException e = regla(() -> gestor.darDeAlta(new CarreraDTO(null, "x".repeat(151), null)));
        assertThat(e.getErrores()).containsEntry("nombre", Mensajes.MAXIMO_150);
        assertThat(regla(() -> gestor.darDeAlta(new CarreraDTO(null, null, null))).getErrores())
                .containsEntry("nombre", Mensajes.OBLIGATORIO);
    }

    @Test
    void modificarConSuPropioNombre() {
        when(carreraDAO.buscarPorId(1L)).thenReturn(Optional.of(isi));
        when(carreraDAO.buscarActivaPorNombre("Ingeniería en Sistemas")).thenReturn(Optional.of(isi));

        gestor.modificar(new CarreraDTO(1L, "Ingeniería en Sistemas", null));

        assertThat(isi.getNombre()).isEqualTo("Ingeniería en Sistemas");
        verify(carreraDAO).actualizar(isi);
    }

    @Test
    void modificarConNombreDeOtraActivaEsConflicto() {
        when(carreraDAO.buscarPorId(1L)).thenReturn(Optional.of(isi));
        when(carreraDAO.buscarActivaPorNombre("Ingeniería Civil")).thenReturn(Optional.of(carrera(3, "Ingeniería Civil")));

        ReglaNegocioException e = regla(() -> gestor.modificar(new CarreraDTO(1L, "Ingeniería Civil", null)));

        assertThat(e.getMessage()).isEqualTo(Mensajes.CARRERA_DUPLICADA);
        verify(carreraDAO, never()).actualizar(any());
    }

    @Test
    void modificarCarreraInactivaOInexistente() {
        when(carreraDAO.buscarPorId(5L)).thenReturn(Optional.of(carreraInactiva(5, "Tecnicatura")));
        assertThat(regla(() -> gestor.modificar(new CarreraDTO(5L, "Otra", null))).getMessage())
                .isEqualTo(Mensajes.CARRERA_INACTIVA);
        assertThat(catchThrowableOfType(NoEncontradoException.class, () -> gestor.modificar(new CarreraDTO(null, "Otra", null))))
                .hasMessage(Mensajes.CARRERA_NO_ENCONTRADA);
    }

    @Test
    void desactivar() {
        when(carreraDAO.buscarPorId(1L)).thenReturn(Optional.of(isi));

        gestor.desactivar(1L);

        assertThat(isi.getEstado()).isEqualTo(EstadoRegistro.INACTIVO);
        verify(carreraDAO).actualizar(isi);
        assertThat(regla(() -> gestor.desactivar(1L)).getTipo()).isEqualTo(TipoError.REGLA);
    }

    @Test
    void listas() {
        when(carreraDAO.listarActivas()).thenReturn(List.of(isi));
        when(carreraDAO.listar()).thenReturn(List.of(isi, carreraInactiva(5, "Tecnicatura")));

        assertThat(gestor.listarActivas()).extracting(CarreraDTO::nombre).containsExactly(isi.getNombre());
        assertThat(gestor.listarTodas()).extracting(CarreraDTO::estado).containsExactly("ACTIVO", "INACTIVO");
    }
}
