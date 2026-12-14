package utnopina.infraestructura.importacion;

/** Tipos de datos que se pueden importar desde un archivo (CU36, paso 2). */
public enum TipoImportacion {
    /** Alumnos (con sus carreras). */
    ALUMNOS,
    /** Carreras. */
    CARRERAS,
    /** Materias. */
    MATERIAS,
    /** Docentes. */
    DOCENTES,
    /** Asociaciones carrera-materia con el año del plan. */
    ASOCIACIONES,
    /** Materias en curso de los alumnos. */
    MATERIAS_EN_CURSO,
    /** Asignaciones de docentes. */
    ASIGNACIONES
}
