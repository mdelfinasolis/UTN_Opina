package utnopina.infraestructura.importacion;

import java.util.Locale;
import org.springframework.stereotype.Component;

/** «Factory Method»: elige el lector según la extensión del archivo (CU36, paso 4). */
@Component
public class LectorArchivoFactory {

    /**
     * @param nombreArchivo nombre del archivo subido
     * @return {@code true} si la extensión es .csv o .xlsx
     */
    public boolean admite(String nombreArchivo) {
        String nombre = nombreArchivo == null ? "" : nombreArchivo.toLowerCase(Locale.ROOT).trim();
        return nombre.endsWith(".csv") || nombre.endsWith(".xlsx");
    }

    /**
     * @param nombreArchivo nombre del archivo, con extensión .csv o .xlsx
     * @return el lector que corresponde
     * @throws IllegalArgumentException si la extensión no está admitida
     */
    public LectorArchivo crear(String nombreArchivo) {
        String nombre = nombreArchivo == null ? "" : nombreArchivo.toLowerCase(Locale.ROOT).trim();
        if (nombre.endsWith(".csv")) {
            return new LectorCSV();
        }
        if (nombre.endsWith(".xlsx")) {
            return new LectorExcel();
        }
        throw new IllegalArgumentException("Extensión no admitida: " + nombreArchivo);
    }
}
