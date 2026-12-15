package utnopina.infraestructura.seguridad;

/**
 * Regla de formato de contraseña de RF02 (Strategy). Cada regla controla una condición y
 * aporta el texto que se muestra debajo del campo cuando no se cumple.
 */
public interface ReglaContrasena {

    /**
     * Evalúa la regla.
     *
     * @param contrasena contraseña en texto plano (no nula)
     * @return {@code true} si la contraseña cumple la regla
     */
    boolean cumple(String contrasena);

    /**
     * @return mensaje que describe el formato requerido por la regla
     */
    String getMensaje();
}
