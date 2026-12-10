package utnopina.servicios;

/**
 * Clase de rechazo de una {@link ReglaNegocioException}. La presentación la traduce a un código HTTP
 * (decisión 41 de {@code docs/PLAN.md}).
 */
public enum TipoError {
    /** Datos con formato inválido (400). */
    VALIDACION,
    /** Credenciales incorrectas o sesión vencida (401). */
    CREDENCIALES,
    /** El usuario no está habilitado para la operación (403). */
    NO_HABILITADO,
    /** El estado actual impide la operación, por ejemplo un duplicado (409). */
    CONFLICTO,
    /** Otra regla de negocio no se cumple (422). */
    REGLA
}
