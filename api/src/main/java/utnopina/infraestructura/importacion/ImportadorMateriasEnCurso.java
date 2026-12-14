package utnopina.infraestructura.importacion;

import java.util.List;
import java.util.Optional;
import utnopina.dto.MateriaEnCursoDTO;
import utnopina.servicios.IGestorCursada;
import utnopina.servicios.Mensajes;

/** Columnas {@code legajo_alumno,carrera,materia}: carrera y materia por nombre. */
public class ImportadorMateriasEnCurso extends ImportadorDatos {

    private final IGestorCursada gestor;

    /**
     * @param gestor gestor de las materias en curso (CU32)
     */
    public ImportadorMateriasEnCurso(IGestorCursada gestor) {
        this.gestor = gestor;
    }

    @Override
    protected List<String> columnasRequeridas() {
        return List.of("legajo_alumno", "carrera", "materia");
    }

    @Override
    protected Optional<String> validarFila(Fila f) {
        return exigirEntero(f, "legajo_alumno", Mensajes.FORMATO_LEGAJO).or(() -> exigirCarreraYMateria(f));
    }

    @Override
    protected void registrarFila(Fila f) {
        gestor.registrarMateriaEnCurso(new MateriaEnCursoDTO(null, entero(f.get("legajo_alumno")).orElse(null),
                carreraActiva(f.get("carrera")).orElse(null), null, materiaActiva(f.get("materia")).orElse(null), null));
    }

    @Override
    protected String columna(String campo) {
        return "legajo".equals(campo) ? "legajo_alumno" : super.columna(campo);
    }
}
