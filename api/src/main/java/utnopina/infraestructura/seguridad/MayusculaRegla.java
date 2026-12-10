package utnopina.infraestructura.seguridad;

/**
 * RF02: la contraseña contiene al menos una letra mayúscula (incluye Ñ y vocales con tilde).
 */
public class MayusculaRegla implements ReglaContrasena {

    @Override
    public boolean cumple(String contrasena) {
        return contrasena.codePoints().anyMatch(Character::isUpperCase);
    }

    @Override
    public String getMensaje() {
        return "Debe contener al menos una letra mayúscula.";
    }
}
