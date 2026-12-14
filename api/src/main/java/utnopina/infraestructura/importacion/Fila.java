package utnopina.infraestructura.importacion;

import java.util.Collections;
import java.util.Map;

/**
 * Una fila de datos de un archivo importado.
 *
 * <p>{@code numero} es la fila física del archivo, con el encabezado como fila 1, igual que en Excel
 * (decisión 24), para que el administrador la encuentre con el número del resumen.</p>
 */
public class Fila {

    private final int numero;
    private final Map<String, String> valores;

    /**
     * @param numero  número de fila en el archivo
     * @param valores valor de cada columna, por nombre de columna normalizado
     */
    public Fila(int numero, Map<String, String> valores) {
        this.numero = numero;
        this.valores = Collections.unmodifiableMap(valores);
    }

    /**
     * @param columna nombre de la columna, en minúsculas
     * @return el valor sin espacios en los extremos, o cadena vacía si la columna no existe o la celda está vacía
     */
    public String get(String columna) {
        String valor = valores.get(columna);
        return valor == null ? "" : valor.trim();
    }

    /** @return {@code true} si todas las celdas están vacías (la fila se ignora) */
    public boolean estaVacia() {
        return valores.values().stream().allMatch(v -> v == null || v.isBlank());
    }

    /** @return número de fila en el archivo */
    public int getNumero() {
        return numero;
    }
}
