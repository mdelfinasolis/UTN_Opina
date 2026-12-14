package utnopina.infraestructura.importacion;

import java.util.List;
import java.util.Optional;
import utnopina.dto.MateriaDTO;
import utnopina.servicios.IGestorMateria;

/** Columnas {@code nombre,descripcion}; la descripción puede quedar vacía. */
public class ImportadorMaterias extends ImportadorDatos {

    private final IGestorMateria gestor;

    /**
     * @param gestor gestor de materias (CU23)
     */
    public ImportadorMaterias(IGestorMateria gestor) {
        this.gestor = gestor;
    }

    @Override
    protected List<String> columnasRequeridas() {
        return List.of("nombre", "descripcion");
    }

    @Override
    protected Optional<String> validarFila(Fila f) {
        return Optional.empty();
    }

    @Override
    protected void registrarFila(Fila f) {
        gestor.darDeAlta(new MateriaDTO(null, f.get("nombre"), f.get("descripcion"), List.of(), null));
    }
}
