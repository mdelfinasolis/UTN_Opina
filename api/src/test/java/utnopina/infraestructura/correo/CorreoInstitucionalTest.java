package utnopina.infraestructura.correo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.util.Properties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;

/** Adaptador del Servicio de correo institucional (CU01 y CU03) y su cliente SMTP. */
class CorreoInstitucionalTest {

    private JavaMailSender enviador;
    private ClienteCorreoInstitucional cliente;

    @BeforeEach
    void preparar() {
        enviador = mock(JavaMailSender.class);
        when(enviador.createMimeMessage()).thenAnswer(i -> new MimeMessage(Session.getInstance(new Properties())));
        cliente = new ClienteCorreoInstitucional(enviador, "no-responder@frsf.utn.edu.ar");
    }

    @Test
    void elClienteArmaUnCorreoHtmlEnUtf8() throws Exception {
        cliente.send("cherrera@frsf.utn.edu.ar", "Código", "<p>ñandú</p>");
        ArgumentCaptor<MimeMessage> enviado = ArgumentCaptor.forClass(MimeMessage.class);
        verify(enviador).send(enviado.capture());
        MimeMessage m = enviado.getValue();
        assertThat(m.getFrom()[0].toString()).isEqualTo("no-responder@frsf.utn.edu.ar");
        assertThat(m.getRecipients(Message.RecipientType.TO)[0].toString()).isEqualTo("cherrera@frsf.utn.edu.ar");
        assertThat(m.getSubject()).isEqualTo("Código");
        m.saveChanges();
        assertThat(m.getContentType()).contains("text/html").containsIgnoringCase("UTF-8");
        assertThat(m.getContent()).isEqualTo("<p>ñandú</p>");
    }

    @Test
    void siElServidorNoRespondeLanzaCorreoNoDisponible() {
        doThrow(new MailSendException("SMTP caído")).when(enviador).send(any(MimeMessage.class));
        assertThatThrownBy(() -> cliente.send("cherrera@frsf.utn.edu.ar", "Código", "x"))
                .isInstanceOf(CorreoNoDisponibleException.class)
                .hasCauseInstanceOf(MailSendException.class);
    }

    @Test
    void elAdaptadorEnviaElCodigoDeVerificacion() {
        ClienteCorreoInstitucional simulado = mock(ClienteCorreoInstitucional.class);
        new ServicioCorreoInstitucionalAdapter(simulado).enviarCodigoVerificacion("a@frsf.utn.edu.ar", "482913");
        verify(simulado).send(eq("a@frsf.utn.edu.ar"), eq("UTN Opina - Código de verificación"), contains(">482913<"));
    }

    @Test
    void elAdaptadorEscapaElEnlaceEnElHtml() {
        ClienteCorreoInstitucional simulado = mock(ClienteCorreoInstitucional.class);
        new ServicioCorreoInstitucionalAdapter(simulado)
                .enviarEnlaceRecuperacion("a@frsf.utn.edu.ar", "http://localhost:3000/restablecer/x?a=1&b=\"2\"");
        ArgumentCaptor<String> html = ArgumentCaptor.forClass(String.class);
        verify(simulado).send(eq("a@frsf.utn.edu.ar"), eq("UTN Opina - Restablecer contraseña"), html.capture());
        assertThat(html.getValue())
                .contains("href=\"http://localhost:3000/restablecer/x?a=1&amp;b=&quot;2&quot;\"")
                .doesNotContain("{valor}");
    }
}
