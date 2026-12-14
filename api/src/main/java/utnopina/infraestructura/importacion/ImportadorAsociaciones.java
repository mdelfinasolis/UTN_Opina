package utnopina.infraestructura.importacion;

import java.util.List;
import java.util.Optional;
import utnopina.dto.AsociacionCarreraMateriaDTO;
import utnopina.servicios.IGestorPlanEstudio;
import utnopina.servicios.Mensajes;

/** Columnas {@code carrera,materia,anio_plan}: carrera y materia por nombre. */
public class ImportadorAsociaciones extends ImportadorDatos {

    private final IGestorPlanEstudio gestor;

    /**
     * @param gestor gestor del plan de estudios (CU30)
     */
    public ImportadorAsociaciones(IGestorPlanEstudio gestor) {
        this.gestor = gestor;
    }

    @Override
    protected List<String> columnasRequeridas() {
        return List.of("carrera", "materia", "anio_plan");
    }

    @Override
    protected Optional<String> validarFila(Fila f) {
        return exigirCarreraYMateria(f).or(() -> exigirEntero(f, "anio_plan", Mensajes.FORMATO_ANIO_PLAN));
    }

    @Override
    protected void registrarFila(Fila f) {
        gestor.asociar(new AsociacionCarreraMateriaDTO(carreraActiva(f.get("carrera")).orElse(null),
                materiaActiva(f.get("materia")).orElse(null), entero(f.get("anio_plan")).orElse(0), null, false));
    }
}
