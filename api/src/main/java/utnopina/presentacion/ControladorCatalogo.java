package utnopina.presentacion;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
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
import utnopina.dto.CarreraDTO;
import utnopina.dto.DocenteDTO;
import utnopina.dto.FiltroCatalogoDTO;
import utnopina.dto.MateriaDTO;
import utnopina.dto.PaginaDTO;
import utnopina.servicios.IGestorCarrera;
import utnopina.servicios.IGestorDocente;
import utnopina.servicios.IGestorMateria;

/**
 * Catálogo del administrador: carreras (CU18 a CU21), materias (CU22 a CU25) y docentes (CU26 a CU29 y CU37),
 * más las listas completas de los selects (D17). Solo los docentes se reactivan.
 */
@RestController
@RequestMapping("/api/admin")
@Tag(name = "Administración: catálogo", description = "Carreras, materias y docentes (CU18 a CU29 y CU37)")
public class ControladorCatalogo {

    private final IGestorCarrera gestorCarrera;
    private final IGestorMateria gestorMateria;
    private final IGestorDocente gestorDocente;

    /**
     * Crea el controlador.
     *
     * @param gestorCarrera gestor de carreras
     * @param gestorMateria gestor de materias
     * @param gestorDocente gestor de docentes
     */
    public ControladorCatalogo(IGestorCarrera gestorCarrera, IGestorMateria gestorMateria, IGestorDocente gestorDocente) {
        this.gestorCarrera = gestorCarrera;
        this.gestorMateria = gestorMateria;
        this.gestorDocente = gestorDocente;
    }

    // ------------------------------------------------------------------ carreras

    /**
     * CU18.
     *
     * @param f nombre parcial ({@code texto}), estado y página
     * @return la página de carreras
     */
    @GetMapping("/carreras")
    @Operation(summary = "CU18 Consultar carreras")
    public ResponseEntity<PaginaDTO<CarreraDTO>> buscarCarreras(@Valid @ParameterObject FiltroCatalogoDTO f) {
        return ResponseEntity.ok(gestorCarrera.buscar(f));
    }

    /**
     * CU19.
     *
     * @param c nombre
     * @return 201 si quedó registrada
     */
    @PostMapping("/carreras")
    @Operation(summary = "CU19 Dar de alta carrera")
    public ResponseEntity<Void> altaCarrera(@RequestBody CarreraDTO c) {
        gestorCarrera.darDeAlta(c);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    /**
     * CU20.
     *
     * @param id id de la carrera
     * @param c  nombre nuevo
     * @return 204 si quedó modificada
     */
    @PutMapping("/carreras/{id}")
    @Operation(summary = "CU20 Modificar carrera")
    public ResponseEntity<Void> modificarCarrera(@PathVariable Long id, @RequestBody CarreraDTO c) {
        gestorCarrera.modificar(new CarreraDTO(id, c.nombre(), null));
        return ResponseEntity.noContent().build();
    }

    /**
     * CU21.
     *
     * @param id id de la carrera
     * @return 204 si quedó inactiva
     */
    @PostMapping("/carreras/{id}/desactivacion")
    @Operation(summary = "CU21 Desactivar carrera")
    public ResponseEntity<Void> desactivarCarrera(@PathVariable Long id) {
        gestorCarrera.desactivar(id);
        return ResponseEntity.noContent().build();
    }

    /** @return carreras activas, por nombre (CU15, CU16, CU30, CU31, CU34 y CU35) */
    @GetMapping("/carreras/activas")
    @Operation(summary = "Carreras activas (selects)")
    public ResponseEntity<List<CarreraDTO>> listarCarrerasActivas() {
        return ResponseEntity.ok(gestorCarrera.listarActivas());
    }

    /** @return todas las carreras, por nombre (filtros de CU14 y CU22) */
    @GetMapping("/carreras/todas")
    @Operation(summary = "Todas las carreras (filtros)")
    public ResponseEntity<List<CarreraDTO>> listarCarrerasTodas() {
        return ResponseEntity.ok(gestorCarrera.listarTodas());
    }

    // ------------------------------------------------------------------ materias

    /**
     * CU22.
     *
     * @param f nombre parcial ({@code texto}), carrera, estado y página
     * @return la página de materias, con sus carreras
     */
    @GetMapping("/materias")
    @Operation(summary = "CU22 Consultar materias registradas")
    public ResponseEntity<PaginaDTO<MateriaDTO>> buscarMaterias(@Valid @ParameterObject FiltroCatalogoDTO f) {
        return ResponseEntity.ok(gestorMateria.buscar(f));
    }

    /**
     * CU23.
     *
     * @param m nombre y descripción opcional
     * @return 201 si quedó registrada
     */
    @PostMapping("/materias")
    @Operation(summary = "CU23 Dar de alta materia")
    public ResponseEntity<Void> altaMateria(@RequestBody MateriaDTO m) {
        gestorMateria.darDeAlta(m);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    /**
     * CU24.
     *
     * @param id id de la materia
     * @param m  nombre y descripción nuevos
     * @return 204 si quedó modificada
     */
    @PutMapping("/materias/{id}")
    @Operation(summary = "CU24 Modificar materia")
    public ResponseEntity<Void> modificarMateria(@PathVariable Long id, @RequestBody MateriaDTO m) {
        gestorMateria.modificar(new MateriaDTO(id, m.nombre(), m.descripcion(), List.of(), null));
        return ResponseEntity.noContent().build();
    }

    /**
     * CU25.
     *
     * @param id id de la materia
     * @return 204 si quedó inactiva
     */
    @PostMapping("/materias/{id}/desactivacion")
    @Operation(summary = "CU25 Desactivar materia")
    public ResponseEntity<Void> desactivarMateria(@PathVariable Long id) {
        gestorMateria.desactivar(id);
        return ResponseEntity.noContent().build();
    }

    /** @return materias activas, por nombre (CU30) */
    @GetMapping("/materias/activas")
    @Operation(summary = "Materias activas (selects)")
    public ResponseEntity<List<MateriaDTO>> listarMateriasActivas() {
        return ResponseEntity.ok(gestorMateria.listarActivas());
    }

    // ------------------------------------------------------------------ docentes

    /**
     * CU26.
     *
     * @param f DNI, apellido parcial ({@code texto}), estado y página
     * @return la página de docentes
     */
    @GetMapping("/docentes")
    @Operation(summary = "CU26 Consultar docentes")
    public ResponseEntity<PaginaDTO<DocenteDTO>> buscarDocentes(@Valid @ParameterObject FiltroCatalogoDTO f) {
        return ResponseEntity.ok(gestorDocente.buscar(f));
    }

    /**
     * CU27.
     *
     * @param d DNI, nombre y apellido
     * @return 201 si quedó registrado
     */
    @PostMapping("/docentes")
    @Operation(summary = "CU27 Dar de alta docente")
    public ResponseEntity<Void> altaDocente(@RequestBody DocenteDTO d) {
        gestorDocente.darDeAlta(d);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    /**
     * CU28. El DNI de la ruta identifica al docente; el del cuerpo se ignora.
     *
     * @param dni DNI del docente
     * @param d   nombre y apellido nuevos
     * @return 204 si quedó modificado
     */
    @PutMapping("/docentes/{dni}")
    @Operation(summary = "CU28 Modificar docente")
    public ResponseEntity<Void> modificarDocente(@PathVariable String dni, @RequestBody DocenteDTO d) {
        gestorDocente.modificar(new DocenteDTO(dni, d.nombre(), d.apellido(), null));
        return ResponseEntity.noContent().build();
    }

    /**
     * CU29: desactiva al docente y sus asignaciones activas.
     *
     * @param dni DNI del docente
     * @return 204 si quedó inactivo
     */
    @PostMapping("/docentes/{dni}/desactivacion")
    @Operation(summary = "CU29 Desactivar docente")
    public ResponseEntity<Void> desactivarDocente(@PathVariable String dni) {
        gestorDocente.desactivar(dni);
        return ResponseEntity.noContent().build();
    }

    /**
     * CU37.
     *
     * @param dni DNI del docente
     * @return 204 si quedó activo
     */
    @PostMapping("/docentes/{dni}/reactivacion")
    @Operation(summary = "CU37 Reactivar docente")
    public ResponseEntity<Void> reactivarDocente(@PathVariable String dni) {
        gestorDocente.reactivar(dni);
        return ResponseEntity.noContent().build();
    }

    /** @return docentes activos, por apellido y nombre (CU34) */
    @GetMapping("/docentes/activos")
    @Operation(summary = "Docentes activos (selects)")
    public ResponseEntity<List<DocenteDTO>> listarDocentesActivos() {
        return ResponseEntity.ok(gestorDocente.listarActivos());
    }
}
