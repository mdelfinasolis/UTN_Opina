package utnopina.dto;

/**
 * Expresiones regulares compartidas por las validaciones de los DTO.
 */
public final class Formatos {

    /** Correo del dominio institucional: una parte local sin espacios ni arroba, seguida de @frsf.utn.edu.ar. */
    public static final String CORREO_INSTITUCIONAL = "^[^@\\s]+@frsf\\.utn\\.edu\\.ar$";
    /** DNI de 8 dígitos. */
    public static final String DNI = "^[0-9]{8}$";
    /** Código de verificación de 6 dígitos. */
    public static final String CODIGO_VERIFICACION = "^[0-9]{6}$";

    private Formatos() {
    }
}
