package utnopina.infraestructura.importacion;

import java.util.List;
import java.util.Locale;

/**
 * Contenido de un archivo CSV o Excel ya leído: encabezados y filas, independiente del formato de origen.
 */
public class ArchivoTabular {

    private final List<String> encabezados;
    private final List<Fila> filas;

    /**
     * @param encabezados nombres de las columnas, ya normalizados con {@link #normalizarEncabezado(String)}
     * @param filas       filas de datos, en el orden del archivo
     */
    public ArchivoTabular(List<String> encabezados, List<Fila> filas) {
        this.encabezados = List.copyOf(encabezados);
        this.filas = List.copyOf(filas);
    }

    /**
     * Normaliza un encabezado: sin BOM, sin espacios en los extremos y en minúsculas (decisión 24).
     *
     * @param encabezado texto de la celda
     * @return el nombre de la columna
     */
    public static String normalizarEncabezado(String encabezado) {
        return encabezado == null ? "" : encabezado.replace("﻿", "").trim().toLowerCase(Locale.ROOT);
    }

    /** @return nombres de las columnas */
    public List<String> getEncabezados() {
        return encabezados;
    }

    /** @return filas de datos */
    public List<Fila> getFilas() {
        return filas;
    }
}
