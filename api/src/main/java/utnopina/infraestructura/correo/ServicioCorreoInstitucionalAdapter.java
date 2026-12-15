package utnopina.infraestructura.correo;

import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

/**
 * Adapta el {@link ClienteCorreoInstitucional} (actor secundario) a la interfaz {@link ServicioCorreo}
 * que usan los gestores (Adapter). Arma asunto y cuerpo a partir de plantillas.
 */
@Component
public class ServicioCorreoInstitucionalAdapter implements ServicioCorreo {

    private static final String CODIGO = "codigo";
    private static final String ENLACE = "enlace";

    private final ClienteCorreoInstitucional cliente;
    private final Map<String, String> plantillas = Map.of(
            CODIGO, """
                    <div style="font-family:Arial,sans-serif;color:#0A1F44">
                      <h2 style="margin:0 0 12px">UTN Opina</h2>
                      <p>Tu código de verificación es:</p>
                      <p style="font-size:28px;font-weight:bold;letter-spacing:6px;color:#1B4F9C">{valor}</p>
                      <p>Vence en 15 minutos y se puede usar una sola vez.</p>
                      <p style="color:#666;font-size:12px">Si no pediste registrarte en UTN Opina, ignorá este correo.</p>
                    </div>""",
            ENLACE, """
                    <div style="font-family:Arial,sans-serif;color:#0A1F44">
                      <h2 style="margin:0 0 12px">UTN Opina</h2>
                      <p>Recibimos un pedido para restablecer tu contraseña.</p>
                      <p><a href="{valor}" style="background:#1B4F9C;color:#fff;padding:10px 18px;border-radius:6px;text-decoration:none">Restablecer contraseña</a></p>
                      <p>O copiá este enlace en el navegador:<br>{valor}</p>
                      <p>El enlace vence en 15 minutos y se puede usar una sola vez.</p>
                      <p style="color:#666;font-size:12px">Si no lo pediste, ignorá este correo: tu contraseña no cambia.</p>
                    </div>""");

    /**
     * Crea el adaptador.
     *
     * @param cliente cliente del servicio de correo institucional
     */
    public ServicioCorreoInstitucionalAdapter(ClienteCorreoInstitucional cliente) {
        this.cliente = cliente;
    }

    @Override
    public void enviarCodigoVerificacion(String destino, String codigo) {
        cliente.send(destino, "UTN Opina - Código de verificación", completar(CODIGO, codigo));
    }

    @Override
    public void enviarEnlaceRecuperacion(String destino, String enlace) {
        cliente.send(destino, "UTN Opina - Restablecer contraseña", completar(ENLACE, enlace));
    }

    private String completar(String plantilla, String valor) {
        return plantillas.get(plantilla).replace("{valor}", HtmlUtils.htmlEscape(valor));
    }
}
