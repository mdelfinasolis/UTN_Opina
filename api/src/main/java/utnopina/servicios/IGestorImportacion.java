package utnopina.servicios;

import utnopina.dto.ImportacionDTO;
import utnopina.dto.ResultadoImportacionDTO;

/** Importación masiva desde archivos CSV o Excel: CU36. */
public interface IGestorImportacion {

    /**
     * Valida el archivo (formato, tamaño y columnas), registra las filas válidas con las mismas reglas que la
     * carga individual e informa las rechazadas. Cada fila se registra en su propia transacción: una fila
     * rechazada no impide registrar las demás.
     *
     * @param i tipo de datos y archivo
     * @return cantidad de filas registradas y detalle de las rechazadas
     * @throws ReglaNegocioException 400 si falta el tipo o el archivo, si el archivo no es .csv o .xlsx, supera
     *                               5 MB o no se puede leer, o si le faltan columnas (alt. 5.1); en esos casos
     *                               no se registra ninguna fila
     */
    ResultadoImportacionDTO importar(ImportacionDTO i);
}
