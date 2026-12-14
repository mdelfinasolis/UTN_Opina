package utnopina.presentacion;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import utnopina.dto.AlumnoDTO;
import utnopina.dto.MateriaEnCursoDTO;
import utnopina.servicios.IGestorCursada;

/** Materias en curso de los alumnos (CU32 y CU33). Solo para el administrador. */
@RestController
@RequestMapping("/api/admin/materias-en-curso")
@Tag(name = "Administración: materias en curso", description = "CU32 y CU33")
public class ControladorCursada {

    private final IGestorCursada gestorCursada;

    /**
     * Crea el controlador.
     *
     * @param gestorCursada gestor de las materias en curso
     */
    public ControladorCursada(IGestorCursada gestorCursada) {
        this.gestorCursada = gestorCursada;
    }

    /**
     * CU32 y CU33, paso 5.
     *
     * @param legajo legajo (los ceros a la izquierda no cuentan)
     * @return el alumno activo, con sus carreras activas
     */
    @GetMapping("/alumnos/{legajo}")
    @Operation(summary = "CU32 y CU33 Buscar alumno activo por legajo")
    public ResponseEntity<AlumnoDTO> buscarAlumno(@PathVariable Integer legajo) {
        return ResponseEntity.ok(gestorCursada.buscarAlumnoActivo(legajo));
    }

    /**
     * CU32.
     *
     * @param m legajo, carrera y materia
     * @return 201 si quedó registrada
     */
    @PostMapping
    @Operation(summary = "CU32 Registrar materia en curso de alumno")
    public ResponseEntity<Void> registrar(@RequestBody MateriaEnCursoDTO m) {
        gestorCursada.registrarMateriaEnCurso(m);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    /**
     * CU33.
     *
     * @param id id de la materia en curso
     * @return 204 si se quitó
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "CU33 Quitar materia en curso de alumno")
    public ResponseEntity<Void> quitar(@PathVariable Long id) {
        gestorCursada.quitarMateriaEnCurso(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * CU33, paso 6.
     *
     * @param legajo legajo del alumno activo
     * @return sus materias en curso
     */
    @GetMapping("/alumnos/{legajo}/materias")
    @Operation(summary = "CU33 Materias en curso de un alumno")
    public ResponseEntity<List<MateriaEnCursoDTO>> listarMateriasEnCurso(@PathVariable Integer legajo) {
        return ResponseEntity.ok(gestorCursada.listarMateriasEnCurso(legajo));
    }
}
