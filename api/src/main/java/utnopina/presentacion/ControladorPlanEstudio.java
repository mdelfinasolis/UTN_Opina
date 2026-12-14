package utnopina.presentacion;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import utnopina.dto.AsociacionCarreraMateriaDTO;
import utnopina.servicios.IGestorPlanEstudio;

/** Plan de estudios (CU30 y CU31) y materias activas de una carrera (D10). Solo para el administrador. */
@RestController
@RequestMapping("/api/admin/plan-estudio")
@Tag(name = "Administración: plan de estudios", description = "CU30 y CU31")
public class ControladorPlanEstudio {

    private final IGestorPlanEstudio gestorPlanEstudio;

    /**
     * Crea el controlador.
     *
     * @param gestorPlanEstudio gestor del plan de estudios
     */
    public ControladorPlanEstudio(IGestorPlanEstudio gestorPlanEstudio) {
        this.gestorPlanEstudio = gestorPlanEstudio;
    }

    /**
     * CU30.
     *
     * @param a carrera, materia y año del plan
     * @return 201 si quedó registrada
     */
    @PostMapping
    @Operation(summary = "CU30 Asociar materia a carrera")
    public ResponseEntity<Void> asociar(@RequestBody AsociacionCarreraMateriaDTO a) {
        gestorPlanEstudio.asociar(a);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    /**
     * CU31.
     *
     * @param a carrera, materia y año nuevo
     * @return 204 si quedó modificada
     */
    @PutMapping
    @Operation(summary = "CU31 Modificar asociación carrera-materia")
    public ResponseEntity<Void> modificarAnio(@RequestBody AsociacionCarreraMateriaDTO a) {
        gestorPlanEstudio.modificarAnio(a);
        return ResponseEntity.noContent().build();
    }

    /**
     * CU31, paso 4.
     *
     * @param idCarrera carrera activa
     * @return sus asociaciones, por año y materia
     */
    @GetMapping("/carreras/{idCarrera}")
    @Operation(summary = "CU31 Materias asociadas a una carrera")
    public ResponseEntity<List<AsociacionCarreraMateriaDTO>> listarAsociaciones(@PathVariable Long idCarrera) {
        return ResponseEntity.ok(gestorPlanEstudio.listarAsociaciones(idCarrera));
    }

    /**
     * CU32, CU34 y CU35: materias activas de la carrera.
     *
     * @param idCarrera carrera activa
     * @return las asociaciones con materia activa, por nombre
     */
    @GetMapping("/carreras/{idCarrera}/materias-activas")
    @Operation(summary = "Materias activas de una carrera (selects)")
    public ResponseEntity<List<AsociacionCarreraMateriaDTO>> listarMateriasActivas(@PathVariable Long idCarrera) {
        return ResponseEntity.ok(gestorPlanEstudio.listarMateriasActivas(idCarrera));
    }
}
