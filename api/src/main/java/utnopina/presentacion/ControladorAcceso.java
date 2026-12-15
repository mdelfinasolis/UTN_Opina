package utnopina.presentacion;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import utnopina.dto.CambioContrasenaDTO;
import utnopina.dto.CredencialesAlumnoDTO;
import utnopina.dto.Formatos;
import utnopina.dto.RegistroAlumnoDTO;
import utnopina.dto.SesionDTO;
import utnopina.servicios.IGestorAutenticacion;
import utnopina.servicios.IGestorCuenta;

/**
 * Acceso público del alumno: ingreso (CU02), registro (CU01), restablecimiento de contraseña (CU03)
 * y cierre de sesión de cualquier usuario (CU04). Solo valida el formato y delega en los gestores.
 */
@RestController
@RequestMapping("/api/acceso")
@Tag(name = "Acceso", description = "CU01 Registrarse, CU02 Iniciar sesión, CU03 Restablecer contraseña, CU04 Cerrar sesión")
public class ControladorAcceso {

    private final IGestorAutenticacion gestorAutenticacion;
    private final IGestorCuenta gestorCuenta;

    /**
     * Crea el controlador.
     *
     * @param gestorAutenticacion gestor de ingreso y cierre de sesión
     * @param gestorCuenta        gestor de la cuenta del alumno
     */
    public ControladorAcceso(IGestorAutenticacion gestorAutenticacion, IGestorCuenta gestorCuenta) {
        this.gestorAutenticacion = gestorAutenticacion;
        this.gestorCuenta = gestorCuenta;
    }

    /**
     * CU02: inicia la sesión del alumno.
     *
     * @param c legajo y contraseña
     * @return la sesión con el menú principal
     */
    @PostMapping("/ingreso")
    @Operation(summary = "CU02 Iniciar sesión como alumno")
    public ResponseEntity<SesionDTO> ingresar(@Valid @RequestBody CredencialesAlumnoDTO c) {
        return ResponseEntity.ok(gestorAutenticacion.iniciarSesionAlumno(c));
    }

    /**
     * CU01, pasos 3 a 9: verifica los datos y envía el código de verificación.
     *
     * @param r legajo, DNI y correo institucional
     * @return 204 si se envió el código
     */
    @PostMapping("/registro")
    @Operation(summary = "CU01 Registrarse: solicitar el código de verificación")
    public ResponseEntity<Void> solicitarRegistro(@Valid @RequestBody RegistroAlumnoDTO r) {
        gestorCuenta.solicitarRegistro(r);
        return ResponseEntity.noContent().build();
    }

    /**
     * CU01, pasos 10 a 12: verifica el código recibido por correo.
     *
     * @param legajo legajo del alumno
     * @param codigo código de 6 dígitos (parámetro de formulario)
     * @return 204 si el código es correcto
     */
    @PostMapping("/registro/{legajo}/verificacion")
    @Operation(summary = "CU01 Registrarse: verificar el código")
    public ResponseEntity<Void> verificarCodigo(
            @PathVariable @Min(value = 1, message = "Ingresá un número entero de 1 a 99999.")
            @Max(value = 99999, message = "Ingresá un número entero de 1 a 99999.") Integer legajo,
            @RequestParam(required = false) @NotBlank(message = "Este campo es obligatorio.")
            @Pattern(regexp = Formatos.CODIGO_VERIFICACION, message = "Ingresá los 6 dígitos del código.") String codigo) {
        gestorCuenta.verificarCodigo(legajo, codigo);
        return ResponseEntity.noContent().build();
    }

    /**
     * CU01, pasos 13 a 17: define la contraseña y activa la cuenta.
     *
     * @param legajo legajo del alumno
     * @param c      contraseña y confirmación
     * @return 204 si la cuenta quedó activa
     */
    @PostMapping("/registro/{legajo}/contrasena")
    @Operation(summary = "CU01 Registrarse: definir la contraseña y activar la cuenta")
    public ResponseEntity<Void> definirContrasena(
            @PathVariable @Min(value = 1, message = "Ingresá un número entero de 1 a 99999.")
            @Max(value = 99999, message = "Ingresá un número entero de 1 a 99999.") Integer legajo,
            @Valid @RequestBody CambioContrasenaDTO c) {
        gestorCuenta.definirContrasena(legajo, c);
        return ResponseEntity.noContent().build();
    }

    /**
     * CU03, pasos 3 a 7: envía el enlace de recuperación.
     *
     * @param correo correo institucional (parámetro de formulario)
     * @return 204 si se envió el enlace
     */
    @PostMapping("/restablecimiento")
    @Operation(summary = "CU03 Restablecer contraseña: solicitar el enlace")
    public ResponseEntity<Void> solicitarRestablecimiento(
            @RequestParam(required = false) @NotBlank(message = "Este campo es obligatorio.")
            @Size(max = 100, message = "Ingresá un correo del dominio @frsf.utn.edu.ar (máximo 100 caracteres).")
            @Pattern(regexp = Formatos.CORREO_INSTITUCIONAL, flags = Pattern.Flag.CASE_INSENSITIVE,
                    message = "Ingresá un correo del dominio @frsf.utn.edu.ar (máximo 100 caracteres).") String correo) {
        gestorCuenta.solicitarRestablecimiento(correo.trim());
        return ResponseEntity.noContent().build();
    }

    /**
     * CU03, paso 9 (D3): verifica el enlace al abrirlo.
     *
     * @param enlace token del enlace
     * @return 204 si el enlace es válido y está vigente
     */
    @GetMapping("/restablecimiento/{enlace}")
    @Operation(summary = "CU03 Restablecer contraseña: validar el enlace")
    public ResponseEntity<Void> validarEnlace(@PathVariable String enlace) {
        gestorCuenta.validarEnlace(enlace);
        return ResponseEntity.noContent().build();
    }

    /**
     * CU03, pasos 11 a 14: registra la nueva contraseña.
     *
     * @param enlace token del enlace
     * @param c      nueva contraseña y confirmación
     * @return 204 si la contraseña quedó restablecida
     */
    @PostMapping("/restablecimiento/{enlace}")
    @Operation(summary = "CU03 Restablecer contraseña: registrar la nueva contraseña")
    public ResponseEntity<Void> restablecerContrasena(@PathVariable String enlace,
                                                      @Valid @RequestBody CambioContrasenaDTO c) {
        gestorCuenta.restablecerContrasena(enlace, c);
        return ResponseEntity.noContent().build();
    }

    /**
     * CU04: cierra la sesión del token recibido (alumno o administrador).
     *
     * @param token encabezado {@code Authorization: Bearer <token>}
     * @return 204 siempre
     */
    @PostMapping("/cierre")
    @Operation(summary = "CU04 Cerrar sesión (alumno o administrador)")
    public ResponseEntity<Void> cerrarSesion(@RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String token) {
        gestorAutenticacion.cerrarSesion(FiltroSesion.extraerToken(token));
        return ResponseEntity.noContent().build();
    }
}
