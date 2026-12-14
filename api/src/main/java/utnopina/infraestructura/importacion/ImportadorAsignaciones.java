package utnopina.infraestructura.importacion;

import java.util.List;
import java.util.Optional;
import utnopina.dto.AsignacionDTO;
import utnopina.servicios.IGestorAsignacion;

/** Columnas {@code dni_docente,carrera,materia}: carrera y materia por nombre. */
public class ImportadorAsignaciones extends ImportadorDatos {

    private final IGestorAsignacion gestor;

    /**
     * @param gestor gestor de las asignaciones docentes (CU34)
     */
    public ImportadorAsignaciones(IGestorAsignacion gestor) {
        this.gestor = gestor;
    }

    @Override
    protected List<String> columnasRequeridas() {
        return List.of("dni_docente", "carrera", "materia");
    }

    @Override
    protected Optional<String> validarFila(Fila f) {
        return exigirCarreraYMateria(f);
    }

    @Override
    protected void registrarFila(Fila f) {
        gestor.asignar(new AsignacionDTO(null, f.get("dni_docente"), null,
                carreraActiva(f.get("carrera")).orElse(null), materiaActiva(f.get("materia")).orElse(null)));
    }
}
