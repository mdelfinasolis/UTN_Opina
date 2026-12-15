package utnopina.servicios;

import utnopina.dto.CambioContrasenaDTO;
import utnopina.dto.CredencialesAdminDTO;
import utnopina.dto.CredencialesAlumnoDTO;
import utnopina.dto.SesionDTO;

/**
 * Ingreso y cierre de sesión de alumnos (CU02, CU04, RF03) y del administrador (CU13).
 */
public interface IGestorAutenticacion {

    /**
     * CU02: valida legajo y contraseña, verifica que el alumno esté activo y abre la sesión.
     *
     * @param c credenciales
     * @return la sesión con el menú principal (RF03)
     */
    SesionDTO iniciarSesionAlumno(CredencialesAlumnoDTO c);

    /**
     * CU13: valida usuario y contraseña y abre la sesión. En el primer ingreso la sesión queda
     * limitada al cambio de la contraseña inicial ({@link SesionDTO#primerIngreso()}).
     *
     * @param c credenciales
     * @return la sesión con las opciones del panel de administración
     */
    SesionDTO iniciarSesionAdministrador(CredencialesAdminDTO c);

    /**
     * CU13, alt. 6: registra la nueva contraseña del administrador en su primer ingreso.
     *
     * @param token token de la sesión del administrador
     * @param c     contraseña nueva y confirmación
     */
    void cambiarContrasenaInicial(String token, CambioContrasenaDTO c);

    /**
     * CU04: cierra la sesión del token. Si la sesión ya no existe, no hace nada.
     *
     * @param token token de la sesión
     */
    void cerrarSesion(String token);
}
