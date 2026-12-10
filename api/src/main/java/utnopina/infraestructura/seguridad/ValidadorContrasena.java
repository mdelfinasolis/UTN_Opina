package utnopina.infraestructura.seguridad;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Component;

/**
 * Valida el formato de contraseña de RF02 aplicando una lista de {@link ReglaContrasena} (Strategy).
 * Se usa en CU01, CU03, CU06 y CU13, cada vez que se define una contraseña nueva.
 */
@Component
public class ValidadorContrasena {

    private final List<ReglaContrasena> reglas = new ArrayList<>();

    /** Crea el validador con las cinco reglas de RF02. */
    public ValidadorContrasena() {
        agregarRegla(new LongitudRegla());
        agregarRegla(new MayusculaRegla());
        agregarRegla(new MinusculaRegla());
        agregarRegla(new NumeroRegla());
        agregarRegla(new SinEspaciosRegla());
    }

    /**
     * Evalúa todas las reglas.
     *
     * @param contrasena contraseña en texto plano ({@code null} se trata como vacía)
     * @return mensajes de las reglas que no se cumplen, en orden; vacía si la contraseña es válida
     */
    public List<String> validar(String contrasena) {
        String valor = contrasena == null ? "" : contrasena;
        return reglas.stream()
                .filter(r -> !r.cumple(valor))
                .map(ReglaContrasena::getMensaje)
                .toList();
    }

    /**
     * Verifica que la confirmación coincida exactamente con la contraseña.
     *
     * @param c            contraseña
     * @param confirmacion confirmación ingresada
     * @return {@code true} si coinciden
     */
    public boolean validarConfirmacion(String c, String confirmacion) {
        return c != null && Objects.equals(c, confirmacion);
    }

    /**
     * Agrega una regla al final de la lista.
     *
     * @param r regla a agregar
     */
    public void agregarRegla(ReglaContrasena r) {
        reglas.add(Objects.requireNonNull(r));
    }
}
