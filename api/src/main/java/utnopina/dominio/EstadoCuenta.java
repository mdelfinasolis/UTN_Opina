package utnopina.dominio;

/**
 * Estado de la cuenta del alumno: indica si ya completó su registro (glosario, "Estado de la cuenta").
 */
public enum EstadoCuenta {
    /** El administrador dio de alta al alumno, pero todavía no se registró. */
    PENDIENTE_ACTIVACION,
    /** El alumno completó el registro y definió su contraseña. */
    ACTIVA
}
