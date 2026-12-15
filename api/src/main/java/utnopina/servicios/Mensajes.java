package utnopina.servicios;

/**
 * Textos que ve el usuario. Los de las fichas de CU se copian textualmente; los de formato siguen
 * la decisión 32 de {@code docs/PLAN.md} y los que no figuran en las fichas, la decisión 33.
 */
public final class Mensajes {

    // ---- Formato de campos (decisión 32)
    /** Mensaje general cuando falla la validación de formato. */
    public static final String DATOS_INVALIDOS = "Revisá los datos ingresados.";
    /** Campo obligatorio vacío. */
    public static final String OBLIGATORIO = "Este campo es obligatorio.";
    /** Formato del legajo. */
    public static final String FORMATO_LEGAJO = "Ingresá un número entero de 1 a 99999.";
    /** Formato del DNI. */
    public static final String FORMATO_DNI = "Ingresá 8 dígitos, sin puntos.";
    /** Formato del correo institucional. */
    public static final String FORMATO_CORREO = "Ingresá un correo del dominio @frsf.utn.edu.ar (máximo 100 caracteres).";
    /** Formato del código de verificación. */
    public static final String FORMATO_CODIGO = "Ingresá los 6 dígitos del código.";
    /** Contraseña de ingreso demasiado larga. */
    public static final String FORMATO_CONTRASENA_INGRESO = "Máximo 64 caracteres.";
    /** Usuario del administrador demasiado largo. */
    public static final String FORMATO_USUARIO = "Máximo 50 caracteres.";
    /** Confirmación distinta de la contraseña. */
    public static final String CONTRASENAS_NO_COINCIDEN = "Las contraseñas no coinciden.";

    // ---- CU01 Registrarse
    /** CU01, alt. 5. */
    public static final String ALUMNO_ACTIVO_NO_ENCONTRADO = "No se encontró un alumno activo con los datos ingresados";
    /** CU01, alt. 6. */
    public static final String CUENTA_YA_ACTIVA = "Ya tenés una cuenta activa. Iniciá sesión con tu legajo y contraseña";
    /** CU01, alt. 7. */
    public static final String CORREO_NO_COINCIDE = "El correo ingresado no coincide con el registrado para el alumno";
    /** CU01, paso 9. */
    public static final String CODIGO_ENVIADO = "Te enviamos un código de verificación a tu correo institucional";
    /** CU01, alt. 11. */
    public static final String CODIGO_VENCIDO = "El código se encuentra vencido. Te enviaremos uno nuevo";
    /** CU01, alt. 12. */
    public static final String CODIGO_INCORRECTO = "El código ingresado es incorrecto";
    /** CU01, paso 17. */
    public static final String CUENTA_ACTIVADA = "Tu cuenta fue activada correctamente";
    /** CU01 y CU03, flujo de excepción. */
    public static final String CORREO_NO_DISPONIBLE = "No fue posible enviar el correo. Intentá nuevamente más tarde";

    // ---- CU02 y CU13 Iniciar sesión
    /** CU02, alt. 5. */
    public static final String CREDENCIALES_ALUMNO_INCORRECTAS = "El legajo o la contraseña son incorrectos";
    /** CU02, alt. 6. */
    public static final String ALUMNO_NO_HABILITADO = "No estás habilitado para ingresar al sistema. Comunicate con la administración";
    /** CU13, alt. 5. */
    public static final String CREDENCIALES_ADMIN_INCORRECTAS = "El usuario o la contraseña son incorrectos";
    /** CU13, alt. 6.1. */
    public static final String CAMBIO_INICIAL_OBLIGATORIO = "Por seguridad, debés cambiar la contraseña inicial";

    // ---- CU03 Restablecer contraseña
    /** CU03, alt. 5. */
    public static final String SIN_CUENTA_ACTIVA_PARA_CORREO = "No existe una cuenta activa asociada al correo ingresado";
    /** CU03, paso 7. */
    public static final String ENLACE_ENVIADO = "Te enviamos un enlace de recuperación a tu correo institucional";
    /** CU03, alt. 9. */
    public static final String ENLACE_INVALIDO = "El enlace de recuperación no es válido o se encuentra vencido";
    /** CU03, paso 14. */
    public static final String CONTRASENA_RESTABLECIDA = "Tu contraseña fue restablecida correctamente";

    // ---- CU05 y CU06 Perfil
    /** CU05, flujo de excepción. */
    public static final String PERFIL_NO_DISPONIBLE = "No fue posible cargar tu perfil. Intentá nuevamente más tarde";
    /** CU06, alt. 5. */
    public static final String CONTRASENA_ACTUAL_INCORRECTA = "La contraseña actual es incorrecta";
    /** CU06, paso 7. */
    public static final String CONTRASENA_MODIFICADA = "Tu contraseña fue modificada correctamente";

    // ---- CU07 y CU08 Consulta de opiniones
    /** CU07, alt. 4.1. */
    public static final String CARRERA_SIN_MATERIAS = "La carrera seleccionada no posee materias registradas";
    /** CU07, paso 6 (lo muestra el frontend cuando la lista de docentes está vacía). */
    public static final String SIN_DOCENTES_ASOCIADOS = "No hay docentes asociados a esta materia";
    /** CU07, paso 6 (scoring con menos de 3 opiniones; lo muestra el frontend). */
    public static final String SIN_OPINIONES_SUFICIENTES = "Sin opiniones suficientes";
    /** CU08, paso 3 (menos de 3 opiniones, RNF15). */
    public static final String VALORACION_INSUFICIENTE = "Aún no hay suficientes opiniones para mostrar una valoración";
    /** CU07, paso 6, y CU08, paso 3 (RNF14; la muestra el frontend). */
    public static final String LEYENDA_VALORACIONES = "Las valoraciones representan opiniones de estudiantes y no "
            + "constituyen una evaluación institucional del desempeño docente";

    // ---- CU09 a CU12 Opiniones del alumno
    /** CU09, alt. 2.1 (lista de materias en curso vacía; lo muestra el frontend). */
    public static final String SIN_MATERIAS_EN_CURSO = "No tenés materias en curso para opinar";
    /** CU09, alt. 5.1 (lista de docentes vacía; lo muestra el frontend). */
    public static final String SIN_DOCENTES_PARA_OPINAR = "No hay docentes disponibles para opinar en esta materia";
    /** CU09, alt. 7.1 (CU10 encontró una opinión previa). */
    public static final String OPINION_EXISTENTE = "Ya registraste una opinión sobre este docente en esta materia. "
            + "Podés modificarla desde Mis opiniones";
    /** CU09, alt. 10.1, y CU12, alt. 4.1. */
    public static final String PREGUNTA_OBLIGATORIA = "Esta pregunta es obligatoria";
    /** CU09, paso 12. */
    public static final String OPINION_REGISTRADA = "Tu opinión fue registrada correctamente";
    /** CU09, flujo de excepción. */
    public static final String CARGA_OPINION_CANCELADA = "La carga de la opinión ha sido cancelada";
    /** CU11, alt. 2.1 (lista de carreras vacía; lo muestra el frontend). */
    public static final String SIN_OPINIONES_PROPIAS = "Todavía no realizaste opiniones";
    /** CU12, paso 6. */
    public static final String OPINION_MODIFICADA = "Tu opinión fue modificada correctamente";
    /** CU12, flujo de excepción. */
    public static final String MODIFICACION_OPINION_CANCELADA = "La modificación de la opinión ha sido cancelada";

    // ---- CU14 a CU17 y CU38: alumnos
    /** CU14, paso 4, sin resultados. */
    public static final String SIN_ALUMNOS = "No se encontraron alumnos con los criterios ingresados";
    /** CU15, alt. 5.1. */
    public static final String ALUMNO_EXISTENTE = "Ya existe un alumno registrado con el mismo legajo, DNI o correo "
            + "institucional. Si se encuentra inactivo, podés reactivarlo desde la consulta de alumnos";
    /** CU15, paso 7. */
    public static final String ALUMNO_DADO_DE_ALTA = "El alumno fue dado de alta correctamente";
    /** CU15, flujo de excepción. */
    public static final String ALTA_ALUMNO_CANCELADA = "La operación de alta de alumno ha sido cancelada";
    /** CU16, alt. 5.1. */
    public static final String CORREO_DE_OTRO_ALUMNO = "Ya existe otro alumno registrado con el mismo correo institucional";
    /** CU16, paso 7. */
    public static final String ALUMNO_MODIFICADO = "El alumno fue modificado correctamente";
    /** CU16, flujo de excepción. */
    public static final String MODIFICACION_ALUMNO_CANCELADA = "La modificación del alumno ha sido cancelada";
    /** CU17, paso 2. */
    public static final String CONFIRMAR_DESACTIVAR_ALUMNO = "¿Confirmás la desactivación del alumno? No podrá acceder "
            + "al sistema y se quitarán sus materias en curso, pero sus opiniones se conservarán.";
    /** CU17, paso 5. */
    public static final String ALUMNO_DESACTIVADO = "El alumno fue desactivado correctamente";
    /** CU38, paso 2. */
    public static final String CONFIRMAR_REACTIVAR_ALUMNO = "¿Confirmás la reactivación del alumno? Sus materias en "
            + "curso anteriores no se recuperan, por lo que deberás registrarlas nuevamente.";
    /** CU38, paso 5. */
    public static final String ALUMNO_REACTIVADO = "El alumno fue reactivado correctamente";

    // ---- CU18 a CU21: carreras
    /** CU18, paso 4, sin resultados. */
    public static final String SIN_CARRERAS = "No se encontraron carreras con los criterios ingresados";
    /** CU19, alt. 5.1. */
    public static final String CARRERA_EXISTENTE = "Ya existe una carrera activa registrada con ese nombre";
    /** CU19, paso 7. */
    public static final String CARRERA_DADA_DE_ALTA = "La carrera fue dada de alta correctamente";
    /** CU19, flujo de excepción. */
    public static final String ALTA_CARRERA_CANCELADA = "La operación de alta de carrera ha sido cancelada";
    /** CU20, alt. 5.1. */
    public static final String CARRERA_DUPLICADA = "Ya existe otra carrera activa registrada con ese nombre";
    /** CU20, paso 7. */
    public static final String CARRERA_MODIFICADA = "La carrera fue modificada correctamente";
    /** CU20, flujo de excepción. */
    public static final String MODIFICACION_CARRERA_CANCELADA = "La modificación de la carrera ha sido cancelada";
    /** CU21, paso 2. */
    public static final String CONFIRMAR_DESACTIVAR_CARRERA = "¿Confirmás la desactivación de la carrera? Sus opiniones "
            + "se conservarán para consulta histórica, pero no podrán registrarse nuevas opiniones ni modificarse las existentes.";
    /** CU21, paso 5. */
    public static final String CARRERA_DESACTIVADA = "La carrera fue desactivada correctamente";

    // ---- CU22 a CU25: materias
    /** CU22, paso 4, sin resultados. */
    public static final String SIN_MATERIAS = "No se encontraron materias con los criterios ingresados";
    /** CU23, alt. 5.1. */
    public static final String MATERIA_EXISTENTE = "Ya existe una materia activa registrada con ese nombre";
    /** CU23, paso 7. */
    public static final String MATERIA_DADA_DE_ALTA = "La materia fue dada de alta correctamente";
    /** CU23, flujo de excepción. */
    public static final String ALTA_MATERIA_CANCELADA = "La operación de alta de materia ha sido cancelada";
    /** CU24, alt. 5.1. */
    public static final String MATERIA_DUPLICADA = "Ya existe otra materia activa registrada con ese nombre";
    /** CU24, paso 7. */
    public static final String MATERIA_MODIFICADA = "La materia fue modificada correctamente";
    /** CU24, flujo de excepción. */
    public static final String MODIFICACION_MATERIA_CANCELADA = "La modificación de la materia ha sido cancelada";
    /** CU25, paso 2. */
    public static final String CONFIRMAR_DESACTIVAR_MATERIA = "¿Confirmás la desactivación de la materia? Sus opiniones "
            + "se conservarán para consulta histórica, pero no podrán registrarse nuevas opiniones ni modificarse las existentes.";
    /** CU25, paso 5. */
    public static final String MATERIA_DESACTIVADA = "La materia fue desactivada correctamente";

    // ---- CU26 a CU29 y CU37: docentes
    /** CU26, paso 4, sin resultados. */
    public static final String SIN_DOCENTES = "No se encontraron docentes con los criterios ingresados";
    /** CU27, alt. 5.1. */
    public static final String DOCENTE_EXISTENTE = "Ya existe un docente registrado con el DNI ingresado. "
            + "Si se encuentra inactivo, podés reactivarlo desde la consulta de docentes";
    /** CU27, paso 7. */
    public static final String DOCENTE_DADO_DE_ALTA = "El docente fue dado de alta correctamente";
    /** CU27, flujo de excepción. */
    public static final String ALTA_DOCENTE_CANCELADA = "La operación de alta de docente ha sido cancelada";
    /** CU28, paso 6. */
    public static final String DOCENTE_MODIFICADO = "El docente fue modificado correctamente";
    /** CU28, flujo de excepción. */
    public static final String MODIFICACION_DOCENTE_CANCELADA = "La modificación del docente ha sido cancelada";
    /** CU29, paso 2. */
    public static final String CONFIRMAR_DESACTIVAR_DOCENTE = "¿Confirmás la desactivación del docente? Sus asignaciones "
            + "activas se desactivarán y sus opiniones se conservarán para consulta histórica, pero no podrán registrarse "
            + "nuevas opiniones ni modificarse las existentes.";
    /** CU29, paso 5. */
    public static final String DOCENTE_DESACTIVADO = "El docente fue desactivado correctamente";
    /** CU37, paso 2. */
    public static final String CONFIRMAR_REACTIVAR_DOCENTE = "¿Confirmás la reactivación del docente? Sus asignaciones "
            + "anteriores seguirán inactivas, por lo que deberás asignarlo nuevamente a las materias que dicte.";
    /** CU37, paso 5. */
    public static final String DOCENTE_REACTIVADO = "El docente fue reactivado correctamente";

    // ---- CU30 y CU31: plan de estudios
    /** CU30, alt. 5.1. */
    public static final String ASOCIACION_EXISTENTE = "La materia ya se encuentra asociada a la carrera seleccionada";
    /** CU30, paso 7. */
    public static final String MATERIA_ASOCIADA = "La materia fue asociada a la carrera correctamente";
    /** CU30, flujo de excepción. */
    public static final String ASOCIACION_CANCELADA = "La operación de asociación ha sido cancelada";
    /** CU31, alt. 4.1. */
    public static final String CARRERA_SIN_ASOCIACIONES = "La carrera seleccionada no posee materias asociadas";
    /** CU31, paso 9. */
    public static final String ASOCIACION_MODIFICADA = "La asociación fue modificada correctamente";
    /** CU31, flujo de excepción. */
    public static final String MODIFICACION_ASOCIACION_CANCELADA = "La modificación de la asociación ha sido cancelada";
    /** CU32 (alt. 8.1), CU34 (alt. 4.1) y CU35 (alt. 4.1). */
    public static final String CARRERA_SIN_MATERIAS_ACTIVAS = "La carrera seleccionada no posee materias activas disponibles";

    // ---- CU32 y CU33: materias en curso
    /** CU32 y CU33, alt. 5.1. */
    public static final String ALUMNO_ACTIVO_NO_ENCONTRADO_LEGAJO = "No se encontró un alumno activo con el legajo ingresado";
    /** CU32, alt. 6.1. */
    public static final String ALUMNO_SIN_CARRERAS_ACTIVAS = "El alumno no posee carreras activas asociadas";
    /** CU32, alt. 10.1. */
    public static final String MATERIA_YA_EN_CURSO = "La materia ya se encuentra registrada como en curso para el alumno";
    /** CU32, paso 12. */
    public static final String MATERIA_EN_CURSO_REGISTRADA = "La materia fue registrada como en curso correctamente";
    /** CU32, flujo de excepción. */
    public static final String REGISTRO_MATERIA_EN_CURSO_CANCELADO = "La operación de registro de materia en curso ha sido cancelada";
    /** CU33, alt. 6.1. */
    public static final String ALUMNO_SIN_MATERIAS_EN_CURSO = "El alumno no posee materias en curso";
    /** CU33, paso 8. */
    public static final String CONFIRMAR_QUITAR_MATERIA_EN_CURSO = "¿Confirmás que el alumno ya no cursa esta materia?";
    /** CU33, paso 11. */
    public static final String MATERIA_EN_CURSO_QUITADA = "La materia fue quitada correctamente";
    /** CU33, flujo de excepción. */
    public static final String QUITAR_MATERIA_EN_CURSO_CANCELADO = "La operación para quitar la materia en curso ha sido cancelada";

    // ---- CU34 y CU35: asignaciones docentes
    /** CU34, alt. 7.1. */
    public static final String ASIGNACION_EXISTENTE = "El docente ya se encuentra asignado a esta materia en la carrera seleccionada";
    /** CU34, paso 9. */
    public static final String DOCENTE_ASIGNADO = "El docente fue asignado a la materia correctamente";
    /** CU34, flujo de excepción. */
    public static final String ASIGNACION_CANCELADA = "La operación de asignación ha sido cancelada";
    /** CU35, alt. 6.1. */
    public static final String SIN_ASIGNACIONES_ACTIVAS = "No hay docentes asignados a esta materia";
    /** CU35, paso 8. */
    public static final String CONFIRMAR_DESACTIVAR_ASIGNACION = "¿Confirmás la desactivación de la asignación? Sus "
            + "opiniones se conservarán para consulta histórica, pero no podrán registrarse nuevas opiniones ni modificarse "
            + "las existentes.";
    /** CU35, paso 11. */
    public static final String ASIGNACION_DESACTIVADA = "La asignación fue desactivada correctamente";

    // ---- CU36: importación
    /** CU36, alt. 5.1. */
    public static final String COLUMNAS_FALTANTES = "El archivo no contiene las columnas requeridas para el tipo de datos seleccionado";
    /** CU36, flujo de excepción. */
    public static final String IMPORTACION_CANCELADA = "La importación de datos ha sido cancelada";

    // ---- Mensajes que no figuran en las fichas (decisión 33)
    /** CU36, alt. 4.1: formato o tamaño del archivo. */
    public static final String FORMATO_ARCHIVO = "Elegí un archivo .csv o .xlsx de hasta 5 MB.";
    /** CU36, alt. 4.1: el archivo no se pudo leer. */
    public static final String ARCHIVO_ILEGIBLE = "No se pudo leer el archivo. Verificá que sea un CSV o un Excel (.xlsx) válido.";
    /** CU36, alt. 5.1: detalle de las columnas faltantes (se completa con la lista). */
    public static final String DETALLE_COLUMNAS_FALTANTES = "Columnas faltantes: %s.";
    /** CU36: una carrera de la fila no existe o está inactiva (se completa con el nombre). */
    public static final String CARRERA_ACTIVA_INEXISTENTE = "No existe una carrera activa llamada «%s».";
    /** CU36: una materia de la fila no existe o está inactiva (se completa con el nombre). */
    public static final String MATERIA_ACTIVA_INEXISTENTE = "No existe una materia activa llamada «%s».";
    /** CU36: error no previsto al registrar una fila. */
    public static final String FILA_NO_REGISTRADA = "No se pudo registrar la fila.";
    /** Valor que no se pudo convertir al tipo del campo (por ejemplo, letras en un campo numérico). */
    public static final String FORMATO_INVALIDO = "El valor ingresado no tiene el formato correcto.";
    /** Nombre o apellido de una persona (decisión 32). */
    public static final String FORMATO_NOMBRE_PERSONA = "Solo letras y espacios, hasta 100 caracteres.";
    /** Nombre de carrera o materia. */
    public static final String MAXIMO_150 = "Máximo 150 caracteres.";
    /** Descripción de materia. */
    public static final String MAXIMO_500 = "Máximo 500 caracteres.";
    /** Año del plan fuera de rango. */
    public static final String FORMATO_ANIO_PLAN = "Elegí un año del 1 al 5.";
    /** Carreras del alumno que no están activas o no existen. */
    public static final String CARRERAS_NO_DISPONIBLES = "Elegí carreras activas.";
    /** Alumno inexistente (CU16, CU17, CU38). */
    public static final String ALUMNO_NO_ENCONTRADO = "El alumno seleccionado no existe.";
    /** CU16 y CU17: precondición, alumno activo. */
    public static final String ALUMNO_INACTIVO = "El alumno se encuentra inactivo.";
    /** CU38: precondición, alumno inactivo. */
    public static final String ALUMNO_YA_ACTIVO = "El alumno ya se encuentra activo.";
    /** CU20, CU21: precondición, carrera activa (también CU30, CU31, CU32, CU34 y CU35). */
    public static final String CARRERA_INACTIVA = "La carrera seleccionada se encuentra inactiva.";
    /** Materia inexistente (CU24, CU25, CU30). */
    public static final String MATERIA_NO_ENCONTRADA = "La materia seleccionada no existe.";
    /** CU24, CU25: precondición, materia activa (también CU30). */
    public static final String MATERIA_INACTIVA = "La materia seleccionada se encuentra inactiva.";
    /** Docente inexistente (CU28, CU29, CU34, CU37). */
    public static final String DOCENTE_NO_ENCONTRADO = "El docente seleccionado no existe.";
    /** CU28, CU29 y CU34: precondición, docente activo. */
    public static final String DOCENTE_INACTIVO = "El docente se encuentra inactivo.";
    /** CU37: precondición, docente inactivo. */
    public static final String DOCENTE_YA_ACTIVO = "El docente ya se encuentra activo.";
    /** CU31: la asociación pedida no existe. */
    public static final String ASOCIACION_NO_ENCONTRADA = "La materia seleccionada no está asociada a la carrera.";
    /** CU32: la carrera no es una carrera activa del alumno. */
    public static final String CARRERA_NO_DEL_ALUMNO = "La carrera seleccionada no es una carrera activa del alumno.";
    /** CU32 y CU34: la materia no está activa o la asociación no existe. */
    public static final String MATERIA_NO_DISPONIBLE = "La materia seleccionada no es una materia activa de la carrera.";
    /** CU33: la materia en curso no existe. */
    public static final String MATERIA_EN_CURSO_NO_ENCONTRADA = "La materia en curso seleccionada no existe.";
    /** CU35: la asignación no existe. */
    public static final String ASIGNACION_NO_ENCONTRADA = "La asignación seleccionada no existe.";
    /** CU35: precondición, asignación activa. */
    public static final String ASIGNACION_INACTIVA = "La asignación ya se encuentra inactiva.";
    /** CU09: la materia no está entre las materias en curso del alumno (con carrera y materia activas). */
    public static final String MATERIA_NO_EN_CURSO = "La materia seleccionada no se encuentra en curso.";
    /** CU09: el docente no está activo o no tiene una asignación activa en la combinación. */
    public static final String DOCENTE_SIN_ASIGNACION_ACTIVA = "El docente no tiene una asignación activa en esta materia y carrera.";
    /** CU12: la carrera, la materia o el docente están inactivos, o el docente no tiene una asignación activa. */
    public static final String OPINION_NO_MODIFICABLE = "La opinión no puede modificarse.";
    /** CU12: la opinión no existe o es de otro alumno. */
    public static final String OPINION_NO_ENCONTRADA = "La opinión seleccionada no existe.";
    /** CU09 y CU12: puntuación fuera de rango. */
    public static final String ARANIAS_INVALIDAS = "Elegí un puntaje de 1 a 5.";
    /** CU07 y CU08: la carrera pedida no existe. */
    public static final String CARRERA_NO_ENCONTRADA = "La carrera seleccionada no existe.";
    /** CU07 y CU08: la materia no está asociada a la carrera. */
    public static final String MATERIA_NO_ASOCIADA = "La materia seleccionada no pertenece a la carrera.";
    /** CU08, precondición: el docente no tiene ninguna asignación en esa materia y carrera. */
    public static final String DOCENTE_NO_ASOCIADO = "El docente no está asociado a la materia y carrera seleccionadas.";
    /** Sesión vencida o inexistente (RNF05). */
    public static final String SESION_EXPIRADA = "Tu sesión expiró por inactividad. Iniciá sesión nuevamente.";
    /** Pedido sin token a una ruta protegida. */
    public static final String SESION_REQUERIDA = "Iniciá sesión para continuar.";
    /** Sesión de un rol que no corresponde a la ruta. */
    public static final String ACCESO_DENEGADO = "No tenés permiso para acceder a esta sección.";
    /** El cambio de contraseña inicial ya se hizo. */
    public static final String CAMBIO_INICIAL_YA_REALIZADO = "La contraseña inicial ya fue cambiada.";
    /** Error no previsto. */
    public static final String ERROR_INESPERADO = "Ocurrió un error inesperado. Intentá nuevamente más tarde.";

    private Mensajes() {
    }
}
