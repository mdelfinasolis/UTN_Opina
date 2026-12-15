package utnopina.presentacion;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import utnopina.dto.AlumnoDTO;
import utnopina.dto.FiltroAlumnoDTO;
import utnopina.dto.PaginaDTO;
import utnopina.servicios.IGestorAlumno;

/**
 * Administración de alumnos (CU14 a CU17 y CU38). Solo para el administrador ({@link FiltroSesion}).
 * Los formatos se validan en {@link IGestorAlumno}, para que la importación (CU36) use las mismas reglas.
 */
@RestController
@RequestMapping("/api/admin/alumnos")
@Tag(name = "Administración: alumnos", description = "CU14 a CU17 y CU38")
public class ControladorAlumnos {

    private final IGestorAlumno gestorAlumno;

    /**
     * Crea el controlador.
     *
     * @param gestorAlumno gestor de alumnos
     */
    public ControladorAlumnos(IGestorAlumno gestorAlumno) {
        this.gestorAlumno = gestorAlumno;
    }

    /**
     * CU14: búsqueda paginada.
     *
     * @param f legajo, DNI, apellido, carrera, estado (ACTIVO, INACTIVO o TODOS) y página (desde 0)
     * @return la página de alumnos
     */
    @GetMapping
    @Operation(summary = "CU14 Consultar alumnos")
    public ResponseEntity<PaginaDTO<AlumnoDTO>> buscar(@Valid @ParameterObject FiltroAlumnoDTO f) {
        return ResponseEntity.ok(gestorAlumno.buscar(f));
    }

    /**
     * CU15.
     *
     * @param a legajo, DNI, nombre, apellido, correo institucional e ids de carreras activas
     * @return 201 si quedó registrado
     */
    @PostMapping
    @Operation(summary = "CU15 Dar de alta alumno")
    public ResponseEntity<Void> alta(@RequestBody AlumnoDTO a) {
        gestorAlumno.darDeAlta(a);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    /**
     * CU16. El legajo de la ruta identifica al alumno; el legajo y el DNI del cuerpo se ignoran.
     *
     * @param legajo legajo del alumno
     * @param a      nombre, apellido, correo institucional e ids de carreras
     * @return 204 si quedó modificado
     */
    @PutMapping("/{legajo}")
    @Operation(summary = "CU16 Modificar alumno")
    public ResponseEntity<Void> modificar(@PathVariable Integer legajo, @RequestBody AlumnoDTO a) {
        gestorAlumno.modificar(new AlumnoDTO(legajo, null, a.nombre(), a.apellido(), a.correoInstitucional(),
                a.idsCarreras(), null, null));
        return ResponseEntity.noContent().build();
    }

    /**
     * CU17.
     *
     * @param legajo legajo del alumno
     * @return 204 si quedó inactivo
     */
    @PostMapping("/{legajo}/desactivacion")
    @Operation(summary = "CU17 Desactivar alumno")
    public ResponseEntity<Void> desactivar(@PathVariable Integer legajo) {
        gestorAlumno.desactivar(legajo);
        return ResponseEntity.noContent().build();
    }

    /**
     * CU38.
     *
     * @param legajo legajo del alumno
     * @return 204 si quedó activo
     */
    @PostMapping("/{legajo}/reactivacion")
    @Operation(summary = "CU38 Reactivar alumno")
    public ResponseEntity<Void> reactivar(@PathVariable Integer legajo) {
        gestorAlumno.reactivar(legajo);
        return ResponseEntity.noContent().build();
    }
}
