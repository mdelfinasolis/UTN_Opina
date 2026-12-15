package utnopina.infraestructura.seguridad;

import java.security.SecureRandom;
import java.util.HexFormat;
import org.springframework.stereotype.Component;

/**
 * Genera los valores de los tokens de un solo uso y de sesión con un generador criptográficamente seguro.
 */
@Component
public class GeneradorToken {

    private static final int BYTES_TOKEN = 32;
    private final SecureRandom aleatorio = new SecureRandom();

    /**
     * Genera un código numérico, por ejemplo el código de verificación de 6 dígitos de CU01.
     *
     * @param digitos cantidad de dígitos (se conservan los ceros a la izquierda)
     * @return el código
     */
    public String codigoNumerico(int digitos) {
        StringBuilder codigo = new StringBuilder(digitos);
        for (int i = 0; i < digitos; i++) {
            codigo.append(aleatorio.nextInt(10));
        }
        return codigo.toString();
    }

    /**
     * Genera un token de 256 bits en hexadecimal (64 caracteres, cabe en {@code token_un_solo_uso.valor}).
     *
     * @return el token
     */
    public String tokenSeguro() {
        byte[] bytes = new byte[BYTES_TOKEN];
        aleatorio.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
