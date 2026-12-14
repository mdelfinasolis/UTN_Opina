package utnopina.presentacion;

import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import utnopina.dto.AlumnoDTO;
import utnopina.dto.AsignacionDTO;
import utnopina.dto.AsociacionCarreraMateriaDTO;
import utnopina.dto.CarreraDTO;
import utnopina.dto.DocenteDTO;
import utnopina.dto.FiltroAlumnoDTO;
import utnopina.dto.FiltroCatalogoDTO;
import utnopina.dto.ImportacionDTO;
import utnopina.dto.MateriaDTO;
import utnopina.dto.MateriaEnCursoDTO;
import utnopina.dto.PaginaDTO;
import utnopina.dto.ResultadoImportacionDTO;
import utnopina.infraestructura.importacion.TipoImportacion;
import utnopina.servicios.IGestorAlumno;
import utnopina.servicios.IGestorAsignacion;
import utnopina.servicios.IGestorCarrera;
import utnopina.servicios.IGestorCursada;
import utnopina.servicios.IGestorDocente;
import utnopina.servicios.IGestorImportacion;
import utnopina.servicios.IGestorMateria;
import utnopina.servicios.IGestorPlanEstudio;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

/** Contrato HTTP de CU14 a CU38: ABM del administrador, plan de estudios, cursada, asignaciones e importación. */
class ControladorAdministracionTest extends PruebaControlador {

    private IGestorAlumno alumnos;
    private IGestorCarrera carreras;
    private IGestorMateria materias;
    private IGestorDocente docentes;
    private IGestorPlanEstudio plan;
    private IGestorCursada cursada;
    private IGestorAsignacion asignaciones;
    private IGestorImportacion importacion;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        alumnos = mock(IGestorAlumno.class);
        carreras = mock(IGestorCarrera.class);
        materias = mock(IGestorMateria.class);
        docentes = mock(IGestorDocente.class);
        plan = mock(IGestorPlanEstudio.class);
        cursada = mock(IGestorCursada.class);
        asignaciones = mock(IGestorAsignacion.class);
        importacion = mock(IGestorImportacion.class);
        mvc = mvc(new ControladorAlumnos(alumnos), new ControladorCatalogo(carreras, materias, docentes),
                new ControladorPlanEstudio(plan), new ControladorCursada(cursada),
                new ControladorAsignaciones(asignaciones), new ControladorImportacion(importacion));
    }

    @Nested
    @DisplayName("CU14 a CU17 y CU38 Alumnos")
    class Alumnos {

        @Test
        void buscarPasaLosFiltrosAlGestor() throws Exception {
            when(alumnos.buscar(any())).thenReturn(new PaginaDTO<>());
            mvc.perform(get("/api/admin/alumnos").param("apellido", "Herr").param("estado", "ACTIVO").param("pagina", "1"))
                    .andExpect(status().isOk());
            ArgumentCaptor<FiltroAlumnoDTO> filtro = ArgumentCaptor.forClass(FiltroAlumnoDTO.class);
            verify(alumnos).buscar(filtro.capture());
            assertEquals("Herr", filtro.getValue().getApellido());
            assertEquals("ACTIVO", filtro.getValue().getEstado());
            assertEquals(1, filtro.getValue().getPagina());
        }

        @Test
        void legajoConLetrasEnElFiltroDa400ConElFormatoDelLegajo() throws Exception {
            mvc.perform(get("/api/admin/alumnos").param("legajo", "abc"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.legajo", is(Mensajes.FORMATO_LEGAJO)));
        }

        @Test
        void altaResponde201() throws Exception {
            AlumnoDTO a = new AlumnoDTO(30001, "45000001", "Ana", "Paz", "apaz@frsf.utn.edu.ar", List.of(1L), null, null);
            mvc.perform(post("/api/admin/alumnos").contentType(MediaType.APPLICATION_JSON).content(aJson(a)))
                    .andExpect(status().isCreated());
            verify(alumnos).darDeAlta(a);
        }

        @Test
        void altaDuplicadaDa409() throws Exception {
            doThrow(new ReglaNegocioException(TipoError.CONFLICTO, "Ya existe")).when(alumnos).darDeAlta(any());
            mvc.perform(post("/api/admin/alumnos").contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isConflict());
        }

        @Test
        void modificarUsaElLegajoDeLaRutaYNoCambiaElDni() throws Exception {
            AlumnoDTO cuerpo = new AlumnoDTO(1, "99999999", "Ana", "Paz", "apaz@frsf.utn.edu.ar", List.of(1L), null, "INACTIVO");
            mvc.perform(put("/api/admin/alumnos/30001").contentType(MediaType.APPLICATION_JSON).content(aJson(cuerpo)))
                    .andExpect(status().isNoContent());
            verify(alumnos).modificar(new AlumnoDTO(30001, null, "Ana", "Paz", "apaz@frsf.utn.edu.ar", List.of(1L), null, null));
        }

        @Test
        void desactivarYReactivar() throws Exception {
            mvc.perform(post("/api/admin/alumnos/30001/desactivacion")).andExpect(status().isNoContent());
            mvc.perform(post("/api/admin/alumnos/30001/reactivacion")).andExpect(status().isNoContent());
            verify(alumnos).desactivar(30001);
            verify(alumnos).reactivar(30001);
        }

        @Test
        void alumnoInexistenteDa404() throws Exception {
            doThrow(new NoEncontradoException("No existe")).when(alumnos).desactivar(1);
            mvc.perform(post("/api/admin/alumnos/1/desactivacion")).andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("CU18 a CU29 y CU37 Carreras, materias y docentes")
    class Catalogo {

        @Test
        void carreras() throws Exception {
            when(carreras.buscar(any(FiltroCatalogoDTO.class))).thenReturn(new PaginaDTO<>());
            when(carreras.listarActivas()).thenReturn(List.of(new CarreraDTO(1L, "ISI", "ACTIVO")));
            when(carreras.listarTodas()).thenReturn(List.of());
            mvc.perform(get("/api/admin/carreras").param("texto", "ing")).andExpect(status().isOk());
            mvc.perform(get("/api/admin/carreras/activas")).andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].nombre", is("ISI")));
            mvc.perform(get("/api/admin/carreras/todas")).andExpect(status().isOk());
            mvc.perform(post("/api/admin/carreras").contentType(MediaType.APPLICATION_JSON)
                    .content(aJson(new CarreraDTO(null, "Nueva", null)))).andExpect(status().isCreated());
            mvc.perform(put("/api/admin/carreras/4").contentType(MediaType.APPLICATION_JSON)
                    .content(aJson(new CarreraDTO(9L, "Otra", "INACTIVO")))).andExpect(status().isNoContent());
            mvc.perform(post("/api/admin/carreras/4/desactivacion")).andExpect(status().isNoContent());
            verify(carreras).darDeAlta(new CarreraDTO(null, "Nueva", null));
            verify(carreras).modificar(new CarreraDTO(4L, "Otra", null));
            verify(carreras).desactivar(4L);
        }

        @Test
        void materias() throws Exception {
            when(materias.buscar(any(FiltroCatalogoDTO.class))).thenReturn(new PaginaDTO<>());
            when(materias.listarActivas()).thenReturn(List.of());
            mvc.perform(get("/api/admin/materias").param("idCarrera", "1")).andExpect(status().isOk());
            mvc.perform(get("/api/admin/materias/activas")).andExpect(status().isOk());
            MateriaDTO m = new MateriaDTO(null, "Física I", "Mecánica", List.of("ISI"), "ACTIVO");
            mvc.perform(post("/api/admin/materias").contentType(MediaType.APPLICATION_JSON).content(aJson(m)))
                    .andExpect(status().isCreated());
            mvc.perform(put("/api/admin/materias/7").contentType(MediaType.APPLICATION_JSON).content(aJson(m)))
                    .andExpect(status().isNoContent());
            mvc.perform(post("/api/admin/materias/7/desactivacion")).andExpect(status().isNoContent());
            verify(materias).darDeAlta(m);
            verify(materias).modificar(new MateriaDTO(7L, "Física I", "Mecánica", List.of(), null));
            verify(materias).desactivar(7L);
        }

        @Test
        void docentes() throws Exception {
            when(docentes.buscar(any(FiltroCatalogoDTO.class))).thenReturn(new PaginaDTO<>());
            when(docentes.listarActivos()).thenReturn(List.of(new DocenteDTO("20123456", "Ana", "Gómez", "ACTIVO")));
            mvc.perform(get("/api/admin/docentes").param("dni", "20123456")).andExpect(status().isOk());
            mvc.perform(get("/api/admin/docentes/activos")).andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].dni", is("20123456")));
            DocenteDTO d = new DocenteDTO("20123456", "Ana", "Gómez", null);
            mvc.perform(post("/api/admin/docentes").contentType(MediaType.APPLICATION_JSON).content(aJson(d)))
                    .andExpect(status().isCreated());
            mvc.perform(put("/api/admin/docentes/20123456").contentType(MediaType.APPLICATION_JSON)
                    .content(aJson(new DocenteDTO("1", "Ana María", "Gómez", "INACTIVO")))).andExpect(status().isNoContent());
            mvc.perform(post("/api/admin/docentes/20123456/desactivacion")).andExpect(status().isNoContent());
            mvc.perform(post("/api/admin/docentes/20123456/reactivacion")).andExpect(status().isNoContent());
            verify(docentes).darDeAlta(d);
            verify(docentes).modificar(new DocenteDTO("20123456", "Ana María", "Gómez", null));
            verify(docentes).desactivar("20123456");
            verify(docentes).reactivar("20123456");
        }

        @Test
        void paginaNegativaDa400() throws Exception {
            mvc.perform(get("/api/admin/docentes").param("pagina", "-1")).andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("CU30 a CU35 Plan de estudios, materias en curso y asignaciones")
    class Relaciones {

        @Test
        void planDeEstudios() throws Exception {
            AsociacionCarreraMateriaDTO a = new AsociacionCarreraMateriaDTO(1L, 3L, 2, null, true);
            mvc.perform(post("/api/admin/plan-estudio").contentType(MediaType.APPLICATION_JSON).content(aJson(a)))
                    .andExpect(status().isCreated());
            mvc.perform(put("/api/admin/plan-estudio").contentType(MediaType.APPLICATION_JSON).content(aJson(a)))
                    .andExpect(status().isNoContent());
            verify(plan).asociar(a);
            verify(plan).modificarAnio(a);
        }

        @Test
        void carreraSinAsociacionesDa422() throws Exception {
            when(plan.listarAsociaciones(5L)).thenThrow(new ReglaNegocioException(TipoError.REGLA, "Sin asociaciones"));
            when(plan.listarMateriasActivas(1L)).thenReturn(List.of());
            mvc.perform(get("/api/admin/plan-estudio/carreras/5")).andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.mensaje", is("Sin asociaciones")));
            mvc.perform(get("/api/admin/plan-estudio/carreras/1/materias-activas")).andExpect(status().isOk());
        }

        @Test
        void materiasEnCurso() throws Exception {
            when(cursada.buscarAlumnoActivo(24817)).thenReturn(
                    new AlumnoDTO(24817, "44123456", "Camila", "Herrera", null, List.of(1L), List.of("ISI"), "ACTIVO"));
            when(cursada.listarMateriasEnCurso(24817)).thenReturn(List.of());
            mvc.perform(get("/api/admin/materias-en-curso/alumnos/24817")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.carreras[0]", is("ISI")));
            mvc.perform(get("/api/admin/materias-en-curso/alumnos/24817/materias")).andExpect(status().isOk());
            MateriaEnCursoDTO m = new MateriaEnCursoDTO(null, 24817, 1L, null, 3L, null);
            mvc.perform(post("/api/admin/materias-en-curso").contentType(MediaType.APPLICATION_JSON).content(aJson(m)))
                    .andExpect(status().isCreated());
            mvc.perform(delete("/api/admin/materias-en-curso/8")).andExpect(status().isNoContent());
            verify(cursada).registrarMateriaEnCurso(m);
            verify(cursada).quitarMateriaEnCurso(8L);
        }

        @Test
        void alumnoNoEncontradoDa404ConElMensajeDeLaFicha() throws Exception {
            when(cursada.buscarAlumnoActivo(99998)).thenThrow(
                    new NoEncontradoException(Mensajes.ALUMNO_ACTIVO_NO_ENCONTRADO_LEGAJO));
            mvc.perform(get("/api/admin/materias-en-curso/alumnos/99998")).andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.mensaje", is(Mensajes.ALUMNO_ACTIVO_NO_ENCONTRADO_LEGAJO)));
        }

        @Test
        void asignaciones() throws Exception {
            when(asignaciones.listarActivas(1L, 3L)).thenReturn(
                    List.of(new AsignacionDTO(4L, "20123456", "Gómez, Ana", 1L, 3L)));
            mvc.perform(get("/api/admin/asignaciones").param("idCarrera", "1").param("idMateria", "3"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].docente", is("Gómez, Ana")));
            AsignacionDTO a = new AsignacionDTO(null, "20123456", null, 1L, 3L);
            mvc.perform(post("/api/admin/asignaciones").contentType(MediaType.APPLICATION_JSON).content(aJson(a)))
                    .andExpect(status().isCreated());
            mvc.perform(post("/api/admin/asignaciones/4/desactivacion")).andExpect(status().isNoContent());
            verify(asignaciones).asignar(a);
            verify(asignaciones).desactivar(4L);
        }

        @Test
        void asignacionExistenteDa409() throws Exception {
            doThrow(new ReglaNegocioException(TipoError.CONFLICTO, Mensajes.ASIGNACION_EXISTENTE))
                    .when(asignaciones).asignar(any());
            mvc.perform(post("/api/admin/asignaciones").contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.mensaje", is(Mensajes.ASIGNACION_EXISTENTE)));
        }
    }

    @Nested
    @DisplayName("CU36 Importar datos desde archivo")
    class Importacion {

        @Test
        void pasaElTipoElNombreYElContenidoDelArchivo() throws Exception {
            byte[] contenido = "nombre\nIngeniería Química\n".getBytes(StandardCharsets.UTF_8);
            when(importacion.importar(any())).thenReturn(new ResultadoImportacionDTO(1, List.of()));
            mvc.perform(multipart("/api/admin/importaciones")
                            .file(new MockMultipartFile("archivo", "carreras.csv", "text/csv", contenido))
                            .param("tipo", "CARRERAS"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.filasRegistradas", is(1)));
            ArgumentCaptor<ImportacionDTO> pedido = ArgumentCaptor.forClass(ImportacionDTO.class);
            verify(importacion).importar(pedido.capture());
            assertEquals(TipoImportacion.CARRERAS, pedido.getValue().tipo());
            assertEquals("carreras.csv", pedido.getValue().nombreArchivo());
            assertArrayEquals(contenido, pedido.getValue().contenido());
        }

        @Test
        void sinArchivoElGestorRecibeNulos() throws Exception {
            when(importacion.importar(any())).thenThrow(new ReglaNegocioException(TipoError.VALIDACION,
                    Mensajes.DATOS_INVALIDOS, java.util.Map.of("archivo", Mensajes.OBLIGATORIO)));
            mvc.perform(multipart("/api/admin/importaciones").param("tipo", "DOCENTES"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.archivo", is(Mensajes.OBLIGATORIO)));
            verify(importacion).importar(new ImportacionDTO(TipoImportacion.DOCENTES, null, null));
        }

        @Test
        void tipoInexistenteDa400EnElCampoTipo() throws Exception {
            mvc.perform(multipart("/api/admin/importaciones")
                            .file(new MockMultipartFile("archivo", "x.csv", "text/csv", new byte[] {1}))
                            .param("tipo", "PROFESORES"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.tipo", is(Mensajes.FORMATO_INVALIDO)));
        }
    }
}
