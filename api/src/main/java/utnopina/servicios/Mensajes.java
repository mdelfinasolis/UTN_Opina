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

    // ---- Mensajes que no figuran en las fichas (decisión 33)
    /** CU09: la materia no está entre las materias en curso del alumno (con carrera y materia activas). */
    public static final String MATERIA_NO_EN_CURSO = "La materia seleccionada no se encuentra en curso.";
    /** CU09: el docente no está activo o no tiene una asignación activa en la combinación. */
    public static final String DOCENTE_SIN_ASIGNACION_ACTIVA = "El docente no tiene una asignación activa en esta materia y carrera.";
    /** CU12: la carrera, la materia o el docente están inactivos, o el docente no tiene una asignación activa. */
    public static final String OPINION_NO_MODIFICABLE = "La opinión no puede modificarse.";
    /** CU12: la opinión no existe o es de otro alumno. */
    public static final String OPINION_NO_ENCONTRADA = "La opinión seleccionada no existe.";
    /** CU09 y CU12: puntuación fuera de rango. */
    public static final String ARANIAS_INVALIDAS = "Elegí de 1 a 5 arañas.";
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
