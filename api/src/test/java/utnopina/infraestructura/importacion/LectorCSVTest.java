package utnopina.infraestructura.importacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Pruebas de {@link LectorCSV}: separador, codificación, encabezados y numeración de filas (CU36). */
class LectorCSVTest {

    private final LectorCSV lector = new LectorCSV();

    private static byte[] utf8(String texto) {
        return texto.getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void leeConComaYNumeraLasFilasComoLaPlanilla() {
        ArchivoTabular a = lector.leer(utf8("nombre,descripcion\nFísica II,Ondas\n\nQuímica,\n"));

        assertThat(a.getEncabezados()).containsExactly("nombre", "descripcion");
        assertThat(a.getFilas()).extracting(Fila::getNumero).containsExactly(2, 4);
        assertThat(a.getFilas().get(0).get("descripcion")).isEqualTo("Ondas");
        assertThat(a.getFilas().get(1).get("descripcion")).isEmpty();
    }

    @Test
    void normalizaLosEncabezadosYQuitaElBOM() {
        ArchivoTabular a = lector.leer(utf8("﻿ DNI ,Nombre,APELLIDO\n30222333,Rocío,Fernández\n"));

        assertThat(a.getEncabezados()).containsExactly("dni", "nombre", "apellido");
        assertThat(a.getFilas().get(0).get("dni")).isEqualTo("30222333");
    }

    @Test
    void reconoceElCSVDeExcelEnEspanolConPuntoYComaYWindows1252() {
        byte[] contenido = "nombre;descripcion\r\nTermodinámica;Calor y trabajo\r\n"
                .getBytes(Charset.forName("windows-1252"));

        ArchivoTabular a = lector.leer(contenido);

        assertThat(a.getFilas()).singleElement().satisfies(f -> {
            assertThat(f.get("nombre")).isEqualTo("Termodinámica");
            assertThat(f.get("descripcion")).isEqualTo("Calor y trabajo");
        });
    }

    @Test
    void respetaLasComillasYCompletaLasCeldasQueFaltan() {
        ArchivoTabular a = lector.leer(utf8("legajo,apellido,nombre\n26100,\"Pérez, Ana\"\n"));

        Fila f = a.getFilas().get(0);
        assertThat(f.get("apellido")).isEqualTo("Pérez, Ana");
        assertThat(f.get("nombre")).isEmpty();
        assertThat(f.get("columna_inexistente")).isEmpty();
    }

    @Test
    void conservaLaPrimeraColumnaSiUnEncabezadoSeRepite() {
        ArchivoTabular a = lector.leer(utf8("nombre,nombre\nA,B\n"));

        assertThat(a.getFilas().get(0).get("nombre")).isEqualTo("A");
    }

    @Test
    void unArchivoVacioNoTieneEncabezadosNiFilas() {
        ArchivoTabular a = lector.leer(new byte[0]);

        assertThat(a.getEncabezados()).isEmpty();
        assertThat(a.getFilas()).isEmpty();
    }

    @Test
    void soloEncabezadoNoTieneFilas() {
        assertThat(new LectorCSV(',', "UTF-8").leer(utf8("nombre")).getFilas()).isEqualTo(List.of());
    }

    @Test
    void unaComillaSinCerrarEsUnArchivoIlegible() {
        assertThatThrownBy(() -> lector.leer(utf8("nombre\n\"sin cerrar\n")))
                .isInstanceOf(ArchivoIlegibleException.class);
    }
}
