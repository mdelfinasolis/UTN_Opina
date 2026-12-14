package utnopina.presentacion;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import utnopina.dto.CarreraDTO;
import utnopina.dto.DocenteDTO;
import utnopina.dto.MateriaEnCursoDTO;
import utnopina.dto.OpinionDTO;
import utnopina.dto.RespuestaDTO;
import utnopina.servicios.IGestorConsulta;
import utnopina.servicios.IGestorOpinion;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

/** Contrato HTTP de CU07 a CU12: consulta de opiniones, carga y opiniones propias. */
class ControladorOpinionesTest extends PruebaControlador {

    private static final OpinionDTO OPINION = new OpinionDTO(null, "20123456", 3L, 1L,
            List.of(new RespuestaDTO(1L, 5, null), new RespuestaDTO(7L, null, true)));

    private IGestorConsulta consulta;
    private IGestorOpinion opinion;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        consulta = mock(IGestorConsulta.class);
        opinion = mock(IGestorOpinion.class);
        mvc = mvc(new ControladorOpiniones(consulta), new ControladorCargaOpinion(opinion),
                new ControladorMisOpiniones(opinion));
    }

    @Nested
    @DisplayName("CU07 Consultar materias y CU08 Consultar valoración")
    class Consulta {

        @Test
        void listaLasCarreras() throws Exception {
            when(consulta.listarCarreras()).thenReturn(List.of(new CarreraDTO(1L, "Ingeniería Civil", "ACTIVO")));
            mvc.perform(get("/api/consultas/carreras"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].nombre", is("Ingeniería Civil")));
        }

        @Test
        void carreraSinMateriasDa422ConElMensajeDeLaFicha() throws Exception {
            when(consulta.consultarPlan(9L)).thenThrow(new ReglaNegocioException(TipoError.REGLA, "Sin materias"));
            mvc.perform(get("/api/consultas/carreras/9/plan"))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.mensaje", is("Sin materias")));
        }

        @Test
        void carreraInexistenteDa404() throws Exception {
            when(consulta.consultarPlan(99L)).thenThrow(new NoEncontradoException("La carrera no existe."));
            mvc.perform(get("/api/consultas/carreras/99/plan"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.estado", is(404)));
        }

        @Test
        void listaLosDocentesDeLaMateria() throws Exception {
            when(consulta.listarDocentes(1L, 3L)).thenReturn(List.of());
            mvc.perform(get("/api/consultas/carreras/1/materias/3/docentes"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));
        }

        @Test
        void valoracionConMenosDeTresOpinionesDa422() throws Exception {
            when(consulta.consultarValoracion("20123456", 1L, 3L))
                    .thenThrow(new ReglaNegocioException(TipoError.REGLA, "Opiniones insuficientes"));
            mvc.perform(get("/api/consultas/carreras/1/materias/3/docentes/20123456/valoracion"))
                    .andExpect(status().isUnprocessableEntity());
        }

        @Test
        void valoracionResponde200() throws Exception {
            mvc.perform(get("/api/consultas/carreras/1/materias/3/docentes/20123456/valoracion"))
                    .andExpect(status().isOk());
            verify(consulta).consultarValoracion("20123456", 1L, 3L);
        }

        @Test
        void dniConLetrasEnLaRutaDa400SinLlegarAlGestor() throws Exception {
            mvc.perform(get("/api/consultas/carreras/1/materias/3/docentes/12ab/valoracion"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.dniDocente", is(Mensajes.FORMATO_DNI)));
            verifyNoInteractions(consulta);
        }

        @Test
        void idConLetrasDa400() throws Exception {
            mvc.perform(get("/api/consultas/carreras/uno/plan"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.idCarrera", is(Mensajes.FORMATO_INVALIDO)));
        }
    }

    @Nested
    @DisplayName("CU09 Registrar opinión y CU10 Verificar opinión existente")
    class Carga {

        @Test
        void materiasEnCursoDelAlumnoDeLaSesion() throws Exception {
            when(opinion.listarMateriasEnCurso(24817)).thenReturn(
                    List.of(new MateriaEnCursoDTO(5L, 24817, 1L, "ISI", 3L, "Paradigmas")));
            mvc.perform(get("/api/opiniones/materias-en-curso").requestAttr(FiltroSesion.ATRIBUTO_USUARIO, CAMILA))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].materia", is("Paradigmas")));
        }

        @Test
        void docentesParaOpinar() throws Exception {
            when(opinion.listarDocentesParaOpinar(1L, 3L)).thenReturn(
                    List.of(new DocenteDTO("20123456", "Ana", "Gómez", "ACTIVO")));
            mvc.perform(get("/api/opiniones/docentes").param("idCarrera", "1").param("idMateria", "3"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].apellido", is("Gómez")));
        }

        @Test
        void faltaUnParametroDa400Obligatorio() throws Exception {
            mvc.perform(get("/api/opiniones/docentes").param("idCarrera", "1"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.idMateria", is(Mensajes.OBLIGATORIO)));
        }

        @Test
        void registrarResponde201() throws Exception {
            mvc.perform(post("/api/opiniones").requestAttr(FiltroSesion.ATRIBUTO_USUARIO, CAMILA)
                            .contentType(MediaType.APPLICATION_JSON).content(aJson(OPINION)))
                    .andExpect(status().isCreated());
            verify(opinion).registrarOpinion(24817, OPINION);
        }

        @Test
        void opinionDuplicadaDa409() throws Exception {
            doThrow(new ReglaNegocioException(TipoError.CONFLICTO, "Ya opinaste"))
                    .when(opinion).registrarOpinion(eq(24817), any());
            mvc.perform(post("/api/opiniones").requestAttr(FiltroSesion.ATRIBUTO_USUARIO, CAMILA)
                            .contentType(MediaType.APPLICATION_JSON).content(aJson(OPINION)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.mensaje", is("Ya opinaste")));
        }

        @Test
        void verificarOpinionExistente() throws Exception {
            when(opinion.verificarOpinionExistente(24817, "20123456", 1L, 3L)).thenReturn(true);
            mvc.perform(get("/api/opiniones/existe").requestAttr(FiltroSesion.ATRIBUTO_USUARIO, CAMILA)
                            .param("dniDocente", "20123456").param("idCarrera", "1").param("idMateria", "3"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", is(true)));
        }

        @Test
        void verificarConDniMalEscritoDa400() throws Exception {
            mvc.perform(get("/api/opiniones/existe").requestAttr(FiltroSesion.ATRIBUTO_USUARIO, CAMILA)
                            .param("dniDocente", "x").param("idCarrera", "1").param("idMateria", "3"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.dniDocente", is(Mensajes.FORMATO_DNI)));
        }
    }

    @Nested
    @DisplayName("CU11 Consultar opiniones propias y CU12 Modificar opinión")
    class Propias {

        @Test
        void carrerasConOpiniones() throws Exception {
            when(opinion.listarCarrerasConOpiniones(24817)).thenReturn(List.of(new CarreraDTO(1L, "ISI", "ACTIVO")));
            mvc.perform(get("/api/mis-opiniones/carreras").requestAttr(FiltroSesion.ATRIBUTO_USUARIO, CAMILA))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].id", is(1)));
        }

        @Test
        void opinionesDeLaCarrera() throws Exception {
            when(opinion.consultarOpinionesPropias(24817, 1L)).thenReturn(List.of());
            mvc.perform(get("/api/mis-opiniones").param("idCarrera", "1")
                            .requestAttr(FiltroSesion.ATRIBUTO_USUARIO, CAMILA))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));
        }

        @Test
        void modificarResponde204() throws Exception {
            OpinionDTO cambio = new OpinionDTO(10L, null, null, null, OPINION.respuestas());
            mvc.perform(put("/api/mis-opiniones").requestAttr(FiltroSesion.ATRIBUTO_USUARIO, CAMILA)
                            .contentType(MediaType.APPLICATION_JSON).content(aJson(cambio)))
                    .andExpect(status().isNoContent());
            verify(opinion).modificarOpinion(24817, cambio);
        }

        @Test
        void opinionNoModificableDa422() throws Exception {
            doThrow(new ReglaNegocioException(TipoError.REGLA, "No se puede modificar"))
                    .when(opinion).modificarOpinion(eq(24817), any());
            mvc.perform(put("/api/mis-opiniones").requestAttr(FiltroSesion.ATRIBUTO_USUARIO, CAMILA)
                            .contentType(MediaType.APPLICATION_JSON).content(aJson(OPINION)))
                    .andExpect(status().isUnprocessableEntity());
        }
    }
}
