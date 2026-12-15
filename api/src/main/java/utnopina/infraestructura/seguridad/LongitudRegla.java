package utnopina.infraestructura.seguridad;

/**
 * RF02: la contraseña tiene entre 8 y 64 caracteres. Cuenta caracteres Unicode, no bytes.
 */
public class LongitudRegla implements ReglaContrasena {

    /** Longitud mínima de RF02. */
    public static final int MINIMO = 8;
    /** Longitud máxima de RF02. */
    public static final int MAXIMO = 64;

    private final int minimo;
    private final int maximo;

    /** Crea la regla con los límites de RF02 (8 a 64). */
    public LongitudRegla() {
        this(MINIMO, MAXIMO);
    }

    /**
     * Crea la regla con otros límites.
     *
     * @param minimo cantidad mínima de caracteres
     * @param maximo cantidad máxima de caracteres
     */
    public LongitudRegla(int minimo, int maximo) {
        this.minimo = minimo;
        this.maximo = maximo;
    }

    @Override
    public boolean cumple(String contrasena) {
        int largo = contrasena.codePointCount(0, contrasena.length());
        return largo >= minimo && largo <= maximo;
    }

    @Override
    public String getMensaje() {
        return "Debe tener entre " + minimo + " y " + maximo + " caracteres.";
    }
}
