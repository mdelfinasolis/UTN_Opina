package utnopina.servicios.impl;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import utnopina.dto.CambioContrasenaDTO;
import utnopina.infraestructura.seguridad.ValidadorContrasena;
import utnopina.servicios.Mensajes;
import utnopina.servicios.ReglaNegocioException;

/**
 * Control común del formato de una contraseña nueva (RF02) y de su confirmación, usado por los
 * gestores de cuenta y de autenticación.
 */
final class ControlContrasena {

    /** Campo de la contraseña nueva en {@link CambioContrasenaDTO}. */
    static final String CAMPO_NUEVA = "nuevaContrasena";
    /** Campo de la confirmación en {@link CambioContrasenaDTO}. */
    static final String CAMPO_CONFIRMACION = "confirmacion";
    /** Campo de la contraseña actual en {@link CambioContrasenaDTO}. */
    static final String CAMPO_ACTUAL = "contrasenaActual";

    private ControlContrasena() {
    }

    /**
     * Calcula los errores de formato de la contraseña nueva y de la confirmación.
     *
     * @param validador validador con las reglas de RF02
     * @param c         datos ingresados
     * @return mensaje por campo; vacío si todo es válido
     */
    static Map<String, String> errores(ValidadorContrasena validador, CambioContrasenaDTO c) {
        Map<String, String> errores = new LinkedHashMap<>();
        List<String> fallas = validador.validar(c.nuevaContrasena());
        if (!fallas.isEmpty()) {
            errores.put(CAMPO_NUEVA, String.join(" ", fallas));
        }
        if (!validador.validarConfirmacion(c.nuevaContrasena(), c.confirmacion())) {
            errores.put(CAMPO_CONFIRMACION, Mensajes.CONTRASENAS_NO_COINCIDEN);
        }
        return errores;
    }

    /**
     * Exige que la contraseña nueva cumpla RF02 y coincida con la confirmación.
     *
     * @param validador validador con las reglas de RF02
     * @param c         datos ingresados
     * @throws ReglaNegocioException de validación, con el formato requerido debajo de cada campo
     */
    static void exigirFormato(ValidadorContrasena validador, CambioContrasenaDTO c) {
        Map<String, String> errores = errores(validador, c);
        if (!errores.isEmpty()) {
            throw ReglaNegocioException.validacion(errores);
        }
    }
}
