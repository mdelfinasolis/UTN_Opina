package utnopina.servicios.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static utnopina.servicios.impl.CatalogoDePrueba.alumno;
import static utnopina.servicios.impl.CatalogoDePrueba.carrera;
import static utnopina.servicios.impl.CatalogoDePrueba.carreraInactiva;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import utnopina.dominio.Alumno;
import utnopina.dominio.Carrera;
import utnopina.dominio.EstadoCuenta;
import utnopina.dominio.EstadoRegistro;
import utnopina.dto.AlumnoDTO;
import utnopina.dto.FiltroAlumnoDTO;
import utnopina.dto.PaginaDTO;
import utnopina.infraestructura.seguridad.GestorSesion;
import utnopina.persistencia.dao.AlumnoDAO;
import utnopina.persistencia.dao.CarreraDAO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.persistencia.dao.MateriaEnCursoDAO;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

@ExtendWith(MockitoExtension.class)
class GestorAlumnoImplTest {

    @Mock
    private AlumnoDAO alumnoDAO;
    @Mock
    private CarreraDAO carreraDAO;
    @Mock
    private MateriaEnCursoDAO materiaEnCursoDAO;
    @Mock
    private GestorSesion sesiones;

    private GestorAlumnoImpl gestor;

    private final Carrera isi = carrera(1, "Ingeniería en Sistemas de Información");
    private final Carrera industrial = carrera(2, "Ingeniería Industrial");
    private final Carrera tecnicatura = carreraInactiva(5, "Tecnicatura Universitaria en Programación");

    @BeforeEach
    void crear() {
        DAOFactory fabrica = mock(DAOFactory.class);
        when(fabrica.getAlumnoDAO()).thenReturn(alumnoDAO);
        when(fabrica.getCarreraDAO()).thenReturn(carreraDAO);
        when(fabrica.getMateriaEnCursoDAO()).thenReturn(materiaEnCursoDAO);
        DAOFactory.establecerInstancia(fabrica);
        gestor = new GestorAlumnoImpl(sesiones);
        lenient().when(carreraDAO.buscarPorId(1L)).thenReturn(Optional.of(isi));
        lenient().when(carreraDAO.buscarPorId(2L)).thenReturn(Optional.of(industrial));
        lenient().when(carreraDAO.buscarPorId(5L)).thenReturn(Optional.of(tecnicatura));
    }

    private ReglaNegocioException regla(Runnable r) {
        return catchThrowableOfType(ReglaNegocioException.class, r::run);
    }

    private static AlumnoDTO dto(Integer legajo, String dni, String correo, Long... carreras) {
        return new AlumnoDTO(legajo, dni, "Paula", "Rivas", correo, List.of(carreras), null, null);
    }

    @Test
    void buscarDevuelveLaPaginaConElTotalDeLaBase() {
        FiltroAlumnoDTO f = new FiltroAlumnoDTO();
        f.setPagina(1);
        when(alumnoDAO.buscar(f)).thenReturn(List.of(alumno(24817, "Camila", "Herrera", industrial, isi)));
        when(alumnoDAO.contar(f)).thenReturn(11L);

        PaginaDTO<AlumnoDTO> pagina = gestor.buscar(f);

        assertThat(pagina.getPagina()).isEqualTo(1);
        assertThat(pagina.getTotalPaginas()).isEqualTo(2);
        AlumnoDTO camila = pagina.getElementos().get(0);
        assertThat(camila.carreras()).containsExactly(isi.getNombre(), industrial.getNombre());
        assertThat(camila.idsCarreras()).containsExactly(1L, 2L);
        assertThat(camila.estado()).isEqualTo("ACTIVO");
    }

    @Nested
    class DarDeAlta {

        @Test
        void registraActivoConCuentaPendienteYCorreoEnMinusculas() {
            when(alumnoDAO.buscarPorId(26001)).thenReturn(Optional.empty());
            when(alumnoDAO.buscarPorDni("45123789")).thenReturn(Optional.empty());
            when(alumnoDAO.buscarPorCorreo("privas@frsf.utn.edu.ar")).thenReturn(Optional.empty());

            gestor.darDeAlta(dto(26001, "45123789", " PRivas@FRSF.utn.edu.ar ", 1L, 1L, 2L));

            ArgumentCaptor<Alumno> guardado = ArgumentCaptor.forClass(Alumno.class);
            verify(alumnoDAO).guardar(guardado.capture());
            Alumno a = guardado.getValue();
            assertThat(a.getCorreoInstitucional()).isEqualTo("privas@frsf.utn.edu.ar");
            assertThat(a.estaActivo()).isTrue();
            assertThat(a.getEstadoCuenta()).isEqualTo(EstadoCuenta.PENDIENTE_ACTIVACION);
            assertThat(a.getCarreras()).containsExactlyInAnyOrder(isi, industrial);
        }

        @Test
        void legajoDniOCorreoRepetidosSonConflicto() {
            Alumno camila = alumno(24817, "Camila", "Herrera", isi);
            when(alumnoDAO.buscarPorId(24817)).thenReturn(Optional.of(camila));
            ReglaNegocioException e = regla(() -> gestor.darDeAlta(dto(24817, "45123789", "p@frsf.utn.edu.ar", 1L)));
            assertThat(e.getTipo()).isEqualTo(TipoError.CONFLICTO);
            assertThat(e.getMessage()).isEqualTo(Mensajes.ALUMNO_EXISTENTE);

            when(alumnoDAO.buscarPorId(26001)).thenReturn(Optional.empty());
            when(alumnoDAO.buscarPorDni("45123789")).thenReturn(Optional.empty());
            when(alumnoDAO.buscarPorCorreo("cherrera@frsf.utn.edu.ar")).thenReturn(Optional.of(camila));
            assertThat(regla(() -> gestor.darDeAlta(dto(26001, "45123789", "CHerrera@frsf.utn.edu.ar", 1L))).getTipo())
                    .isEqualTo(TipoError.CONFLICTO);
            verify(alumnoDAO, never()).guardar(any());
        }

        @Test
        void carrerasInactivasOInexistentesNoSeAdmiten() {
            assertThat(regla(() -> gestor.darDeAlta(dto(26001, "45123789", "p@frsf.utn.edu.ar", 1L, 5L))).getErrores())
                    .containsEntry("idsCarreras", Mensajes.CARRERAS_NO_DISPONIBLES);
            assertThat(regla(() -> gestor.darDeAlta(dto(26001, "45123789", "p@frsf.utn.edu.ar", 99L))).getErrores())
                    .containsEntry("idsCarreras", Mensajes.CARRERAS_NO_DISPONIBLES);
            assertThat(regla(() -> gestor.darDeAlta(new AlumnoDTO(26001, "45123789", "Paula", "Rivas",
                    "p@frsf.utn.edu.ar", null, null, null))).getErrores())
                    .containsEntry("idsCarreras", Mensajes.OBLIGATORIO);
        }

        @Test
        void validaTodosLosCamposALaVez() {
            ReglaNegocioException e = regla(() -> gestor.darDeAlta(
                    new AlumnoDTO(0, "12", "Ana1", "", "ana@gmail.com", List.of(), null, null)));
            assertThat(e.getErrores())
                    .containsOnlyKeys("legajo", "dni", "nombre", "apellido", "correoInstitucional", "idsCarreras");
            verify(alumnoDAO, never()).buscarPorId(anyInt());
        }
    }

    @Nested
    class Modificar {

        private Alumno camila;

        @BeforeEach
        void preparar() {
            camila = alumno(24817, "Camila", "Herrera", isi, industrial, tecnicatura);
            lenient().when(alumnoDAO.buscarPorId(24817)).thenReturn(Optional.of(camila));
            lenient().when(alumnoDAO.buscarPorCorreo(any())).thenReturn(Optional.empty());
        }

        @Test
        void quitarUnaCarreraActivaQuitaSusMateriasEnCursoYConservaLasInactivas() {
            gestor.modificar(new AlumnoDTO(24817, "1", "Camila Belén", "Herrera", "cherrera@frsf.utn.edu.ar",
                    List.of(1L), null, null));

            assertThat(camila.getCarreras()).containsExactlyInAnyOrder(isi, tecnicatura);
            verify(materiaEnCursoDAO).eliminarPorAlumnoYCarrera(24817, 2L);
            verify(materiaEnCursoDAO, never()).eliminarPorAlumnoYCarrera(24817, 5L);
            assertThat(camila.getNombre()).isEqualTo("Camila Belén");
            assertThat(camila.getDni()).isEqualTo("40024817");
            verify(alumnoDAO).actualizar(camila);
        }

        @Test
        void agregarUnaCarreraYMantenerLaInactivaSiSeEnvia() {
            Carrera civil = carrera(3, "Ingeniería Civil");
            when(carreraDAO.buscarPorId(3L)).thenReturn(Optional.of(civil));

            gestor.modificar(new AlumnoDTO(24817, null, "Camila", "Herrera", "cherrera@frsf.utn.edu.ar",
                    List.of(1L, 2L, 3L, 5L), null, null));

            assertThat(camila.getCarreras()).containsExactlyInAnyOrder(isi, industrial, civil, tecnicatura);
            verify(materiaEnCursoDAO, never()).eliminarPorAlumnoYCarrera(anyInt(), anyLong());
        }

        @Test
        void correoDeOtroAlumnoEsConflicto() {
            when(alumnoDAO.buscarPorCorreo("fluna@frsf.utn.edu.ar"))
                    .thenReturn(Optional.of(alumno(22964, "Federico", "Luna")));

            ReglaNegocioException e = regla(() -> gestor.modificar(new AlumnoDTO(24817, null, "Camila", "Herrera",
                    "FLuna@frsf.utn.edu.ar", List.of(1L), null, null)));

            assertThat(e.getMessage()).isEqualTo(Mensajes.CORREO_DE_OTRO_ALUMNO);
            verify(alumnoDAO, never()).actualizar(any());
        }

        @Test
        void suPropioCorreoNoEsConflicto() {
            when(alumnoDAO.buscarPorCorreo("camila@frsf.utn.edu.ar")).thenReturn(Optional.of(camila));

            gestor.modificar(new AlumnoDTO(24817, null, "Camila", "Herrera", "camila@frsf.utn.edu.ar",
                    List.of(1L), null, null));

            verify(alumnoDAO).actualizar(camila);
        }

        @Test
        void exigeAlMenosUnaCarreraActivaYSoloCarrerasValidas() {
            assertThat(regla(() -> gestor.modificar(new AlumnoDTO(24817, null, "Camila", "Herrera",
                    "cherrera@frsf.utn.edu.ar", List.of(5L), null, null))).getErrores())
                    .containsEntry("idsCarreras", Mensajes.OBLIGATORIO);
            when(carreraDAO.buscarPorId(6L)).thenReturn(Optional.of(carreraInactiva(6, "Otra inactiva")));
            assertThat(regla(() -> gestor.modificar(new AlumnoDTO(24817, null, "Camila", "Herrera",
                    "cherrera@frsf.utn.edu.ar", List.of(1L, 6L), null, null))).getErrores())
                    .containsEntry("idsCarreras", Mensajes.CARRERAS_NO_DISPONIBLES);
        }

        @Test
        void alumnoInactivoOInexistente() {
            camila.desactivar();
            assertThat(regla(() -> gestor.modificar(dto(24817, null, "c@frsf.utn.edu.ar", 1L))).getMessage())
                    .isEqualTo(Mensajes.ALUMNO_INACTIVO);
            assertThat(catchThrowableOfType(NoEncontradoException.class,
                    () -> gestor.modificar(dto(null, null, "c@frsf.utn.edu.ar", 1L))))
                    .hasMessage(Mensajes.ALUMNO_NO_ENCONTRADO);
        }
    }

    @Nested
    class DesactivarYReactivar {

        @Test
        void desactivarQuitaMateriasEnCursoYCierraSusSesiones() {
            Alumno federico = alumno(22964, "Federico", "Luna", isi);
            when(alumnoDAO.buscarPorId(22964)).thenReturn(Optional.of(federico));

            gestor.desactivar(22964);

            assertThat(federico.getEstado()).isEqualTo(EstadoRegistro.INACTIVO);
            InOrder orden = inOrder(materiaEnCursoDAO, alumnoDAO, sesiones);
            orden.verify(materiaEnCursoDAO).eliminarPorAlumno(22964);
            orden.verify(alumnoDAO).actualizar(federico);
            orden.verify(sesiones).cerrarSesionesDe(22964);
        }

        @Test
        void desactivarUnInactivo() {
            Alumno quiroga = alumno(21877, "Nicolás", "Quiroga");
            quiroga.desactivar();
            when(alumnoDAO.buscarPorId(21877)).thenReturn(Optional.of(quiroga));

            assertThat(regla(() -> gestor.desactivar(21877)).getTipo()).isEqualTo(TipoError.REGLA);
            verify(sesiones, never()).cerrarSesionesDe(any());
        }

        @Test
        void reactivarConservaSusCarreras() {
            Alumno quiroga = alumno(21877, "Nicolás", "Quiroga", isi);
            quiroga.desactivar();
            when(alumnoDAO.buscarPorId(21877)).thenReturn(Optional.of(quiroga));

            gestor.reactivar(21877);

            assertThat(quiroga.estaActivo()).isTrue();
            assertThat(quiroga.getCarreras()).containsExactly(isi);
            verify(alumnoDAO).actualizar(quiroga);
            assertThat(regla(() -> gestor.reactivar(21877)).getMessage()).isEqualTo(Mensajes.ALUMNO_YA_ACTIVO);
        }

        @Test
        void reactivarInexistente() {
            assertThat(catchThrowableOfType(NoEncontradoException.class, () -> gestor.reactivar(99999)))
                    .hasMessage(Mensajes.ALUMNO_NO_ENCONTRADO);
        }
    }
}
