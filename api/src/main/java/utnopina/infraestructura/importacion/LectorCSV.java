package utnopina.infraestructura.importacion;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

/**
 * Lector de archivos CSV (Apache Commons CSV).
 *
 * <ul>
 *   <li>Separador {@code ','}. Si la primera línea no tiene comas pero sí punto y coma, se usa {@code ';'}, que es
 *       lo que genera Excel en español al guardar como CSV.</li>
 *   <li>Codificación UTF-8, con o sin BOM. Si el archivo no es UTF-8 válido, se lee como Windows-1252 (el "CSV"
 *       de Excel en Windows), para no perder las tildes.</li>
 *   <li>Las líneas vacías se ignoran, pero cuentan para el número de fila.</li>
 * </ul>
 */
public class LectorCSV implements LectorArchivo {

    private static final Charset WINDOWS_1252 = Charset.forName("windows-1252");

    private final char separador;
    private final String codificacion;

    /** Lector con los valores del diagrama: separador ',' y UTF-8. */
    public LectorCSV() {
        this(',', StandardCharsets.UTF_8.name());
    }

    /**
     * @param separador    separador de columnas por defecto
     * @param codificacion codificación esperada
     */
    public LectorCSV(char separador, String codificacion) {
        this.separador = separador;
        this.codificacion = codificacion;
    }

    @Override
    public ArchivoTabular leer(byte[] contenido) {
        String texto = decodificar(contenido).replace("﻿", "");
        CSVFormat formato = CSVFormat.DEFAULT.builder()
                .setDelimiter(separadorDe(texto))
                .setIgnoreEmptyLines(false)
                .setTrim(true)
                .get();
        List<CSVRecord> registros;
        try (CSVParser parser = CSVParser.parse(texto, formato)) {
            registros = parser.getRecords();
        } catch (IOException | UncheckedIOException | IllegalStateException e) {
            throw new ArchivoIlegibleException(e);
        }
        if (registros.isEmpty()) {
            return new ArchivoTabular(List.of(), List.of());
        }
        List<String> encabezados = registros.get(0).stream().map(ArchivoTabular::normalizarEncabezado).toList();
        List<Fila> filas = new ArrayList<>();
        for (CSVRecord registro : registros.subList(1, registros.size())) {
            Map<String, String> valores = new LinkedHashMap<>();
            for (int i = 0; i < encabezados.size(); i++) {
                valores.putIfAbsent(encabezados.get(i), i < registro.size() ? registro.get(i) : "");
            }
            Fila fila = new Fila((int) registro.getRecordNumber(), valores);
            if (!fila.estaVacia()) {
                filas.add(fila);
            }
        }
        return new ArchivoTabular(encabezados, filas);
    }

    private char separadorDe(String texto) {
        int finDeLinea = texto.indexOf('\n');
        String primeraLinea = finDeLinea < 0 ? texto : texto.substring(0, finDeLinea);
        return primeraLinea.indexOf(separador) < 0 && primeraLinea.indexOf(';') >= 0 ? ';' : separador;
    }

    private String decodificar(byte[] contenido) {
        try {
            return Charset.forName(codificacion).newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(contenido))
                    .toString();
        } catch (CharacterCodingException e) {
            return new String(contenido, WINDOWS_1252);
        }
    }
}
