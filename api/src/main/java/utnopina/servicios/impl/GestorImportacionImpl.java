package utnopina.servicios.impl;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.unit.DataSize;
import utnopina.dto.ImportacionDTO;
import utnopina.dto.ResultadoImportacionDTO;
import utnopina.infraestructura.importacion.ArchivoIlegibleException;
import utnopina.infraestructura.importacion.ArchivoTabular;
import utnopina.infraestructura.importacion.ImportadorDatos;
import utnopina.infraestructura.importacion.ImportadorFactory;
import utnopina.infraestructura.importacion.LectorArchivoFactory;
import utnopina.servicios.IGestorImportacion;
import utnopina.servicios.Mensajes;
import utnopina.servicios.ReglaNegocioException;

/**
 * Controlador GRASP de la importación masiva (CU36).
 *
 * <p>No es transaccional a propósito: cada fila se registra en la transacción del gestor de la carga individual,
 * para que una fila rechazada no impida registrar las válidas (CU36, observaciones).</p>
 */
@Service
public class GestorImportacionImpl implements IGestorImportacion {

    private final ImportadorFactory importadores;
    private final LectorArchivoFactory lectores;
    private final long tamanioMaximo;

    /**
     * @param importadores  fábrica de importadores por tipo de datos
     * @param lectores      fábrica de lectores por extensión
     * @param tamanioMaximo {@code importacion.tamanio-maximo} (5 MB, diagrama de despliegue)
     */
    public GestorImportacionImpl(ImportadorFactory importadores, LectorArchivoFactory lectores,
                                 @Value("${importacion.tamanio-maximo:5MB}") DataSize tamanioMaximo) {
        this.importadores = importadores;
        this.lectores = lectores;
        this.tamanioMaximo = tamanioMaximo == null ? ImportadorDatos.TAMANIO_MAXIMO : tamanioMaximo.toBytes();
    }

    @Override
    public ResultadoImportacionDTO importar(ImportacionDTO i) {
        byte[] contenido = i.contenido();
        boolean hayArchivo = contenido != null && contenido.length > 0;
        new ValidadorCampos()
                .obligatorio("tipo", i.tipo())
                .cumple("archivo", contenido, c -> hayArchivo, Mensajes.OBLIGATORIO)
                .cumple("archivo", i.nombreArchivo(), lectores::admite, Mensajes.FORMATO_ARCHIVO)
                .cumple("archivo", contenido, c -> c.length <= tamanioMaximo, Mensajes.FORMATO_ARCHIVO)
                .lanzarSiHayErrores();
        ArchivoTabular archivo;
        try {
            archivo = lectores.crear(i.nombreArchivo()).leer(contenido);
        } catch (ArchivoIlegibleException e) {
            throw ReglaNegocioException.validacion(Map.of("archivo", Mensajes.ARCHIVO_ILEGIBLE));
        }
        return importadores.crear(i.tipo()).importar(archivo);
    }
}
