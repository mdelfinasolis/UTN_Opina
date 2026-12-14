package utnopina.infraestructura.importacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import utnopina.dominio.Carrera;
import utnopina.dominio.Materia;
import utnopina.dto.AlumnoDTO;
import utnopina.dto.AsignacionDTO;
import utnopina.dto.AsociacionCarreraMateriaDTO;
import utnopina.dto.CarreraDTO;
import utnopina.dto.DocenteDTO;
import utnopina.dto.FilaRechazadaDTO;
import utnopina.dto.MateriaDTO;
import utnopina.dto.MateriaEnCursoDTO;
import utnopina.dto.ResultadoImportacionDTO;
import utnopina.persistencia.dao.CarreraDAO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.persistencia.dao.MateriaDAO;
import utnopina.servicios.IGestorAlumno;
import utnopina.servicios.IGestorAsignacion;
import utnopina.servicios.IGestorCarrera;
import utnopina.servicios.IGestorCursada;
import utnopina.servicios.IGestorDocente;
import utnopina.servicios.IGestorMateria;
import utnopina.servicios.IGestorPlanEstudio;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

/**
 * Pruebas del «Template Method» {@link ImportadorDatos} y de sus siete subclases: columnas requeridas, búsqueda de
 * carreras y materias por nombre, conversión de cada fila al DTO del gestor y armado del motivo de rechazo.
 */
@ExtendWith(MockitoExtension.class)
class ImportadoresTest {

    @Mock
    private CarreraDAO carreraDAO;
    @Mock
    private MateriaDAO materiaDAO;
    @Mock
    private IGestorAlumno gestorAlumno;
    @Mock
    private IGestorCarrera gestorCarrera;
    @Mock
    private IGestorMateria gestorMateria;
    @Mock
    private IGestorDocente gestorDocente;
    @Mock
    private IGestorPlanEstudio gestorPlanEstudio;
    @Mock
    private IGestorCursada gestorCursada;
    @Mock
    private IGestorAsignacion gestorAsignacion;

    @BeforeEach
    void crear() {
        DAOFactory fabrica = mock(DAOFactory.class);
        lenient().when(fabrica.getCarreraDAO()).thenReturn(carreraDAO);
        lenient().when(fabrica.getMateriaDAO()).thenReturn(materiaDAO);
        DAOFactory.establecerInstancia(fabrica);
        lenient().when(carreraDAO.buscarActivaPorNombre(anyString())).thenReturn(Optional.empty());
        lenient().when(materiaDAO.buscarActivaPorNombre(anyString())).thenReturn(Optional.empty());
        carrera(1, "Ingeniería en Sistemas de Información");
        carrera(3, "Ingeniería Civil");
        materia(12, "Física II");
    }

    private void carrera(long id, String nombre) {
        Carrera c = new Carrera(nombre);
        ReflectionTestUtils.setField(c, "id", id);
        lenient().when(carreraDAO.buscarActivaPorNombre(nombre)).thenReturn(Optional.of(c));
    }

    private void materia(long id, String nombre) {
        Materia m = new Materia(nombre, null);
        ReflectionTestUtils.setField(m, "id", id);
        lenient().when(materiaDAO.buscarActivaPorNombre(nombre)).thenReturn(Optional.of(m));
    }

    /**
     * Arma un archivo: la primera lista son los encabezados; cada fila siguiente se numera desde 2.
     */
    private static ArchivoTabular archivo(List<String> encabezados, List<?>... filas) {
        List<Fila> leidas = new java.util.ArrayList<>();
        for (int i = 0; i < filas.length; i++) {
            Map<String, String> valores = new LinkedHashMap<>();
            for (int c = 0; c < encabezados.size(); c++) {
                valores.put(encabezados.get(c), String.valueOf(filas[i].get(c)));
            }
            leidas.add(new Fila(i + 2, valores));
        }
        return new ArchivoTabular(encabezados, leidas);
    }

    private static List<String> fila(String... valores) {
        return Arrays.asList(valores);
    }

    // ------------------------------------------------------------------ Template Method

    @Test
    void siFaltanColumnasNoRegistraNingunaFila() {
        ArchivoTabular a = archivo(List.of("legajo", "nombre"), fila("26100", "Ana"));

        ReglaNegocioException e = catchThrowableOfType(ReglaNegocioException.class,
                () -> new ImportadorAlumnos(gestorAlumno).importar(a));

        assertThat(e.getTipo()).isEqualTo(TipoError.VALIDACION);
        assertThat(e.getMessage()).isEqualTo(Mensajes.COLUMNAS_FALTANTES);
        assertThat(e.getErrores()).containsEntry("archivo",
                "Columnas faltantes: dni, apellido, correo_institucional, carreras.");
        verifyNoInteractions(gestorAlumno);
    }

    @Test
    void lasColumnasDeMasNoImportan() {
        ArchivoTabular a = archivo(List.of("observaciones", "nombre"), fila("x", "Ingeniería Química"));

        ResultadoImportacionDTO r = new ImportadorCarreras(gestorCarrera).importar(a);

        assertThat(r.filasRegistradas()).isEqualTo(1);
        verify(gestorCarrera).darDeAlta(new CarreraDTO(null, "Ingeniería Química", null));
    }

    @Test
    void cuentaLasRegistradasYExplicaCadaRechazo() {
        lenient().doThrow(new ReglaNegocioException(TipoError.CONFLICTO, Mensajes.CARRERA_DUPLICADA))
                .when(gestorCarrera).darDeAlta(new CarreraDTO(null, "Ingeniería Civil", null));
        lenient().doThrow(ReglaNegocioException.validacion(Map.of("nombre", Mensajes.OBLIGATORIO)))
                .when(gestorCarrera).darDeAlta(new CarreraDTO(null, "", null));
        ArchivoTabular a = archivo(List.of("nombre"), fila("Ingeniería Química"), fila("Ingeniería Civil"), fila(""));

        ResultadoImportacionDTO r = new ImportadorCarreras(gestorCarrera).importar(a);

        assertThat(r.filasRegistradas()).isEqualTo(1);
        assertThat(r.filasRechazadas()).containsExactly(
                new FilaRechazadaDTO(3, Mensajes.CARRERA_DUPLICADA),
                new FilaRechazadaDTO(4, "nombre: " + Mensajes.OBLIGATORIO));
    }

    @Test
    void unNoEncontradoRechazaLaFilaConSuMensaje() {
        doThrow(new NoEncontradoException(Mensajes.DOCENTE_NO_ENCONTRADO)).when(gestorAsignacion).asignar(any());
        ArchivoTabular a = archivo(List.of("dni_docente", "carrera", "materia"),
                fila("99999999", "Ingeniería Civil", "Física II"));

        ResultadoImportacionDTO r = new ImportadorAsignaciones(gestorAsignacion).importar(a);

        assertThat(r.filasRechazadas()).containsExactly(new FilaRechazadaDTO(2, Mensajes.DOCENTE_NO_ENCONTRADO));
    }

    @Test
    void unErrorImprevistoRechazaSoloEsaFila() {
        lenient().doThrow(new IllegalStateException("caída")).when(gestorDocente)
                .darDeAlta(new DocenteDTO("30222333", "Rocío", "Fernández", null));
        ArchivoTabular a = archivo(List.of("dni", "nombre", "apellido"),
                fila("30222333", "Rocío", "Fernández"), fila("31444555", "Tomás", "Aguirre"));

        ResultadoImportacionDTO r = new ImportadorDocentes(gestorDocente).importar(a);

        assertThat(r.filasRegistradas()).isEqualTo(1);
        assertThat(r.filasRechazadas()).containsExactly(new FilaRechazadaDTO(2, Mensajes.FILA_NO_REGISTRADA));
        verify(gestorDocente).darDeAlta(new DocenteDTO("31444555", "Tomás", "Aguirre", null));
    }

    // ------------------------------------------------------------------ subclases

    @Test
    void materiasSinCarreras() {
        ArchivoTabular a = archivo(List.of("nombre", "descripcion"), fila("Termodinámica", ""));

        new ImportadorMaterias(gestorMateria).importar(a);

        verify(gestorMateria).darDeAlta(new MateriaDTO(null, "Termodinámica", "", List.of(), null));
    }

    @Test
    void alumnoConVariasCarrerasYCerosALaIzquierda() {
        ArchivoTabular a = archivo(List.of("legajo", "dni", "nombre", "apellido", "correo_institucional", "carreras"),
                fila("026101", "40111222", "Ana", "Pérez", "aperez@frsf.utn.edu.ar",
                        "Ingeniería en Sistemas de Información | Ingeniería Civil |"));

        ResultadoImportacionDTO r = new ImportadorAlumnos(gestorAlumno).importar(a);

        assertThat(r.filasRegistradas()).isEqualTo(1);
        verify(gestorAlumno).darDeAlta(new AlumnoDTO(26101, "40111222", "Ana", "Pérez", "aperez@frsf.utn.edu.ar",
                List.of(1L, 3L), null, null));
    }

    @Test
    void alumnoRechazadoAntesDeLlegarAlGestor() {
        ArchivoTabular a = archivo(List.of("legajo", "dni", "nombre", "apellido", "correo_institucional", "carreras"),
                fila("26X02", "40111222", "Ana", "Pérez", "a@frsf.utn.edu.ar", "Ingeniería Civil"),
                fila("26103", "40111223", "Ana", "Pérez", "b@frsf.utn.edu.ar", "Ingeniería Civil|Medicina"));

        ResultadoImportacionDTO r = new ImportadorAlumnos(gestorAlumno).importar(a);

        assertThat(r.filasRechazadas()).containsExactly(
                new FilaRechazadaDTO(2, "legajo: " + Mensajes.FORMATO_LEGAJO),
                new FilaRechazadaDTO(3, "carreras: No existe una carrera activa llamada «Medicina»."));
        verifyNoInteractions(gestorAlumno);
    }

    @Test
    void alumnoSinLegajoNiCarrerasLoValidaElGestorConNombresDeColumna() {
        Map<String, String> errores = new LinkedHashMap<>();
        errores.put("legajo", Mensajes.OBLIGATORIO);
        errores.put("correoInstitucional", Mensajes.OBLIGATORIO);
        errores.put("idsCarreras", Mensajes.OBLIGATORIO);
        doThrow(ReglaNegocioException.validacion(errores)).when(gestorAlumno).darDeAlta(any());
        ArchivoTabular a = archivo(List.of("legajo", "dni", "nombre", "apellido", "correo_institucional", "carreras"),
                fila("", "40111222", "Ana", "Pérez", "", ""));

        ResultadoImportacionDTO r = new ImportadorAlumnos(gestorAlumno).importar(a);

        ArgumentCaptor<AlumnoDTO> enviado = ArgumentCaptor.forClass(AlumnoDTO.class);
        verify(gestorAlumno).darDeAlta(enviado.capture());
        assertThat(enviado.getValue().legajo()).isNull();
        assertThat(enviado.getValue().idsCarreras()).isEmpty();
        assertThat(r.filasRechazadas()).singleElement().extracting(FilaRechazadaDTO::motivo).isEqualTo(
                "legajo: " + Mensajes.OBLIGATORIO + " correo_institucional: " + Mensajes.OBLIGATORIO
                        + " carreras: " + Mensajes.OBLIGATORIO);
    }

    @Test
    void asociacionPorNombres() {
        ArchivoTabular a = archivo(List.of("carrera", "materia", "anio_plan"),
                fila("Ingeniería Civil", "Física II", "2"),
                fila("Ingeniería Civil", "Física II", "dos"),
                fila("Ingeniería Civil", "Robótica", "1"),
                fila("Medicina", "Física II", "1"));

        ResultadoImportacionDTO r = new ImportadorAsociaciones(gestorPlanEstudio).importar(a);

        verify(gestorPlanEstudio).asociar(new AsociacionCarreraMateriaDTO(3L, 12L, 2, null, false));
        assertThat(r.filasRechazadas()).containsExactly(
                new FilaRechazadaDTO(3, "anio_plan: " + Mensajes.FORMATO_ANIO_PLAN),
                new FilaRechazadaDTO(4, "materia: No existe una materia activa llamada «Robótica»."),
                new FilaRechazadaDTO(5, "carrera: No existe una carrera activa llamada «Medicina»."));
    }

    @Test
    void asociacionConCeldasVaciasLaValidaElGestor() {
        doThrow(ReglaNegocioException.validacion(Map.of("idCarrera", Mensajes.OBLIGATORIO,
                "anioPlan", Mensajes.FORMATO_ANIO_PLAN))).when(gestorPlanEstudio).asociar(any());
        ArchivoTabular a = archivo(List.of("carrera", "materia", "anio_plan"), fila("", "Física II", ""));

        ResultadoImportacionDTO r = new ImportadorAsociaciones(gestorPlanEstudio).importar(a);

        verify(gestorPlanEstudio).asociar(new AsociacionCarreraMateriaDTO(null, 12L, 0, null, false));
        assertThat(r.filasRechazadas().get(0).motivo())
                .contains("carrera: " + Mensajes.OBLIGATORIO)
                .contains("anio_plan: " + Mensajes.FORMATO_ANIO_PLAN);
    }

    @Test
    void materiaEnCursoUsaLaColumnaLegajoAlumno() {
        lenient().doThrow(ReglaNegocioException.validacion(Map.of("legajo", Mensajes.OBLIGATORIO)))
                .when(gestorCursada).registrarMateriaEnCurso(new MateriaEnCursoDTO(null, null, 1L, null, 12L, null));
        ArchivoTabular a = archivo(List.of("legajo_alumno", "carrera", "materia"),
                fila("24817", "Ingeniería en Sistemas de Información", "Física II"),
                fila("", "Ingeniería en Sistemas de Información", "Física II"),
                fila("24.817", "Ingeniería en Sistemas de Información", "Física II"));

        ResultadoImportacionDTO r = new ImportadorMateriasEnCurso(gestorCursada).importar(a);

        verify(gestorCursada).registrarMateriaEnCurso(new MateriaEnCursoDTO(null, 24817, 1L, null, 12L, null));
        assertThat(r.filasRechazadas()).containsExactly(
                new FilaRechazadaDTO(3, "legajo_alumno: " + Mensajes.OBLIGATORIO),
                new FilaRechazadaDTO(4, "legajo_alumno: " + Mensajes.FORMATO_LEGAJO));
    }

    @Test
    void asignacionPorNombres() {
        ArchivoTabular a = archivo(List.of("dni_docente", "carrera", "materia"),
                fila("30222333", "Ingeniería Civil", "Física II"),
                fila("30222333", "Ingeniería Civil", ""));

        new ImportadorAsignaciones(gestorAsignacion).importar(a);

        verify(gestorAsignacion).asignar(new AsignacionDTO(null, "30222333", null, 3L, 12L));
        verify(gestorAsignacion).asignar(new AsignacionDTO(null, "30222333", null, 3L, null));
        verify(gestorAsignacion, never()).asignar(new AsignacionDTO(null, "30222333", null, null, 12L));
    }
}
