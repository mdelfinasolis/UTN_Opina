package utnopina.infraestructura.seguridad;

/**
 * RF02: la contraseña no contiene espacios (ni otros caracteres en blanco, como tabulaciones).
 */
public class SinEspaciosRegla implements ReglaContrasena {

    @Override
    public boolean cumple(String contrasena) {
        return contrasena.codePoints().noneMatch(c -> Character.isWhitespace(c) || Character.isSpaceChar(c));
    }

    @Override
    public String getMensaje() {
        return "No debe contener espacios.";
    }
}
