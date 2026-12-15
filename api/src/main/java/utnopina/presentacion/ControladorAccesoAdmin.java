package utnopina.presentacion;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import utnopina.dto.CambioContrasenaDTO;
import utnopina.dto.CredencialesAdminDTO;
import utnopina.dto.SesionDTO;
import utnopina.servicios.IGestorAutenticacion;

/**
 * Acceso del administrador (CU13): ingreso y cambio obligatorio de la contraseña inicial.
 */
@RestController
@RequestMapping("/api/admin/acceso")
@Tag(name = "Acceso administrador", description = "CU13 Iniciar sesión como administrador")
public class ControladorAccesoAdmin {

    private final IGestorAutenticacion gestorAutenticacion;

    /**
     * Crea el controlador.
     *
     * @param gestorAutenticacion gestor de ingreso y cierre de sesión
     */
    public ControladorAccesoAdmin(IGestorAutenticacion gestorAutenticacion) {
        this.gestorAutenticacion = gestorAutenticacion;
    }

    /**
     * CU13, pasos 3 a 7: inicia la sesión del administrador.
     *
     * @param c usuario y contraseña
     * @return la sesión; {@code primerIngreso = true} si debe cambiar la contraseña inicial
     */
    @PostMapping("/ingreso")
    @Operation(summary = "CU13 Iniciar sesión como administrador")
    public ResponseEntity<SesionDTO> ingresar(@Valid @RequestBody CredencialesAdminDTO c) {
        return ResponseEntity.ok(gestorAutenticacion.iniciarSesionAdministrador(c));
    }

    /**
     * CU13, alt. 6: registra la nueva contraseña en el primer ingreso.
     *
     * @param c     nueva contraseña y confirmación
     * @param token token de la sesión (lo coloca {@link FiltroSesion})
     * @return 204 si la contraseña quedó registrada
     */
    @PutMapping("/contrasena-inicial")
    @Operation(summary = "CU13 Cambiar la contraseña inicial (primer ingreso)")
    public ResponseEntity<Void> cambiarContrasenaInicial(@Valid @RequestBody CambioContrasenaDTO c,
            @Parameter(hidden = true) @RequestAttribute(FiltroSesion.ATRIBUTO_TOKEN) String token) {
        gestorAutenticacion.cambiarContrasenaInicial(token, c);
        return ResponseEntity.noContent().build();
    }
}
