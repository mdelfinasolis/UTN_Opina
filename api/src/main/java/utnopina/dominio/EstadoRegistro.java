package utnopina.dominio;

/**
 * Estado de un registro con baja lógica: alumno, docente, carrera, materia o asignación docente.
 */
public enum EstadoRegistro {
    /** El registro está habilitado. */
    ACTIVO,
    /** El registro fue dado de baja lógicamente y se conserva para la consulta histórica. */
    INACTIVO
}
