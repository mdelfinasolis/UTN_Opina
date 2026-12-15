package utnopina.presentacion;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import utnopina.dto.CarreraDTO;
import utnopina.dto.DocenteMateriaDTO;
import utnopina.dto.Formatos;
import utnopina.dto.PlanCarreraDTO;
import utnopina.dto.ValoracionDTO;
import utnopina.servicios.IGestorConsulta;
import utnopina.servicios.Mensajes;

/**
 * Consulta de materias y valoraciones de docentes (CU07 y CU08). Solo para alumnos con sesión:
 * lo controla {@link FiltroSesion}. Las respuestas no contienen datos de quienes opinaron (RNF01).
 */
@RestController
@RequestMapping("/api/consultas")
@Tag(name = "Consulta de opiniones", description = "CU07 Consultar materias, CU08 Consultar valoración de docente")
public class ControladorOpiniones {

    private final IGestorConsulta gestorConsulta;

    /**
     * Crea el controlador.
     *
     * @param gestorConsulta gestor de la consulta
     */
    public ControladorOpiniones(IGestorConsulta gestorConsulta) {
        this.gestorConsulta = gestorConsulta;
    }

    /**
     * CU07, paso 2: todas las carreras, en orden alfabético.
     *
     * @return las carreras con su estado
     */
    @GetMapping("/carreras")
    @Operation(summary = "CU07 Consultar materias: carreras")
    public ResponseEntity<List<CarreraDTO>> listarCarreras() {
        return ResponseEntity.ok(gestorConsulta.listarCarreras());
    }

    /**
     * CU07, paso 4: materias de la carrera agrupadas por año.
     *
     * @param idCarrera carrera seleccionada
     * @return el plan; 422 si la carrera no posee materias
     */
    @GetMapping("/carreras/{idCarrera}/plan")
    @Operation(summary = "CU07 Consultar materias: plan de estudios de la carrera")
    public ResponseEntity<PlanCarreraDTO> verPlan(@PathVariable Long idCarrera) {
        return ResponseEntity.ok(gestorConsulta.consultarPlan(idCarrera));
    }

    /**
     * CU07, paso 6: docentes de la materia en la carrera, con su scoring general.
     *
     * @param idCarrera carrera seleccionada
     * @param idMateria materia seleccionada
     * @return los docentes (lista vacía: "No hay docentes asociados a esta materia")
     */
    @GetMapping("/carreras/{idCarrera}/materias/{idMateria}/docentes")
    @Operation(summary = "CU07 Consultar materias: docentes de la materia")
    public ResponseEntity<List<DocenteMateriaDTO>> verDocentes(@PathVariable Long idCarrera,
                                                               @PathVariable Long idMateria) {
        return ResponseEntity.ok(gestorConsulta.listarDocentes(idCarrera, idMateria));
    }

    /**
     * CU08: valoración del docente en la materia y carrera.
     *
     * @param dniDocente docente seleccionado
     * @param idCarrera  carrera seleccionada
     * @param idMateria  materia seleccionada
     * @return la valoración; 422 si hay menos de 3 opiniones
     */
    @GetMapping("/carreras/{idCarrera}/materias/{idMateria}/docentes/{dniDocente}/valoracion")
    @Operation(summary = "CU08 Consultar valoración de docente")
    public ResponseEntity<ValoracionDTO> verValoracion(
            @PathVariable @Pattern(regexp = Formatos.DNI, message = Mensajes.FORMATO_DNI) String dniDocente,
            @PathVariable Long idCarrera, @PathVariable Long idMateria) {
        return ResponseEntity.ok(gestorConsulta.consultarValoracion(dniDocente, idCarrera, idMateria));
    }
}
