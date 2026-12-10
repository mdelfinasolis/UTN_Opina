package utnopina.presentacion;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.groups.Default;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import utnopina.dominio.Alumno;
import utnopina.dto.CambioContrasenaDTO;
import utnopina.dto.PerfilAlumnoDTO;
import utnopina.servicios.IGestorCuenta;

/**
 * Perfil del alumno autenticado: consulta (CU05) y modificación de contraseña (CU06).
 */
@RestController
@RequestMapping("/api/perfil")
@Tag(name = "Perfil", description = "CU05 Consultar perfil, CU06 Modificar contraseña")
public class ControladorPerfil {

    private final IGestorCuenta gestorCuenta;

    /**
     * Crea el controlador.
     *
     * @param gestorCuenta gestor de la cuenta del alumno
     */
    public ControladorPerfil(IGestorCuenta gestorCuenta) {
        this.gestorCuenta = gestorCuenta;
    }

    /**
     * CU05: datos del alumno autenticado.
     *
     * @param alumno alumno de la sesión (lo coloca {@link FiltroSesion})
     * @return el perfil
     */
    @GetMapping
    @Operation(summary = "CU05 Consultar perfil")
    public ResponseEntity<PerfilAlumnoDTO> verPerfil(
            @Parameter(hidden = true) @RequestAttribute(FiltroSesion.ATRIBUTO_USUARIO) Alumno alumno) {
        return ResponseEntity.ok(gestorCuenta.consultarPerfil(alumno.getLegajo()));
    }

    /**
     * CU06: reemplaza la contraseña del alumno autenticado.
     *
     * @param c      contraseña actual, nueva y confirmación
     * @param alumno alumno de la sesión
     * @return 204 si la contraseña quedó modificada
     */
    @PutMapping("/contrasena")
    @Operation(summary = "CU06 Modificar contraseña")
    public ResponseEntity<Void> modificarContrasena(
            @Validated({Default.class, CambioContrasenaDTO.ConContrasenaActual.class}) @RequestBody CambioContrasenaDTO c,
            @Parameter(hidden = true) @RequestAttribute(FiltroSesion.ATRIBUTO_USUARIO) Alumno alumno) {
        gestorCuenta.modificarContrasena(alumno.getLegajo(), c);
        return ResponseEntity.noContent().build();
    }
}
