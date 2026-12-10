package utnopina.infraestructura.seguridad;

/**
 * RF02: la contraseña contiene al menos un número (dígitos 0 a 9).
 */
public class NumeroRegla implements ReglaContrasena {

    @Override
    public boolean cumple(String contrasena) {
        return contrasena.chars().anyMatch(c -> c >= '0' && c <= '9');
    }

    @Override
    public String getMensaje() {
        return "Debe contener al menos un número.";
    }
}
