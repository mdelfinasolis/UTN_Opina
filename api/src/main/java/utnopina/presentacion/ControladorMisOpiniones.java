package utnopina.presentacion;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import utnopina.dominio.Alumno;
import utnopina.dto.CarreraDTO;
import utnopina.dto.OpinionDTO;
import utnopina.dto.OpinionPropiaDTO;
import utnopina.servicios.IGestorOpinion;

/**
 * Opiniones propias del alumno: consulta (CU11) y modificación (CU12). Solo para alumnos con sesión.
 */
@RestController
@RequestMapping("/api/mis-opiniones")
@Tag(name = "Mis opiniones", description = "CU11 Consultar opiniones propias, CU12 Modificar opinión propia")
public class ControladorMisOpiniones {

    private final IGestorOpinion gestorOpinion;

    /**
     * Crea el controlador.
     *
     * @param gestorOpinion gestor de las opiniones
     */
    public ControladorMisOpiniones(IGestorOpinion gestorOpinion) {
        this.gestorOpinion = gestorOpinion;
    }

    /**
     * CU11, pasos 4 a 8: opiniones del alumno en la carrera.
     *
     * @param idCarrera carrera seleccionada
     * @param alumno    alumno de la sesión
     * @return las opiniones
     */
    @GetMapping
    @Operation(summary = "CU11 Consultar opiniones propias")
    public ResponseEntity<List<OpinionPropiaDTO>> listar(@RequestParam Long idCarrera,
            @Parameter(hidden = true) @RequestAttribute(FiltroSesion.ATRIBUTO_USUARIO) Alumno alumno) {
        return ResponseEntity.ok(gestorOpinion.consultarOpinionesPropias(alumno.getLegajo(), idCarrera));
    }

    /**
     * CU12: reemplaza las respuestas de una opinión propia.
     *
     * @param o      {@code idOpinion} y las respuestas nuevas
     * @param alumno alumno de la sesión
     * @return 204 si quedó modificada
     */
    @PutMapping
    @Operation(summary = "CU12 Modificar opinión propia")
    public ResponseEntity<Void> modificar(@RequestBody OpinionDTO o,
            @Parameter(hidden = true) @RequestAttribute(FiltroSesion.ATRIBUTO_USUARIO) Alumno alumno) {
        gestorOpinion.modificarOpinion(alumno.getLegajo(), o);
        return ResponseEntity.noContent().build();
    }

    /**
     * CU11, paso 2: carreras en las que el alumno tiene opiniones (D7).
     *
     * @param alumno alumno de la sesión
     * @return las carreras
     */
    @GetMapping("/carreras")
    @Operation(summary = "CU11 Consultar opiniones propias: carreras")
    public ResponseEntity<List<CarreraDTO>> listarCarreras(
            @Parameter(hidden = true) @RequestAttribute(FiltroSesion.ATRIBUTO_USUARIO) Alumno alumno) {
        return ResponseEntity.ok(gestorOpinion.listarCarrerasConOpiniones(alumno.getLegajo()));
    }
}
