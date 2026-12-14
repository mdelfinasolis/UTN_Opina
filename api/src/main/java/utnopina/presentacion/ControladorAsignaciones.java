package utnopina.presentacion;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import utnopina.dto.AsignacionDTO;
import utnopina.servicios.IGestorAsignacion;

/** Asignaciones docentes (CU34 y CU35). Solo para el administrador. */
@RestController
@RequestMapping("/api/admin/asignaciones")
@Tag(name = "Administración: asignaciones docentes", description = "CU34 y CU35")
public class ControladorAsignaciones {

    private final IGestorAsignacion gestorAsignacion;

    /**
     * Crea el controlador.
     *
     * @param gestorAsignacion gestor de las asignaciones
     */
    public ControladorAsignaciones(IGestorAsignacion gestorAsignacion) {
        this.gestorAsignacion = gestorAsignacion;
    }

    /**
     * CU34.
     *
     * @param a DNI del docente, carrera y materia
     * @return 201 si quedó registrada
     */
    @PostMapping
    @Operation(summary = "CU34 Asignar docente a materia")
    public ResponseEntity<Void> asignar(@RequestBody AsignacionDTO a) {
        gestorAsignacion.asignar(a);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    /**
     * CU35.
     *
     * @param id id de la asignación
     * @return 204 si quedó inactiva
     */
    @PostMapping("/{id}/desactivacion")
    @Operation(summary = "CU35 Desactivar asignación docente")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        gestorAsignacion.desactivar(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * CU35, paso 6.
     *
     * @param idCarrera carrera
     * @param idMateria materia
     * @return las asignaciones activas, por apellido y nombre del docente
     */
    @GetMapping
    @Operation(summary = "CU35 Asignaciones activas de una materia")
    public ResponseEntity<List<AsignacionDTO>> listarActivas(@RequestParam Long idCarrera, @RequestParam Long idMateria) {
        return ResponseEntity.ok(gestorAsignacion.listarActivas(idCarrera, idMateria));
    }
}
