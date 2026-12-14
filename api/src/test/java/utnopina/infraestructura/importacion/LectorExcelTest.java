package utnopina.infraestructura.importacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

/** Pruebas de {@link LectorExcel} con libros armados en memoria (CU36). */
class LectorExcelTest {

    private final LectorExcel lector = new LectorExcel();

    private interface Armado {
        void armar(Sheet hoja);
    }

    private static byte[] libro(Armado armado) throws IOException {
        try (XSSFWorkbook libro = new XSSFWorkbook(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            armado.armar(libro.createSheet("Datos"));
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    @Test
    void leeNumerosSinDecimalesFormulasYSaltaFilasVacias() throws IOException {
        byte[] contenido = libro(hoja -> {
            Row encabezado = hoja.createRow(0);
            encabezado.createCell(0).setCellValue(" DNI ");
            encabezado.createCell(1).setCellValue("Nombre");
            encabezado.createCell(2).setCellValue("Apellido");
            Row primera = hoja.createRow(1);
            primera.createCell(0).setCellValue(30222333d);
            primera.createCell(1).setCellValue("Rocío");
            primera.createCell(2).setCellFormula("\"Fern\"&\"ández\"");
            hoja.createRow(2).createCell(1).setCellValue("   ");
            Row cuarta = hoja.createRow(4);
            cuarta.createCell(0).setCellValue("31444555");
            cuarta.createCell(1).setCellValue("Tomás");
        });

        ArchivoTabular a = lector.leer(contenido);

        assertThat(a.getEncabezados()).containsExactly("dni", "nombre", "apellido");
        assertThat(a.getFilas()).extracting(Fila::getNumero).containsExactly(2, 5);
        Fila rocio = a.getFilas().get(0);
        assertThat(rocio.get("dni")).isEqualTo("30222333");
        assertThat(rocio.get("apellido")).isEqualTo("Fernández");
        assertThat(a.getFilas().get(1).get("apellido")).isEmpty();
    }

    @Test
    void unaHojaVaciaNoTieneEncabezadosNiFilas() throws IOException {
        ArchivoTabular a = lector.leer(libro(hoja -> { }));

        assertThat(a.getEncabezados()).isEmpty();
        assertThat(a.getFilas()).isEmpty();
    }

    @Test
    void unArchivoQueNoEsExcelEsIlegible() {
        byte[] texto = "nombre\nIngeniería Química\n".getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> lector.leer(texto)).isInstanceOf(ArchivoIlegibleException.class);
    }

    @Test
    void unaHojaInexistenteEsIlegible() throws IOException {
        byte[] contenido = libro(hoja -> hoja.createRow(0).createCell(0).setCellValue("nombre"));

        assertThatThrownBy(() -> new LectorExcel(3).leer(contenido)).isInstanceOf(ArchivoIlegibleException.class);
    }
}
