package utnopina.infraestructura.importacion;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * Lector de archivos Excel (.xlsx) con Apache POI. Lee la hoja {@code hoja} (la primera, por defecto): la fila 1
 * es el encabezado, y cada celda se lee como se ve en Excel ({@link DataFormatter}). Así, un legajo o un DNI
 * numérico llega sin decimales ni notación científica.
 */
public class LectorExcel implements LectorArchivo {

    private final int hoja;

    /** Lector de la primera hoja, como en el diagrama. */
    public LectorExcel() {
        this(0);
    }

    /**
     * @param hoja índice de la hoja, desde 0
     */
    public LectorExcel(int hoja) {
        this.hoja = hoja;
    }

    @Override
    public ArchivoTabular leer(byte[] contenido) {
        try (Workbook libro = new XSSFWorkbook(new ByteArrayInputStream(contenido))) {
            Sheet planilla = libro.getSheetAt(hoja);
            DataFormatter formato = new DataFormatter(Locale.ROOT);
            FormulaEvaluator evaluador = libro.getCreationHelper().createFormulaEvaluator();
            Row primera = planilla.getRow(0);
            if (primera == null) {
                return new ArchivoTabular(List.of(), List.of());
            }
            List<String> encabezados = new ArrayList<>();
            for (int c = 0; c < primera.getLastCellNum(); c++) {
                encabezados.add(ArchivoTabular.normalizarEncabezado(texto(primera.getCell(c), formato, evaluador)));
            }
            List<Fila> filas = new ArrayList<>();
            for (int r = 1; r <= planilla.getLastRowNum(); r++) {
                Row fila = planilla.getRow(r);
                if (fila == null) {
                    continue;
                }
                Map<String, String> valores = new LinkedHashMap<>();
                for (int c = 0; c < encabezados.size(); c++) {
                    valores.putIfAbsent(encabezados.get(c), texto(fila.getCell(c), formato, evaluador));
                }
                Fila leida = new Fila(r + 1, valores);
                if (!leida.estaVacia()) {
                    filas.add(leida);
                }
            }
            return new ArchivoTabular(encabezados, filas);
        } catch (Exception e) {
            throw new ArchivoIlegibleException(e);
        }
    }

    private static String texto(Cell celda, DataFormatter formato, FormulaEvaluator evaluador) {
        return celda == null ? "" : formato.formatCellValue(celda, evaluador).trim();
    }
}
