package utnopina.servicios.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.util.unit.DataSize;
import utnopina.dto.FilaRechazadaDTO;
import utnopina.dto.ImportacionDTO;
import utnopina.dto.ResultadoImportacionDTO;
import utnopina.infraestructura.importacion.ArchivoIlegibleException;
import utnopina.infraestructura.importacion.ArchivoTabular;
import utnopina.infraestructura.importacion.ImportadorDatos;
import utnopina.infraestructura.importacion.ImportadorFactory;
import utnopina.infraestructura.importacion.LectorArchivo;
import utnopina.infraestructura.importacion.LectorArchivoFactory;
import utnopina.infraestructura.importacion.TipoImportacion;
import utnopina.servicios.Mensajes;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

/** Pruebas de {@link GestorImportacionImpl} (CU36): validación del pedido y orquestación de lector e importador. */
@ExtendWith(MockitoExtension.class)
class GestorImportacionImplTest {

    @Mock
    private ImportadorFactory importadores;
    @Mock
    private LectorArchivo lector;
    @Mock
    private ImportadorDatos importador;

    private final LectorArchivoFactory lectores = new LectorArchivoFactory();
    private GestorImportacionImpl gestor;
    private final byte[] csv = "nombre\nIngeniería Química\n".getBytes(StandardCharsets.UTF_8);

    @BeforeEach
    void crear() {
        gestor = new GestorImportacionImpl(importadores, lectores, DataSize.ofBytes(100));
    }

    private Map<String, String> errores(ImportacionDTO pedido) {
        ReglaNegocioException e = catchThrowableOfType(ReglaNegocioException.class, () -> gestor.importar(pedido));
        assertThat(e.getTipo()).isEqualTo(TipoError.VALIDACION);
        return e.getErrores();
    }

    @Test
    void importaConElLectorDeLaExtensionYElImportadorDelTipo() {
        ResultadoImportacionDTO esperado = new ResultadoImportacionDTO(1, List.of(new FilaRechazadaDTO(3, "x")));
        when(importadores.crear(TipoImportacion.CARRERAS)).thenReturn(importador);
        when(importador.importar(org.mockito.ArgumentMatchers.any(ArchivoTabular.class))).thenReturn(esperado);

        ResultadoImportacionDTO r = gestor.importar(new ImportacionDTO(TipoImportacion.CARRERAS, "carreras.CSV", csv));

        assertThat(r).isEqualTo(esperado);
    }

    @Test
    void tipoYArchivoObligatorios() {
        assertThat(errores(new ImportacionDTO(null, null, null))).containsExactly(
                Map.entry("tipo", Mensajes.OBLIGATORIO), Map.entry("archivo", Mensajes.OBLIGATORIO));
        assertThat(errores(new ImportacionDTO(TipoImportacion.ALUMNOS, "vacio.csv", new byte[0])))
                .containsExactly(Map.entry("archivo", Mensajes.OBLIGATORIO));
        verifyNoInteractions(importadores);
    }

    @Test
    void soloCsvOXlsx() {
        assertThat(errores(new ImportacionDTO(TipoImportacion.ALUMNOS, "alumnos.xls", csv)))
                .containsExactly(Map.entry("archivo", Mensajes.FORMATO_ARCHIVO));
    }

    @Test
    void noMasGrandeQueElMaximo() {
        assertThat(errores(new ImportacionDTO(TipoImportacion.CARRERAS, "grande.csv", new byte[101])))
                .containsExactly(Map.entry("archivo", Mensajes.FORMATO_ARCHIVO));
    }

    @Test
    void sinConfiguracionElMaximoEsDe5MB() {
        gestor = new GestorImportacionImpl(importadores, lectores, null);

        byte[] grande = new byte[(int) ImportadorDatos.TAMANIO_MAXIMO + 1];
        assertThat(errores(new ImportacionDTO(TipoImportacion.CARRERAS, "grande.csv", grande)))
                .containsExactly(Map.entry("archivo", Mensajes.FORMATO_ARCHIVO));
    }

    @Test
    void unArchivoIlegibleNoLlegaAlImportador() {
        LectorArchivoFactory fabrica = org.mockito.Mockito.mock(LectorArchivoFactory.class);
        when(fabrica.admite("roto.xlsx")).thenReturn(true);
        when(fabrica.crear("roto.xlsx")).thenReturn(lector);
        when(lector.leer(csv)).thenThrow(new ArchivoIlegibleException(new IllegalStateException()));
        gestor = new GestorImportacionImpl(importadores, fabrica, DataSize.ofMegabytes(5));

        assertThat(errores(new ImportacionDTO(TipoImportacion.DOCENTES, "roto.xlsx", csv)))
                .containsExactly(Map.entry("archivo", Mensajes.ARCHIVO_ILEGIBLE));
        verifyNoInteractions(importadores);
    }
}
