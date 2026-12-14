package utnopina.infraestructura.importacion;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import utnopina.dominio.Carrera;
import utnopina.dominio.Materia;
import utnopina.dto.FilaRechazadaDTO;
import utnopina.dto.ResultadoImportacionDTO;
import utnopina.persistencia.dao.DAOFactory;
import utnopina.servicios.Mensajes;
import utnopina.servicios.NoEncontradoException;
import utnopina.servicios.ReglaNegocioException;
import utnopina.servicios.TipoError;

/**
 * «Template Method» de la importación (CU36). {@link #importar(ArchivoTabular)} fija los pasos:
 * <ol>
 *   <li>verificar las columnas requeridas (paso 5); si falta alguna, no se registra nada;</li>
 *   <li>para cada fila, {@link #validarFila(Fila)}: lo que la carga individual no puede validar, como convertir
 *       números o buscar carreras y materias por nombre (decisión 17);</li>
 *   <li>{@link #registrarFila(Fila)}: delega en el gestor de la carga individual, que aplica las mismas reglas de
 *       formato, obligatoriedad y unicidad (paso 6) en su propia transacción;</li>
 *   <li>armar el resumen de filas registradas y rechazadas (paso 8).</li>
 * </ol>
 * Cada subclase define solo sus columnas y cómo convertir una fila en el DTO de su gestor.
 */
public abstract class ImportadorDatos {

    /** Tamaño máximo del archivo (CU36, paso 2). */
    public static final long TAMANIO_MAXIMO = 5L * 1024 * 1024;

    /** Separador de las carreras de un alumno dentro de una celda (CU36, observaciones). */
    protected static final String SEPARADOR_CARRERAS = "\\|";

    private static final Logger LOG = LoggerFactory.getLogger(ImportadorDatos.class);

    /** Nombre de columna para cada campo de los DTO, en los mensajes de rechazo. */
    private static final Map<String, String> COLUMNA_DE_CAMPO = Map.of(
            "correoInstitucional", "correo_institucional",
            "idsCarreras", "carreras",
            "idCarrera", "carrera",
            "idMateria", "materia",
            "dniDocente", "dni_docente",
            "anioPlan", "anio_plan");

    /**
     * Importa el archivo: este algoritmo no se redefine.
     *
     * @param a archivo ya leído
     * @return el resumen
     * @throws ReglaNegocioException 400 si faltan columnas requeridas
     */
    public final ResultadoImportacionDTO importar(ArchivoTabular a) {
        List<String> faltantes = validarColumnas(a);
        if (!faltantes.isEmpty()) {
            throw new ReglaNegocioException(TipoError.VALIDACION, Mensajes.COLUMNAS_FALTANTES,
                    Map.of("archivo", Mensajes.DETALLE_COLUMNAS_FALTANTES.formatted(String.join(", ", faltantes))));
        }
        int registradas = 0;
        List<FilaRechazadaDTO> rechazadas = new ArrayList<>();
        for (Fila fila : a.getFilas()) {
            Optional<String> motivo = validarFila(fila).or(() -> registrar(fila));
            if (motivo.isPresent()) {
                rechazadas.add(new FilaRechazadaDTO(fila.getNumero(), motivo.get()));
            } else {
                registradas++;
            }
        }
        return new ResultadoImportacionDTO(registradas, rechazadas);
    }

    /** @return columnas que el archivo tiene que tener, en minúsculas y en el orden de la decisión 24 */
    protected abstract List<String> columnasRequeridas();

    /**
     * Validaciones propias de la importación, antes de registrar.
     *
     * @param f fila
     * @return el motivo del rechazo, o vacío si la fila puede registrarse
     */
    protected abstract Optional<String> validarFila(Fila f);

    /**
     * Registra la fila con el gestor de la carga individual.
     *
     * @param f fila ya validada por {@link #validarFila(Fila)}
     * @throws ReglaNegocioException o {@link NoEncontradoException} si el gestor la rechaza
     */
    protected abstract void registrarFila(Fila f);

    /**
     * Nombre de la columna del archivo que corresponde a un campo del DTO, para el motivo de rechazo.
     *
     * @param campo campo del DTO
     * @return la columna
     */
    protected String columna(String campo) {
        return COLUMNA_DE_CAMPO.getOrDefault(campo, campo);
    }

    // ------------------------------------------------------------------ ayudas para las subclases

    /**
     * @param nombre nombre de una carrera
     * @return su id, si hay una carrera activa con ese nombre (sin distinguir mayúsculas)
     */
    protected static Optional<Long> carreraActiva(String nombre) {
        return DAOFactory.getInstancia().getCarreraDAO().buscarActivaPorNombre(nombre).map(Carrera::getId);
    }

    /**
     * @param nombre nombre de una materia
     * @return su id, si hay una materia activa con ese nombre (sin distinguir mayúsculas)
     */
    protected static Optional<Long> materiaActiva(String nombre) {
        return DAOFactory.getInstancia().getMateriaDAO().buscarActivaPorNombre(nombre).map(Materia::getId);
    }

    /**
     * Convierte un número entero; los ceros a la izquierda no cuentan ("01000" = 1000).
     *
     * @param valor texto de la celda
     * @return el número, o vacío si la celda está vacía o no es un entero
     */
    protected static Optional<Integer> entero(String valor) {
        if (valor == null || !valor.trim().matches("[0-9]{1,9}")) {
            return Optional.empty();
        }
        return Optional.of(Integer.parseInt(valor.trim()));
    }

    /**
     * Valida que una celda numérica no vacía sea un entero.
     *
     * @param f       fila
     * @param columna columna
     * @param mensaje formato requerido
     * @return el motivo, o vacío si está vacía (de eso se ocupa el gestor) o es un entero
     */
    protected static Optional<String> exigirEntero(Fila f, String columna, String mensaje) {
        String valor = f.get(columna);
        return valor.isEmpty() || entero(valor).isPresent() ? Optional.empty() : Optional.of(columna + ": " + mensaje);
    }

    /**
     * Valida que la carrera y la materia de la fila existan y estén activas.
     *
     * @param f fila con las columnas {@code carrera} y {@code materia}
     * @return el motivo, o vacío si las dos existen o están vacías (de eso se ocupa el gestor)
     */
    protected static Optional<String> exigirCarreraYMateria(Fila f) {
        String carrera = f.get("carrera");
        String materia = f.get("materia");
        if (!carrera.isEmpty() && carreraActiva(carrera).isEmpty()) {
            return Optional.of("carrera: " + Mensajes.CARRERA_ACTIVA_INEXISTENTE.formatted(carrera));
        }
        if (!materia.isEmpty() && materiaActiva(materia).isEmpty()) {
            return Optional.of("materia: " + Mensajes.MATERIA_ACTIVA_INEXISTENTE.formatted(materia));
        }
        return Optional.empty();
    }

    private Optional<String> registrar(Fila f) {
        try {
            registrarFila(f);
            return Optional.empty();
        } catch (ReglaNegocioException e) {
            return Optional.of(motivo(e));
        } catch (NoEncontradoException e) {
            return Optional.of(e.getMessage());
        } catch (RuntimeException e) {
            LOG.warn("Fila {} no registrada por un error no previsto", f.getNumero(), e);
            return Optional.of(Mensajes.FILA_NO_REGISTRADA);
        }
    }

    private String motivo(ReglaNegocioException e) {
        if (e.getErrores().isEmpty()) {
            return e.getMessage();
        }
        return e.getErrores().entrySet().stream()
                .map(error -> columna(error.getKey()) + ": " + error.getValue())
                .collect(Collectors.joining(" "));
    }

    private List<String> validarColumnas(ArchivoTabular a) {
        return columnasRequeridas().stream().filter(c -> !a.getEncabezados().contains(c)).toList();
    }
}
