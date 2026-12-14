package utnopina.presentacion;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import utnopina.dto.ImportacionDTO;
import utnopina.dto.ResultadoImportacionDTO;
import utnopina.infraestructura.importacion.TipoImportacion;
import utnopina.servicios.IGestorImportacion;

/**
 * Importación masiva (CU36). Solo para el administrador. Los dos parámetros son opcionales en la firma para que
 * el gestor informe "Este campo es obligatorio." debajo de cada campo, como en las demás cargas.
 */
@RestController
@RequestMapping("/api/admin/importaciones")
@Tag(name = "Administración: importación", description = "CU36 Importar datos desde archivo")
public class ControladorImportacion {

    private final IGestorImportacion gestorImportacion;

    /**
     * Crea el controlador.
     *
     * @param gestorImportacion gestor de la importación
     */
    public ControladorImportacion(IGestorImportacion gestorImportacion) {
        this.gestorImportacion = gestorImportacion;
    }

    /**
     * CU36.
     *
     * @param tipo    ALUMNOS, CARRERAS, MATERIAS, DOCENTES, ASOCIACIONES, MATERIAS_EN_CURSO o ASIGNACIONES
     * @param archivo archivo .csv o .xlsx de hasta 5 MB
     * @return filas registradas y rechazadas
     * @throws IOException si no se puede leer el archivo subido
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "CU36 Importar datos desde archivo")
    public ResponseEntity<ResultadoImportacionDTO> importar(
            @RequestParam(required = false) TipoImportacion tipo,
            @RequestParam(required = false) MultipartFile archivo) throws IOException {
        ImportacionDTO pedido = archivo == null
                ? new ImportacionDTO(tipo, null, null)
                : new ImportacionDTO(tipo, archivo.getOriginalFilename(), archivo.getBytes());
        return ResponseEntity.ok(gestorImportacion.importar(pedido));
    }
}
