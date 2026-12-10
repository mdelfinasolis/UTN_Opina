package utnopina.infraestructura.correo;

/**
 * Envío de los correos del sistema. Es la interfaz que conocen los gestores; la implementa
 * {@link ServicioCorreoInstitucionalAdapter} sobre el Servicio de correo institucional.
 */
public interface ServicioCorreo {

    /**
     * Envía el código de verificación de 6 dígitos (CU01).
     *
     * @param destino correo institucional del alumno
     * @param codigo  código de verificación
     * @throws CorreoNoDisponibleException si el servicio de correo no está disponible
     */
    void enviarCodigoVerificacion(String destino, String codigo);

    /**
     * Envía el enlace de recuperación de contraseña (CU03).
     *
     * @param destino correo institucional del alumno
     * @param enlace  URL completa del enlace
     * @throws CorreoNoDisponibleException si el servicio de correo no está disponible
     */
    void enviarEnlaceRecuperacion(String destino, String enlace);
}
