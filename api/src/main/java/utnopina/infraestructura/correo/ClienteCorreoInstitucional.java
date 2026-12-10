package utnopina.infraestructura.correo;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * Cliente del Servicio de correo institucional (sistema externo). Envía por SMTP con
 * {@link JavaMailSender}; en desarrollo el SMTP es Mailpit.
 */
@Component
public class ClienteCorreoInstitucional {

    private final JavaMailSender enviador;
    private final String remitente;

    /**
     * Crea el cliente.
     *
     * @param enviador  cliente SMTP de Spring
     * @param remitente dirección del remitente ({@code correo.remitente})
     */
    public ClienteCorreoInstitucional(JavaMailSender enviador, @Value("${correo.remitente}") String remitente) {
        this.enviador = enviador;
        this.remitente = remitente;
    }

    /**
     * Envía un correo HTML.
     *
     * @param to      destinatario
     * @param subject asunto
     * @param html    cuerpo en HTML
     * @throws CorreoNoDisponibleException si no se pudo entregar el correo al servidor SMTP
     */
    public void send(String to, String subject, String html) {
        try {
            MimeMessage mensaje = enviador.createMimeMessage();
            MimeMessageHelper ayudante = new MimeMessageHelper(mensaje, false, StandardCharsets.UTF_8.name());
            ayudante.setFrom(remitente);
            ayudante.setTo(to);
            ayudante.setSubject(subject);
            ayudante.setText(html, true);
            enviador.send(mensaje);
        } catch (MailException | MessagingException e) {
            throw new CorreoNoDisponibleException(e);
        }
    }
}
