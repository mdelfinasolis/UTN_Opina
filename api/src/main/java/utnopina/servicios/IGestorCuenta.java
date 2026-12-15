package utnopina.servicios;

import utnopina.dto.CambioContrasenaDTO;
import utnopina.dto.PerfilAlumnoDTO;
import utnopina.dto.RegistroAlumnoDTO;

/**
 * Cuenta del alumno: registro (CU01), restablecimiento de contraseña (CU03), perfil (CU05) y
 * modificación de contraseña (CU06).
 */
public interface IGestorCuenta {

    /**
     * CU01, pasos 5 a 8: verifica que el legajo y el DNI correspondan a un alumno activo con cuenta
     * pendiente y que el correo coincida; genera un código de verificación y lo envía por correo.
     *
     * @param r legajo, DNI y correo ingresados
     * @throws ReglaNegocioException si no se cumple alguna condición (mensajes de las alternativas 5, 6 y 7)
     */
    void solicitarRegistro(RegistroAlumnoDTO r);

    /**
     * CU01, pasos 11 y 12: verifica que el código esté vigente y sea correcto, y lo marca como usado.
     * Si el código venció, envía uno nuevo e informa el vencimiento.
     *
     * @param legajo legajo del alumno
     * @param codigo código de 6 dígitos ingresado
     */
    void verificarCodigo(Integer legajo, String codigo);

    /**
     * CU01, pasos 15 y 16: registra la contraseña y activa la cuenta. Exige un código verificado
     * dentro de su vigencia.
     *
     * @param legajo legajo del alumno
     * @param c      contraseña nueva y confirmación
     */
    void definirContrasena(Integer legajo, CambioContrasenaDTO c);

    /**
     * CU03, pasos 5 y 6: genera un enlace de recuperación y lo envía al correo del alumno.
     *
     * @param correo correo institucional ingresado
     */
    void solicitarRestablecimiento(String correo);

    /**
     * CU03, paso 9 (D2): verifica que el enlace sea válido y esté vigente al abrirlo.
     *
     * @param enlace token del enlace
     * @throws ReglaNegocioException con "El enlace de recuperación no es válido o se encuentra vencido"
     */
    void validarEnlace(String enlace);

    /**
     * CU03, pasos 12 y 13: registra la nueva contraseña y deja el enlace usado.
     *
     * @param enlace token del enlace
     * @param c      contraseña nueva y confirmación
     */
    void restablecerContrasena(String enlace, CambioContrasenaDTO c);

    /**
     * CU05: datos personales y académicos del alumno.
     *
     * @param legajo legajo del alumno autenticado
     * @return el perfil
     */
    PerfilAlumnoDTO consultarPerfil(Integer legajo);

    /**
     * CU06: reemplaza la contraseña, previa verificación de la actual.
     *
     * @param legajo legajo del alumno autenticado
     * @param c      contraseña actual, nueva y confirmación
     */
    void modificarContrasena(Integer legajo, CambioContrasenaDTO c);
}
