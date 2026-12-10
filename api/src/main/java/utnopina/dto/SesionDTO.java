package utnopina.dto;

import java.util.List;

/**
 * Sesión abierta al ingresar (CU02 y CU13).
 *
 * @param token         token de sesión; se envía como {@code Authorization: Bearer <token>}
 * @param nombreUsuario nombre para mostrar (alumno: "Nombre Apellido"; administrador: su usuario)
 * @param rol           {@code ALUMNO} o {@code ADMINISTRADOR}
 * @param opcionesMenu  opciones del menú principal (RF03) o del panel de administración (CU13, paso 7)
 * @param primerIngreso {@code true} si el administrador todavía debe cambiar la contraseña inicial (D1)
 */
public record SesionDTO(String token, String nombreUsuario, String rol, List<String> opcionesMenu,
                        boolean primerIngreso) {
}
