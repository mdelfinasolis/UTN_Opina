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
import utnopina.dominio.EstadoRegistro;
import utnopina.dominio.Materia;
import utnopina.dto.FiltroCatalogoDTO;
import utnopina.dto.MateriaDTO;
import utnopina.persistencia.dao.CarreraMateriaDAO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.persistencia.dao.MateriaDAO;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

@ExtendWith(MockitoExtension.class)
class GestorMateriaImplTest {

    @Mock
    private MateriaDAO materiaDAO;
    @Mock
    private CarreraMateriaDAO carreraMateriaDAO;

    private GestorMateriaImpl gestor;
    private final Materia bases = materia(10, "Bases de Datos");

    @BeforeEach
    void crear() {
        DAOFactory fabrica = mock(DAOFactory.class);
        when(fabrica.getMateriaDAO()).thenReturn(materiaDAO);
        when(fabrica.getCarreraMateriaDAO()).thenReturn(carreraMateriaDAO);
        DAOFactory.establecerInstancia(fabrica);
        gestor = new GestorMateriaImpl();
    }

    private ReglaNegocioException regla(Runnable r) {
        return catchThrowableOfType(ReglaNegocioException.class, r::run);
    }

    @Test
    void buscarInformaLasCarrerasDeCadaMateriaPorNombre() {
        Carrera isi = carrera(1, "Ingeniería en Sistemas de Información");
        Carrera ind = carrera(2, "Ingeniería Industrial");
        Materia pye = materia(11, "Probabilidad y Estadística");
        FiltroCatalogoDTO f = new FiltroCatalogoDTO();
        when(materiaDAO.buscar(f)).thenReturn(List.of(bases, pye));
        when(carreraMateriaDAO.listar()).thenReturn(List.of(
                asociacion(1, ind, pye, 2), asociacion(2, isi, pye, 2), asociacion(3, isi, bases, 3)));

        List<MateriaDTO> materias = gestor.buscar(f).getElementos();

        assertThat(materias).extracting(MateriaDTO::carreras).containsExactly(
                List.of("Ingeniería en Sistemas de Información"),
                List.of("Ingeniería en Sistemas de Información", "Ingeniería Industrial"));
    }

    @Test
    void buscarMateriaSinCarreras() {
        FiltroCatalogoDTO f = new FiltroCatalogoDTO();
        when(materiaDAO.buscar(f)).thenReturn(List.of(bases));
        when(carreraMateriaDAO.listar()).thenReturn(List.of());

        assertThat(gestor.buscar(f).getElementos().get(0).carreras()).isEmpty();
    }

    @Test
    void darDeAltaConDescripcionEnBlancoLaGuardaNula() {
        when(materiaDAO.buscarActivaPorNombre("Robótica")).thenReturn(Optional.empty());

        gestor.darDeAlta(new MateriaDTO(null, " Robótica ", "   ", null, null));

        ArgumentCaptor<Materia> guardada = ArgumentCaptor.forClass(Materia.class);
        verify(materiaDAO).guardar(guardada.capture());
        assertThat(guardada.getValue().getNombre()).isEqualTo("Robótica");
        assertThat(guardada.getValue().getDescripcion()).isNull();
    }

    @Test
    void darDeAltaRepetidaOInvalida() {
        when(materiaDAO.buscarActivaPorNombre("Bases de Datos")).thenReturn(Optional.of(bases));
        ReglaNegocioException e = regla(() -> gestor.darDeAlta(new MateriaDTO(null, "Bases de Datos", null, null, null)));
        assertThat(e.getTipo()).isEqualTo(TipoError.CONFLICTO);
        assertThat(e.getMessage()).isEqualTo(Mensajes.MATERIA_EXISTENTE);

        ReglaNegocioException formato = regla(() -> gestor.darDeAlta(new MateriaDTO(null, "", "d".repeat(501), null, null)));
        assertThat(formato.getErrores()).containsKeys("nombre", "descripcion");
        verify(materiaDAO, never()).guardar(any());
    }

    @Test
    void modificar() {
        when(materiaDAO.buscarPorId(10L)).thenReturn(Optional.of(bases));
        when(materiaDAO.buscarActivaPorNombre("Bases de Datos I")).thenReturn(Optional.empty());

        gestor.modificar(new MateriaDTO(10L, "Bases de Datos I", " Modelo relacional ", null, null));

        assertThat(bases.getNombre()).isEqualTo("Bases de Datos I");
        assertThat(bases.getDescripcion()).isEqualTo("Modelo relacional");
        verify(materiaDAO).actualizar(bases);
    }

    @Test
    void modificarConNombreDeOtraEsConflicto() {
        when(materiaDAO.buscarPorId(10L)).thenReturn(Optional.of(bases));
        when(materiaDAO.buscarActivaPorNombre("Física II")).thenReturn(Optional.of(materia(12, "Física II")));

        assertThat(regla(() -> gestor.modificar(new MateriaDTO(10L, "Física II", null, null, null))).getMessage())
                .isEqualTo(Mensajes.MATERIA_DUPLICADA);
    }

    @Test
    void modificarInactivaOInexistente() {
        when(materiaDAO.buscarPorId(20L)).thenReturn(Optional.of(materiaInactiva(20, "Sistemas de Gestión")));
        assertThat(regla(() -> gestor.modificar(new MateriaDTO(20L, "SG", null, null, null))).getMessage())
                .isEqualTo(Mensajes.MATERIA_INACTIVA);
        assertThat(catchThrowableOfType(NoEncontradoException.class, () -> gestor.desactivar(99L)))
                .hasMessage(Mensajes.MATERIA_NO_ENCONTRADA);
    }

    @Test
    void desactivarYListarActivas() {
        when(materiaDAO.buscarPorId(10L)).thenReturn(Optional.of(bases));
        when(materiaDAO.listarActivas()).thenReturn(List.of(materia(12, "Física II")));

        gestor.desactivar(10L);

        assertThat(bases.getEstado()).isEqualTo(EstadoRegistro.INACTIVO);
        verify(materiaDAO).actualizar(bases);
        assertThat(gestor.listarActivas()).extracting(MateriaDTO::nombre).containsExactly("Física II");
    }
}
