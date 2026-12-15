package utnopina.infraestructura.seguridad;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Hash con salt mediante BCrypt de costo 12 (RNF02, Strategy).
 *
 * <p>BCrypt solo considera los primeros 72 bytes. Una contraseña de 64 caracteres con tildes o ñ
 * puede superar ese límite en UTF-8, así que en ese caso se aplica antes SHA-256 (en Base64),
 * para que todos sus caracteres cuenten. Las contraseñas de hasta 72 bytes usan BCrypt estándar.</p>
 */
@Component
public class BCryptHasher implements HasherContrasena {

    /** Costo de BCrypt indicado en el diagrama de clases. */
    public static final int COSTO = 12;
    private static final int MAXIMO_BYTES_BCRYPT = 72;

    private final BCryptPasswordEncoder codificador;

    /** Crea el hasher con costo 12. */
    public BCryptHasher() {
        this(COSTO);
    }

    /**
     * Crea el hasher con otro costo (los tests usan uno bajo para ser rápidos).
     *
     * @param costo logaritmo en base 2 de las rondas
     */
    public BCryptHasher(int costo) {
        this.codificador = new BCryptPasswordEncoder(costo);
    }

    @Override
    public String hashear(String contrasena) {
        return codificador.encode(normalizar(contrasena));
    }

    @Override
    public boolean verificar(String contrasena, String hash) {
        if (contrasena == null || hash == null || hash.isBlank()) {
            return false;
        }
        return codificador.matches(normalizar(contrasena), hash);
    }

    private static String normalizar(String contrasena) {
        byte[] bytes = contrasena.getBytes(StandardCharsets.UTF_8);
        if (bytes.length <= MAXIMO_BYTES_BCRYPT) {
            return contrasena;
        }
        try {
            byte[] resumen = MessageDigest.getInstance("SHA-256").digest(bytes);
            return Base64.getEncoder().encodeToString(resumen);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
