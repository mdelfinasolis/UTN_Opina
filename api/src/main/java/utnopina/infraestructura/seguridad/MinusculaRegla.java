package utnopina.infraestructura.seguridad;

/**
 * RF02: la contraseña contiene al menos una letra minúscula (incluye ñ y vocales con tilde).
 */
public class MinusculaRegla implements ReglaContrasena {

    @Override
    public boolean cumple(String contrasena) {
        return contrasena.codePoints().anyMatch(Character::isLowerCase);
    }

    @Override
    public String getMensaje() {
        return "Debe contener al menos una letra minúscula.";
    }
}
