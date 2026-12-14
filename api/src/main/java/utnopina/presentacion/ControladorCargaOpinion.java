package utnopina.presentacion;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import utnopina.dominio.Alumno;
import utnopina.dto.DocenteDTO;
import utnopina.dto.Formatos;
import utnopina.dto.MateriaEnCursoDTO;
import utnopina.dto.OpinionDTO;
import utnopina.servicios.IGestorOpinion;
import utnopina.servicios.Mensajes;

/**
 * Carga de una opinión (CU09) y verificación de una opinión existente (CU10). Solo para alumnos con sesión;
 * el autor es siempre el alumno de la sesión, nunca un dato del pedido.
 */
@RestController
@RequestMapping("/api/opiniones")
@Tag(name = "Cargar opinión", description = "CU09 Registrar opinión, CU10 Verificar opinión existente")
public class ControladorCargaOpinion {

    private final IGestorOpinion gestorOpinion;

    /**
     * Crea el controlador.
     *
     * @param gestorOpinion gestor de las opiniones
     */
    public ControladorCargaOpinion(IGestorOpinion gestorOpinion) {
        this.gestorOpinion = gestorOpinion;
    }

    /**
     * CU09, paso 2: materias en curso del alumno.
     *
     * @param alumno alumno de la sesión
     * @return las materias en curso
     */
    @GetMapping("/materias-en-curso")
    @Operation(summary = "CU09 Registrar opinión: materias en curso")
    public ResponseEntity<List<MateriaEnCursoDTO>> listarMateriasEnCurso(
            @Parameter(hidden = true) @RequestAttribute(FiltroSesion.ATRIBUTO_USUARIO) Alumno alumno) {
        return ResponseEntity.ok(gestorOpinion.listarMateriasEnCurso(alumno.getLegajo()));
    }

    /**
     * CU09, paso 5: docentes con asignación activa en la materia y carrera.
     *
     * @param idCarrera carrera
     * @param idMateria materia
     * @return los docentes
     */
    @GetMapping("/docentes")
    @Operation(summary = "CU09 Registrar opinión: docentes de la materia")
    public ResponseEntity<List<DocenteDTO>> listarDocentes(@RequestParam Long idCarrera, @RequestParam Long idMateria) {
        return ResponseEntity.ok(gestorOpinion.listarDocentesParaOpinar(idCarrera, idMateria));
    }

    /**
     * CU09, paso 11: registra la opinión.
     *
     * @param o      docente, materia, carrera y respuestas
     * @param alumno alumno de la sesión
     * @return 201 si quedó registrada
     */
    @PostMapping
    @Operation(summary = "CU09 Registrar opinión")
    public ResponseEntity<Void> registrar(@RequestBody OpinionDTO o,
            @Parameter(hidden = true) @RequestAttribute(FiltroSesion.ATRIBUTO_USUARIO) Alumno alumno) {
        gestorOpinion.registrarOpinion(alumno.getLegajo(), o);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    /**
     * CU10 (incluido en CU09, paso 7): se consulta al elegir el docente, antes de mostrar el cuestionario (D5).
     *
     * @param dniDocente docente
     * @param idCarrera  carrera
     * @param idMateria  materia
     * @param alumno     alumno de la sesión
     * @return {@code true} si el alumno ya opinó
     */
    @GetMapping("/existe")
    @Operation(summary = "CU10 Verificar opinión existente")
    public ResponseEntity<Boolean> verificarOpinionExistente(
            @RequestParam @Pattern(regexp = Formatos.DNI, message = Mensajes.FORMATO_DNI) String dniDocente,
            @RequestParam Long idCarrera, @RequestParam Long idMateria,
            @Parameter(hidden = true) @RequestAttribute(FiltroSesion.ATRIBUTO_USUARIO) Alumno alumno) {
        return ResponseEntity.ok(gestorOpinion.verificarOpinionExistente(alumno.getLegajo(), dniDocente, idCarrera, idMateria));
    }
}
